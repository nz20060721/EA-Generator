# EA Generator

English · [简体中文](README.zh-CN.md)

EA Generator turns JSON into an Enterprise Architect (EA) project containing one UML use case diagram. **v0.2.0 Agent First** adds a versioned model, JSON Schema, machine-readable commands, and a SQLite backend alongside the Jet 4.0 backend.

| Output | Storage | Verification |
| --- | --- | --- |
| `.qea`, `.qeax` | SQLite files for EA 16/17 | Automated database tests pass with synthetic templates. Opening and editing in EA 16/17 are unverified. |
| `.eap` | Jet 4.0 | In EA 12.0.1209, the v0.2.0 library project was opened, edited and reopened with the changes intact. |

## Quick start for agents

With JDK 17+ and Maven, run `mvn clean verify` in the repository root. Obtain a blank SQLite base project from the [Sparx Systems repository page](https://sparxsystems.com/resources/repositories/) or use a compatible blank project from your own EA installation. Save it locally as `templates/EABase.qea`.

```powershell
java -jar target/ea-generator.jar capabilities --json
java -jar target/ea-generator.jar validate examples/use-case-ir.json --json
java -jar target/ea-generator.jar generate examples/use-case-ir.json --template templates/EABase.qea --output library.qea --json
java -jar target/ea-generator.jar inspect library.qea --json
```

See the [Agent CLI contract](docs/agent-cli.md), [JSON Schema](src/main/resources/schema/ea-generator-use-case.schema.json), and [changelog](CHANGELOG.md).

## Jet 4.0 quick start on Windows

1. Build v0.2.0 as above. The historical [0.1.0 Alpha release](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha) also supplies a binary ZIP for the Jet-only workflow.
2. Obtain a compatible blank Jet 4.0 EABase template yourself. Create a `templates` folder next to `generate.cmd` and save the template as `templates/EABase-1220-Jet4.eapx`. See [where to get the template](docs/usage.md#get-a-blank-template).
3. Double-click `generate.cmd` to generate `examples/library-generated.eap`. To use your own JSON, drag it onto `generate.cmd` to create a same-named `.eap` alongside it.
4. In a compatible EA client, open the generated project. For EA 12, enable Jet 4.0 and restart EA first. See [how to open the sample](docs/usage.md#open-the-sample-in-ea-12).

## Legacy JSON example

Save this as a UTF-8 `.json` file. It creates one actor, one use case, and an association between them.

```json
{
  "model": "Library",
  "packageName": "Borrowing",
  "diagram": "Library borrowing use cases",
  "actors": [{ "id": "reader", "name": "Reader" }],
  "useCases": [{ "id": "borrow", "name": "Borrow a book" }],
  "relationships": [{ "type": "association", "from": "reader", "to": "borrow" }]
}
```

The bundled [library example](examples/library.json) also shows `include` and `extend`. Here is the full library example exported from EA 12.

![Library use case diagram exported from Enterprise Architect 12](examples/library-ea12.png)

## Documentation

- [Usage guide](docs/usage.md) covers templates, opening the sample in EA 12, JSON fields, building from source, and command-line usage.
- [Compatibility and internals](docs/technical.md) describes storage behavior and records the current and historical client tests.

## Licensing

The project’s source code is under the [MIT License](LICENSE). Bundled dependencies retain their own licenses. [Third-party notices](THIRD-PARTY-NOTICES.txt)

The source includes sample JSON and self-created test data. You supply a compatible blank EABase template to generate projects locally. Check the applicable permissions before distributing files containing Sparx template content. [Sparx Enterprise Architect EULA](https://sparxsystems.com/products/ea/17.2/eula.html)

EA Generator is an independent project with no affiliation, endorsement, or sponsorship from Sparx Systems.
