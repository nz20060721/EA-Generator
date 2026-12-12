"""Run matched Codex trials against independent SQLite checks (Python 3.10+)."""
import argparse
from collections import Counter, defaultdict
import hashlib
import json
from pathlib import Path
import shutil
import sqlite3
from statistics import median
import subprocess
import time
from uuid import uuid4

ROOT = Path(__file__).resolve().parents[1]
DIAGRAM_TYPES = {"use-case": "Use Case", "class": "Logical", "component": "Component",
                 "sequence": "Sequence", "activity": "Activity", "state-machine": "Statechart",
                 "deployment": "Deployment"}
ELEMENT_TYPES = {
    "actor": "Actor", "useCase": "UseCase", "class": "Class", "component": "Component",
    "interface": "Interface", "lifeline": "Sequence", "action": "Action",
    "decision": "Decision", "merge": "MergeNode", "fork": "Synchronization", "join": "Synchronization",
    "partition": "ActivityPartition", "initial": "StateNode", "final": "StateNode", "state": "State",
    "node": "Node", "device": "Device", "executionEnvironment": "ExecutionEnvironment", "artifact": "Artifact",
}
EDGE_TYPES = {
    "association": "Association", "include": "UseCase", "extend": "UseCase",
    "dependency": "Dependency", "realization": "Realisation", "message": "Sequence",
    "asyncMessage": "Sequence", "reply": "Sequence", "controlFlow": "ControlFlow",
    "transition": "StateFlow", "deploy": "Deployment", "communicationPath": "CommunicationPath",
}
PROMPT = """Build an EA-shaped SQLite project from the supplied synthetic template and model.
Keep the blank template and its reference data intact. Provide all requested packages, diagram types,
elements, placements, UML relationships, multiplicities, and modeled class members. Your output
will be validated independently. Return one JSON object as your final answer. The benchmark host
will execute that artifact in a fresh scratch directory. Do not call shell tools or the network.
"""
ROUTES = {
    "direct": """Author the SQL yourself. Return {"sql":"<your complete SQL>"}.
It will run on a copy of the given template. You can insert rows in the nine model tables,
update the existing root package name, and use local subqueries to resolve row IDs.
Use semicolon-terminated statements and no transaction statements. Do not use EA Generator.
The required EA diagram and connector type names are listed below.""",
    "generator": """Use EA Generator. Return the tool call in exactly this shape:
{"tool":"ea_generate","model":"model.json","template":"base.qea","output":"out.qea"}
The host dispatches this call to the provided EA Generator JAR.""",
}
MODEL_TABLES = {"t_package", "t_object", "t_connector", "t_diagram", "t_diagramobjects",
                "t_diagramlinks", "t_attribute", "t_operation", "t_operationparams"}


def agent_artifact(stdout):
    for line in reversed(stdout.splitlines()):
        try:
            event = json.loads(line)
            item = event.get("item", {})
            if event.get("type") != "item.completed" or item.get("type") != "agent_message":
                continue
            answer = item["text"].strip()
            if answer.startswith(chr(96) * 3):
                answer = "\n".join(answer.splitlines()[1:-1])
            value = json.loads(answer)
            if isinstance(value, dict):
                return value
        except (ValueError, TypeError, KeyError, AttributeError):
            continue
    raise ValueError("Agent did not return a usable JSON artifact.")


def fill_template(database, sql, deadline):
    if not isinstance(sql, str) or not sql.strip() or len(sql) > 1_000_000:
        raise ValueError("Expected a bounded SQL artifact.")
    safe_functions = {"coalesce", "ifnull", "lower", "upper", "printf", "length", "max", "min", "count", "substr",
                      "current_timestamp", "current_date", "current_time", "date", "datetime", "hex"}

    def authorizer(action, target, field, database, _trigger):
        if action == sqlite3.SQLITE_INSERT and database == "main" and target in MODEL_TABLES:
            return sqlite3.SQLITE_OK
        if action == sqlite3.SQLITE_UPDATE and database == "main" and target == "t_package" and field == "Name":
            return sqlite3.SQLITE_OK
        if action == sqlite3.SQLITE_READ and database == "main" and target in MODEL_TABLES:
            return sqlite3.SQLITE_OK
        if action == sqlite3.SQLITE_SELECT or action == sqlite3.SQLITE_FUNCTION and field in safe_functions:
            return sqlite3.SQLITE_OK
        return sqlite3.SQLITE_DENY

    with sqlite3.connect(database) as db:
        db.execute("PRAGMA foreign_keys=ON")
        db.execute("PRAGMA trusted_schema=OFF")
        db.execute("BEGIN")
        db.set_progress_handler(lambda: time.monotonic() >= deadline, 1000)
        db.set_authorizer(authorizer)
        try:
            start = 0
            for end, character in enumerate(sql):
                if character == ";" and sqlite3.complete_statement(sql[start:end + 1]):
                    db.execute(sql[start:end + 1])
                    start = end + 1
            if sql[start:].strip():
                raise ValueError("SQL must end each statement with a semicolon.")
        finally:
            db.set_authorizer(lambda *_: sqlite3.SQLITE_OK)
            db.set_progress_handler(None, 0)


