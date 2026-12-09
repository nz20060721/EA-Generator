# EA Generator

**Built for agents, not just humans.**

EA Generator is an **Agent First** tool that turns structured JSON into an editable Enterprise Architect (EA) project containing **one UML use case diagram**. Agents and scripts can discover capabilities, validate input, generate a project, and inspect its database through a versioned JSON CLI. Generation runs without the EA desktop client or GUI automation.

English · [简体中文](README.zh-CN.md)

[![Maven CI on main](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![GitHub Release](https://img.shields.io/github/v/release/nz20060721/EA-Generator?include_prereleases&sort=semver)](https://github.com/nz20060721/EA-Generator/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-orange.svg)](pom.xml)

## Quick start

1. With JDK 17+ and Maven, run `mvn clean verify` from the repository root to build `target/ea-generator.jar`.
2. Obtain a compatible blank SQLite EA project that you are authorized to use. Close it in EA and place it at `templates/EABase.qea` for this example. See the [template guide](docs/usage.md#get-a-blank-template) for sources and requirements.
3. Run the following commands from the repository root. Choose a new output filename if `library.qea` already exists.

```sh
java -jar target/ea-generator.jar capabilities --json
java -jar target/ea-generator.jar validate examples/use-case-ir.json --json
java -jar target/ea-generator.jar generate examples/use-case-ir.json --template templates/EABase.qea --output library.qea --json
java -jar target/ea-generator.jar inspect library.qea --json
```

For Jet 4.0 on Windows, follow the [Jet template setup](docs/usage.md#jet-40), then double-click `generate.cmd` to generate `examples/library-generated.eap` or drop your own JSON onto the script. See [how to open the sample in EA 12](docs/usage.md#open-the-sample-in-ea-12) for the required Jet 4.0 setting. The [0.1.0 Alpha prerelease](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha) provides the historical Jet-only binary ZIP.

## Agent integration

Check the process exit code and parse stdout as UTF-8 JSON. With `--json`, a handled failure returns `ok: false` and an `error.code` you can branch on. Pass `result.output` from `generate` to `inspect`. The [Agent CLI contract](docs/agent-cli.md) documents the response fields, exit codes, and failure examples.

```sh
java -jar target/ea-generator.jar capabilities --schema --json
python examples/agent-workflow.py examples/use-case-ir.json templates/EABase.qea agent-library.qeax
```

The first command returns the [JSON Schema](src/main/resources/schema/ea-generator-use-case.schema.json) in `result.schema`. The [Python example](examples/agent-workflow.py) uses only the standard library and reads the output path from the generation response. See [AGENTS.md](AGENTS.md) for repository guidance and [llms.txt](llms.txt) for the documentation index.

## Architecture

```mermaid
flowchart TD
    Client["Agent or developer"] --> Input["Use case JSON"]
    Input --> Validator["ModelInput validates and normalizes to IR v1"]
    Validator --> Writer["EaModelWriter maps the model to EA tables"]
    Writer --> Jet["Jet 4.0 backend"]
    Writer --> SQLite["SQLite backend"]
    JetTemplate["User-supplied blank Jet 4.0 template"] --> Jet
    SQLiteTemplate["User-supplied blank SQLite template"] --> SQLite
    Jet --> EAP[".eap project"]
    SQLite --> QEA[".qea or .qeax project"]
    EAP --> Inspect["inspect reports database format and row counts"]
    QEA --> Inspect
```

## Formats and verification

| Output | Storage | Verification |
| --- | --- | --- |
| `.eap` | Jet 4.0 | The v0.2.0 library project was opened and edited in EA 12.0.1209. The edits persisted after reopening. |
| `.qea`, `.qeax` | SQLite | Automated database tests pass with synthetic templates. Opening and editing in EA 16/17 remain unverified. |

See [compatibility and internals](docs/technical.md) for the verification details. The [usage guide](docs/usage.md) covers template acquisition, both input formats, and the Windows launcher. The [legacy library input](examples/library.json) demonstrates association, `include`, and `extend` relationships. The image below was exported from EA 12.

![Library use case diagram exported from Enterprise Architect 12](examples/library-ea12.png)

## Roadmap

These are areas for investigation. Scope and timing are open.

- Verify opening, editing, and reopening generated SQLite projects in EA 16 and 17.
- Evaluate additional UML diagram types and support for reading and incrementally updating existing projects.
- Explore MCP integration once the CLI contract has seen more use in agent workflows.

See the [changelog](CHANGELOG.md) for implemented changes.

## Licensing

The project source is under the [MIT License](LICENSE). Bundled dependencies retain their respective licenses. See the [third-party notices](THIRD-PARTY-NOTICES.txt).

The repository ships sample JSON and self-created test data. For local generation, supply a compatible blank EA template that you are authorized to use. Check the applicable permissions before distributing any file containing Sparx template content. See the [Sparx Enterprise Architect EULA](https://sparxsystems.com/products/ea/17.2/eula.html).

EA Generator is an independent project with no affiliation, endorsement, or sponsorship from Sparx Systems.
