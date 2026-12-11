# EA Generator

English · [简体中文](README.zh-CN.md)

**Agent First. Turn a JSON model into an editable Enterprise Architect project.** Give an agent a schema, validate its model, then generate and inspect the project from the CLI. Open the result in EA to keep modeling.

| Diagram | What you can model | Example |
| --- | --- | --- |
| Use case | Actors, use cases, associations, include and extend | [Use case IR](examples/use-case-ir.json) |
| Class | Classes, attributes, operations, parameters and associations with multiplicity | [Library project](examples/library-project.json) |
| Component | Components, interfaces, dependencies and realizations | [Component IR](examples/component-ir.json) |

Use a single diagram or put all three kinds in one [project JSON](examples/library-project.json).

## Quick start

With JDK 17+ and Maven, run from the repository root. Replace `blank.eapx` with the path to your own compatible blank Jet 4.0 template. [Where to get a template](docs/usage.md#get-a-blank-template)

```sh
mvn clean verify
java -jar target/ea-generator.jar validate examples/library-project.json
java -jar target/ea-generator.jar generate examples/library-project.json --template blank.eapx --output library.eap
java -jar target/ea-generator.jar inspect library.eap
```

Open `library.eap` in EA and look under **Library → Architecture** for the class and component diagrams. The borrowing use case is in its own package.

![Library services component diagram exported from EA 12](examples/component-ea12.png)

## Formats and verification

- **`.eap`** uses a blank Jet 4.0 `.eap` or `.eapx` template. The mixed example was opened and checked in **EA 12.0.1209**, and a component name and position survived an edit, save and reopen.
- **`.qea` / `.qeax`** use a blank SQLite template. Automated tests cover generation and database readback. EA 16/17 client verification is pending.
- Supply your own authorized blank template. Generation uses Java and the template. Viewing and editing use EA.

For agents, start with `capabilities --json` and `capabilities --schema --json`. All four commands have versioned JSON output. [Agent CLI contract](docs/agent-cli.md) · [JSON Schema](src/main/resources/schema/ea-generator.schema.json) · [Compatibility](docs/technical.md)

**Roadmap** — Activity and sequence diagrams, then richer model reading, interchange and incremental updates.

[Changelog](CHANGELOG.md) · [MIT License](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.txt)