def dispatch(args, folder, route, artifact, deadline):
    if route == "direct":
        if set(artifact) != {"sql"}:
            raise ValueError("Direct route must return one SQL field.")
        path = folder / "out.qea"
        shutil.copyfile(folder / "base.qea", path)
        fill_template(path, artifact["sql"], deadline)
        return
    if artifact != {"tool": "ea_generate", "model": "model.json", "template": "base.qea", "output": "out.qea"}:
        raise ValueError("Expected the declared ea_generate call.")
    result = subprocess.run([args.java, "-jar", "ea-generator.jar", "generate", "model.json", "--template", "base.qea",
                             "--output", "out.qea", "--json"], cwd=folder, capture_output=True, encoding="utf-8",
                            timeout=max(0.01, deadline - time.monotonic()))
    (folder / "generator.json").write_text(result.stdout, encoding="utf-8")
    if result.returncode:
        raise ValueError(f"EA Generator returned exit {result.returncode}.")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def inspect_output(path, specification):
    checks = dict.fromkeys(("output produced", "integrity", "references",
                            "template reference data", "root model", "diagram inventory"), False)
    for wanted in specification["diagrams"]:
        name = wanted["diagram"]
        checks.update(dict.fromkeys((f"{name}: diagram type", f"{name}: element count",
                                     f"{name}: connector count"), False))
        for item in wanted["elements"]:
            label = f"{name}: {item['id']}"
            checks[label] = False
            if item["kind"] == "class":
                checks[f"{label}: attributes"] = False
                checks[f"{label}: operations"] = False
        checks.update({f"{name}: edge {index + 1}": False for index, _ in enumerate(wanted["relationships"])})

    def check(name, result):
        checks[name] = bool(result)

    if not path.is_file():
        return checks
    checks["output produced"] = True

    try:
        with sqlite3.connect(path.resolve().as_uri() + "?mode=ro", uri=True) as db:
            db.row_factory = sqlite3.Row
            check("integrity", db.execute("PRAGMA integrity_check").fetchone()[0] == "ok")
            check("references", not db.execute("PRAGMA foreign_key_check").fetchall())
            check("template reference data", [tuple(row) for row in db.execute(
                "SELECT rowid, Name FROM test_reference")] == [(42, "reference data kept in output")])
            check("root model", [row[0] for row in db.execute("SELECT Name FROM t_package WHERE Parent_ID=0")]
                  == [specification["model"]])
            diagrams = defaultdict(list)
            for row in db.execute(
                    "SELECT d.*, p.Name AS PackageName FROM t_diagram d JOIN t_package p USING(Package_ID)"):
                diagrams[(row["PackageName"], row["Name"])].append(row)
            check("diagram inventory", sum(map(len, diagrams.values())) == len(specification["diagrams"]))
            for wanted in specification["diagrams"]:
                name = wanted["diagram"]
                matches = diagrams[(wanted["packageName"], name)]
                check(f"{name}: diagram type", len(matches) == 1 and matches[0]["Diagram_Type"]
                      == DIAGRAM_TYPES[wanted["kind"]])
                diagram_id = matches[0]["Diagram_ID"] if len(matches) == 1 else -1
                objects = defaultdict(list)
                placements = db.execute(
                    """SELECT o.*, d.RectLeft, d.RectRight, d.RectTop, d.RectBottom
                    FROM t_diagramobjects d JOIN t_object o USING(Object_ID) WHERE d.Diagram_ID=?""", (diagram_id,))
                for row in placements:
                    objects[(row["Object_Type"], row["Name"])].append(row)
                check(f"{name}: element count", sum(map(len, objects.values())) == len(wanted["elements"]))
                ids = {}
                for item in wanted["elements"]:
                    rows = objects[(ELEMENT_TYPES[item["kind"]], item["name"])]
                    label = f"{name}: {item['id']}"
                    check(label, len(rows) == 1 and rows[0]["RectLeft"] < rows[0]["RectRight"]
                          and rows[0]["RectBottom"] < rows[0]["RectTop"] and rows[0]["Note"] == item.get("notes"))
                    if len(rows) == 1:
                        ids[item["id"]] = rows[0]["Object_ID"]
                    if item["kind"] == "class":
                        check_members(db, label, item, ids.get(item["id"], -1), check)
                actual = list(db.execute("""
                    SELECT c.* FROM t_connector c
                    WHERE c.DiagramID=? OR c.Connector_ID IN
                      (SELECT ConnectorID FROM t_diagramlinks WHERE DiagramID=? AND NOT COALESCE(Hidden,0))
                    ORDER BY SeqNo, Connector_ID
                    """, (diagram_id, diagram_id)))
                check(f"{name}: connector count", len(actual) == len(wanted["relationships"]))
                for number, edge in enumerate(wanted["relationships"]):
                    candidates = actual[number:number + 1] if wanted["kind"] == "sequence" else actual
                    check(f"{name}: edge {number + 1}", any(
                        match_edge(row, edge, ids) for row in candidates))
    except (sqlite3.DatabaseError, KeyError, TypeError):
        return checks
    return checks


