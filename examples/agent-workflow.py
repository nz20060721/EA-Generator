"""Invoke the EA Generator JSON CLI from an agent or an automation script."""

import argparse
import json
import subprocess
import sys


def invoke(java, jar, *command):
    process = subprocess.run(
        [java, "-jar", jar, *command, "--json"],
        capture_output=True,
        encoding="utf-8",
    )
    try:
        reply = json.loads(process.stdout)
    except json.JSONDecodeError:
        sys.exit(process.stderr.strip() or "The CLI did not return a JSON response.")
    if reply.get("apiVersion") != 1 or reply.get("ok") != (process.returncode == 0):
        sys.exit("Unexpected EA Generator response.")
    if not reply["ok"]:
        error = reply["error"]
        print(json.dumps(error, ensure_ascii=False), file=sys.stderr)
        sys.exit(process.returncode)
    return reply["result"]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model")
    parser.add_argument("template")
    parser.add_argument("output")
    parser.add_argument("--jar", default="target/ea-generator.jar")
    parser.add_argument("--java", default="java")
    args = parser.parse_args()

    def run(*command):
        return invoke(args.java, args.jar, *command)

    capabilities = run("capabilities")
    if capabilities.get("irVersion") != 1:
        sys.exit("Expected EA Generator IR version 1.")
    run("validate", args.model)
    generated = run("generate", args.model, "--template", args.template, "--output", args.output)
    inspection = run("inspect", generated["output"])
    print(json.dumps(inspection, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
