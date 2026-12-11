# EA Generator

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main&event=push)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![Latest release](https://img.shields.io/github/v/release/nz20060721/EA-Generator?label=release)](https://github.com/nz20060721/EA-Generator/releases/latest)
[![MIT License](https://img.shields.io/github/license/nz20060721/EA-Generator?label=license)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-ED8B00)](docs/usage.md#build-from-source)

English · [简体中文](README.zh-CN.md)

**Agent First. Turn a JSON model into an editable Enterprise Architect project.** Give an agent a schema, validate its model, then generate and inspect the project from the CLI. Open the result in EA to keep modeling.

| Diagram | What you can model | Example input |
| --- | --- | --- |
| [Use case](#use-case-diagram) | Actors, use cases, associations, include and extend | [Service and repair use cases](examples/dealership-service-use-cases.json) |
| [Class](#class-diagram) | Classes, attributes, operations, parameters and associations with multiplicity | [Repair order domain](examples/dealership-service-class-diagram.json) |
| [Component](#component-diagram) | Components, interfaces, dependencies and realizations | [Dealership service integration](examples/dealership-service-components.json) |

Use a single diagram or put all three kinds in one [project JSON](examples/dealership-service.json).

## Quick start

With JDK 17+ and Maven, run from the repository root. Replace `blank.eapx` with the path to your own compatible blank Jet 4.0 template. [Where to get a template](docs/usage.md#get-a-blank-template)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/dealership-service.json
java -jar target/ea-generator.jar generate examples/dealership-service.json --template blank.eapx --output dealership-service.eap
java -jar target/ea-generator.jar inspect dealership-service.eap
```

Open `dealership-service.eap` in EA. The [dealership example](examples/dealership-service.json) groups the diagrams by workflow, domain model and integration architecture.

```text
Dealership Service and Repair
├── 01 Service Workflow
│   └── Dealership Service and Repair Use Cases
├── 02 Domain Model
│   └── Repair Order and Authorization Domain
└── 03 Integration Architecture
    └── Dealership Service Integration
```

## Example gallery

These diagrams come from the same dealership project. The layouts were arranged and the images exported in Enterprise Architect 12.0.1209.

### Use case diagram

Vehicle owners book service and authorize estimates. Service advisors check in vehicles and prepare revised estimates when needed. Technicians inspect vehicles and verify the approved scope before repairs. [Standalone use case input](examples/dealership-service-use-cases.json)

![Dealership service use cases for the vehicle owner, service advisor and technician](examples/dealership-service-use-cases.png)

### Class diagram

Appointments, repair orders and inspection findings are modeled separately. A customer authorization is tied to a specific estimate revision, and a walk-in repair order can exist without an appointment. [Standalone class input](examples/dealership-service-class-diagram.json)

![Dealership domain classes showing repair orders, estimate revisions, authorizations and multiplicities](examples/dealership-service-class-diagram.png)

### Component diagram

The owner portal, advisor console and technician tablet use the Service Operations API. The dealer service platform integrates with the dealer management system for repair orders and the parts inventory system for availability. [Standalone component input](examples/dealership-service-components.json)

![Dealership component diagram showing the service platform, repair order API and parts availability API](examples/dealership-service-components.png)

## Formats and verification

- **`.eap`** uses a blank Jet 4.0 `.eap` or `.eapx` template. The dealership example was opened and exported in **EA 12.0.1209**.
- **`.qea` / `.qeax`** use a blank SQLite template. Automated tests cover generation and database readback. EA 16/17 client verification is pending.
- Supply your own authorized blank template. Generation uses Java and the template. Viewing and editing use EA.

For agents, start with `capabilities --json` and `capabilities --schema --json`. All four commands have versioned JSON output. [Agent CLI contract](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [Compatibility](docs/technical.md)

**Roadmap** — Activity and sequence diagrams, then richer model reading, interchange and incremental updates.

[Changelog](CHANGELOG.md) · [MIT License](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.txt)