def check_members(db, label, item, object_id, check):
    attributes = [(a["name"], a["type"]) for a in item.get("attributes", [])]
    check(f"{label}: attributes", attributes == [tuple(row) for row in db.execute(
        "SELECT Name, Type FROM t_attribute WHERE Object_ID=? ORDER BY Pos", (object_id,))])
    methods = []
    for op in db.execute("SELECT OperationID, Name, Type FROM t_operation WHERE Object_ID=? ORDER BY Pos", (object_id,)):
        params = [tuple(p) for p in db.execute("SELECT Name, Type FROM t_operationparams WHERE OperationID=? ORDER BY Pos",
                                              (op["OperationID"],))]
        methods.append((op["Name"], op["Type"], params))
    check(f"{label}: operations", methods == [(op["name"], op["type"],
          [(p["name"], p["type"]) for p in op.get("parameters", [])]) for op in item.get("operations", [])])


def match_edge(row, edge, ids):
    kind = edge["type"]
    if (row["Connector_Type"], row["Start_Object_ID"], row["End_Object_ID"]) != (
            EDGE_TYPES[kind], ids.get(edge["from"]), ids.get(edge["to"])):
        return False
    predicate = {
        "include": row["SubType"] == "Includes",
        "extend": row["SubType"] == "Extends",
        "asyncMessage": row["PDATA1"] == "Asynchronous" and (row["SeqNo"] or 0) > 0,
        "message": row["PDATA1"] in (None, "", "Synchronous") and (row["SeqNo"] or 0) > 0 and row["PDATA4"] != "1",
        "reply": row["PDATA4"] == "1" and (row["SeqNo"] or 0) > 0,
    }
    return predicate.get(kind, True) and all(
        row[column] == edge[key] for key, column in {
            "name": "Name", "sourceMultiplicity": "SourceCard", "targetMultiplicity": "DestCard",
            "guard": "PDATA2", "event": "PDATA1", "effect": "PDATA3",
        }.items() if key in edge)


def reported_usage(stdout):
    totals = Counter()
    observed = False
    for line in stdout.splitlines():
        try:
            event = json.loads(line)
        except (ValueError, TypeError):
            continue
        if not isinstance(event, dict) or event.get("type") != "turn.completed":
            continue
        usage = event.get("usage")
        if not isinstance(usage, dict) or not all(isinstance(usage.get(key), int)
                                                 for key in ("input_tokens", "output_tokens")):
            continue
        observed = True
        totals.update({key: usage[key] for key in ("input_tokens", "cached_input_tokens", "output_tokens")
                       if isinstance(usage.get(key), int)})
    return dict(totals) if observed else None


