# EA Generator

[![Maven CI](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml/badge.svg?branch=main&event=push)](https://github.com/nz20060721/EA-Generator/actions/workflows/maven.yml)
[![Latest release](https://img.shields.io/github/v/release/nz20060721/EA-Generator?label=release)](https://github.com/nz20060721/EA-Generator/releases/latest)
[![MIT License](https://img.shields.io/github/license/nz20060721/EA-Generator?label=license)](LICENSE)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-ED8B00)](docs/usage.md#build-from-source)

English · [简体中文](README.zh-CN.md)

**Agent First. Turn a JSON model into an editable Enterprise Architect project.** Give an agent a schema, validate its model, then generate and inspect the project from the CLI. Open the result in EA to keep modeling.

| Diagram | What you can model | Example input |
| --- | --- | --- |
| [Use case](#use-case-diagram) | Actors, use cases, associations, include and extend | [Use case IR](examples/use-case-ir.json) |
| [Class](#class-diagram) | Classes, attributes, operations, parameters and associations with multiplicity | [Library project](examples/library-project.json) |
| [Component](#component-diagram) | Components, interfaces, dependencies and realizations | [Component IR](examples/component-ir.json) |

Use a single diagram or put all three kinds in one [project JSON](examples/library-project.json).

## Quick start

With JDK 17+ and Maven, run from the repository root. Replace `blank.eapx` with the path to your own compatible blank Jet 4.0 template. [Where to get a template](docs/usage.md#get-a-blank-template)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/library-project.json
java -jar target/ea-generator.jar generate examples/library-project.json --template blank.eapx --output library.eap
java -jar target/ea-generator.jar inspect library.eap
```

Open `library.eap` in EA. The [library project example](examples/library-project.json) puts the three diagrams in two packages.

```text
Library
├── Architecture
│   ├── Library services     (component diagram)
│   └── Library domain       (class diagram)
└── 借阅用例                   (borrowing use cases)
    └── 图书借阅用例图         (use case diagram)
```

## Example gallery

All three images below were exported from Enterprise Architect 12.0.1209.

### Use case diagram

A reader borrows and returns books. Borrowing includes an eligibility check, and overdue handling extends returning a book. This image comes from the standalone [legacy use case example](examples/library.json).

![Library use case diagram with Reader and Librarian actors, include and extend relationships](examples/library-ea12.png)

### Class diagram

`Reader` has a card number and can have zero or more loans. `Loan` has a renewal operation with an integer parameter. [Library project input](examples/library-project.json)

![Library class diagram showing Reader.cardNumber, Loan.renew, and a one-to-many association](examples/library-class-ea12.png)

### Component diagram

The borrowing desk depends on the catalog search interface, which the catalog service realizes. [Component input](examples/component-ir.json)

![Library component diagram showing a dependency and a realization linked to Catalog search](examples/component-ea12.png)

## Formats and verification

- **`.eap`** uses a blank Jet 4.0 `.eap` or `.eapx` template. The mixed example was opened and checked in **EA 12.0.1209**, and a component name and position survived an edit, save and reopen.
- **`.qea` / `.qeax`** use a blank SQLite template. Automated tests cover generation and database readback. EA 16/17 client verification is pending.
- Supply your own authorized blank template. Generation uses Java and the template. Viewing and editing use EA.

For agents, start with `capabilities --json` and `capabilities --schema --json`. All four commands have versioned JSON output. [Agent CLI contract](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [Compatibility](docs/technical.md)

**Roadmap** — Activity and sequence diagrams, then richer model reading, interchange and incremental updates.

[Changelog](CHANGELOG.md) · [MIT License](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.txt)
