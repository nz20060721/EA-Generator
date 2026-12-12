<div align="center">

# EA Generator

**Turn JSON into editable Enterprise Architect projects. Read them back, compare changes, and update them from the CLI or MCP.**

[Quick start](#quick-start) · [Agent CLI and MCP](#agent-cli-and-mcp) · [Compatibility](#compatibility) · [简体中文](README.zh-CN.md)

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![MIT license](https://img.shields.io/badge/license-MIT-267B78)](LICENSE)

</div>

## From a model to an EA project

Create **use case, class, component, sequence, activity, state machine, and deployment** diagrams in one native project. The same JSON input works with Jet 4 and SQLite templates.

![Automotive dealership UML component diagram exported from Enterprise Architect 12](examples/dealership-service-components.png)

*Automotive dealership services, rendered by EA 12. [Source model](examples/dealership-service.json) · [Order fulfilment model with the four new diagram kinds](examples/order-fulfilment.json)*

## Quick start

With JDK 17 and Maven installed, build the jar and supply your own compatible [blank EA template](docs/usage.md#get-a-blank-template).

```sh
mvn clean verify
java -jar target/ea-generator.jar generate examples/order-fulfilment.json --template blank.eapx --output order.eap
java -jar target/ea-generator.jar export order.eap --ir
```

The JSON [schema](src/main/resources/schema/ea-generator.schema.json) covers both single diagrams and mixed projects. [Model format and examples](docs/model-format.md)

## Agent CLI and MCP

| Task | Entry point |
| --- | --- |
| Discover the API and validate JSON | `capabilities --json`, `validate MODEL.json --json` |
| Read or compare projects | `inspect`, `export`, `diff` |
| Preview, apply, and undo field edits | `update --dry-run`, `update --backup`, `rollback` for QEA/QEAX |
| Exchange structural UML | `xmi-import`, `xmi-export` for use case, class, component, and deployment |
| Connect an agent | `java -jar target/ea-generator.jar mcp --workspace PROJECT_DIR` |

[CLI contract](docs/agent-cli.md) · [MCP configuration](docs/mcp.md) · [Agent benchmark](docs/benchmark.md)

## Compatibility

| Format | Automated verification | Enterprise Architect |
| --- | --- | --- |
| Jet 4 `.eap` | Generate, inspect, export, and diff | EA 12.0.1209 opens and saves Jet 4 projects |
| SQLite `.qea`, `.qeax` | Generate, inspect, export, diff, update, and rollback | EA 16/17 client validation pending |

Generation requires a compatible blank template. Update supports element names and notes and diagram names. XMI supports a defined structural subset. [Compatibility details](docs/technical.md) · [v0.4.0 release notes](docs/release-v0.4.0.md)

## Roadmap

Validate QEA/QEAX in EA 16/17, expand guarded model edits, and verify XMI exchange with another UML client.