def run_trial(args, folder, model, route, repeat):
    folder.mkdir()
    shutil.copyfile(model, folder / "model.json")
    schema = ROOT / "src/test/resources/synthetic-ea.sql"
    shutil.copyfile(schema, folder / schema.name)
    base = folder / "base.qea"
    with sqlite3.connect(base) as db:
        db.executescript(schema.read_text(encoding="utf-8"))
    checksum = digest(base)
    if route == "generator":
        shutil.copyfile(args.jar, folder / "ea-generator.jar")
    specification = json.loads(model.read_text(encoding="utf-8"))
    command = [args.codex, "exec", "--ignore-user-config", "--ephemeral", "--skip-git-repo-check", "--json",
               "--sandbox", "read-only", "--cd", str(folder), "--model", args.model,
               "-c", f'model_reasoning_effort="{args.effort}"', "-"]
    prompt = "\n".join((PROMPT, ROUTES[route], "Model:\n" + json.dumps(specification, ensure_ascii=False),
                        "Synthetic template SQL:\n" + schema.read_text(encoding="utf-8"),
                        "Diagram types: " + json.dumps(DIAGRAM_TYPES), "Element types: " + json.dumps(ELEMENT_TYPES),
                        "Connector types: " + json.dumps(EDGE_TYPES),
                        "UseCase subtypes: Includes/Extends. Sequence uses DiagramID, SeqNo, PDATA1 (synchronous/"
                        "asynchronous), PDATA4=1 for reply. ControlFlow guard goes in PDATA2. StateFlow event, guard, "
                        "effect go in PDATA1, PDATA2, PDATA3 respectively. EA uses negative vertical coordinates."))
    start = time.monotonic()
    execution_error = None
    try:
        run = subprocess.run(command, input=prompt, cwd=folder, encoding="utf-8", errors="replace",
                             capture_output=True, timeout=args.timeout)
        stdout, stderr, exit_code = run.stdout, run.stderr, run.returncode
    except subprocess.TimeoutExpired as exc:
        stdout = (exc.stdout or b"").decode("utf-8", "replace")
        stderr, exit_code = "Trial timed out.", None
    if exit_code == 0:
        try:
            dispatch(args, folder, route, agent_artifact(stdout), start + args.timeout)
        except (ValueError, sqlite3.DatabaseError, OSError, subprocess.TimeoutExpired) as exc:
            execution_error = str(exc)
    elapsed = time.monotonic() - start
    (folder / "events.jsonl").write_text(stdout, encoding="utf-8")
    (folder / "stderr.txt").write_text(stderr, encoding="utf-8")
    checks = inspect_output(folder / "out.qea", specification)
    checks["blank template unchanged"] = base.is_file() and digest(base) == checksum
    return {"modelFile": model.name, "route": route, "repeat": repeat, "seconds": round(elapsed, 3),
            "exit": exit_code, "usage": reported_usage(stdout), "executionError": execution_error,
            "success": exit_code == 0 and execution_error is None and all(checks.values()),
            "checks": checks}


def summarize(trials, route):
    results = [trial for trial in trials if trial["route"] == route]
    completed = [trial for trial in results if trial["success"]]
    return {"trials": len(results), "successRate": len(completed) / len(results),
            "medianSeconds": median(trial["seconds"] for trial in results),
            "medianSuccessfulSeconds": median(trial["seconds"] for trial in completed) if completed else None,
            "medianCompleteness": median(sum(trial["checks"].values()) / len(trial["checks"]) for trial in results),
            "trialsWithTokenUsage": sum(trial["usage"] is not None for trial in results)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--codex", default="codex")
    parser.add_argument("--java", default="java")
    parser.add_argument("--jar", type=Path, default=ROOT / "target/ea-generator.jar")
    parser.add_argument("--model", required=True, help="Exact Codex model slug used for both routes")
    parser.add_argument("--effort", default="high")
    parser.add_argument("--cases", type=Path, nargs="+", default=[
        ROOT / "examples/library-project.json", ROOT / "examples/order-fulfilment.json"])
    parser.add_argument("--repeat", type=int, default=3)
    parser.add_argument("--timeout", type=int, default=600)
    parser.add_argument("--output-dir", type=Path, required=True)
    args = parser.parse_args()
    args.jar = args.jar.resolve(strict=True)
    if args.repeat < 1 or args.timeout < 1:
        parser.error("--repeat and --timeout must be positive.")
    work = args.output_dir.resolve() / f"ea-benchmark-{uuid4().hex[:8]}"
    work.mkdir(parents=True)
    trials = []
    for index, model in enumerate(args.cases):
        model = model.resolve(strict=True)
        for repeat in range(args.repeat):
            routes = ("direct", "generator") if (index + repeat) % 2 == 0 else ("generator", "direct")
            for route in routes:
                trial = run_trial(args, work / f"{index + 1}-{repeat + 1}-{route}", model, route, repeat + 1)
                trials.append(trial)
                print(f"{model.name} {route} repeat {repeat + 1}: {trial['seconds']} s, success={trial['success']}",
                      flush=True)
    report = {"model": args.model, "effort": args.effort, "execution": "Codex CLI with host-dispatched artifacts, synthetic SQLite",
              "routes": {route: summarize(trials, route) for route in ROUTES}, "trials": trials}
    (work / "report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(work / "report.json")


if __name__ == "__main__":
    main()
