# EA Generator

English · [简体中文](README.zh-CN.md)

EA Generator turns a JSON file into an **editable UML use case diagram in an Enterprise Architect project (`.eap`)**. Open the project in EA to move elements, rearrange connectors, or edit their properties.

**0.1.0 Alpha** generates one use case diagram per JSON file. It writes Jet 4.0 projects and has been tested with EA 12.0.1209 with Jet 4.0 enabled.

## Quick start on Windows

1. Install Java 17 or later. On the [0.1.0 Alpha release page](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha), download `EA-Generator-0.1.0-alpha-bin.zip` under **Assets** and extract it.
2. Obtain a compatible blank Jet 4.0 EABase template yourself. Create a `templates` folder next to `generate.cmd` and save the template as `templates/EABase-1220-Jet4.eapx`. See [where to get the template](docs/usage.md#get-a-blank-template).
3. Double-click `generate.cmd` to generate `examples/library-generated.eap`. To use your own JSON, drag it onto `generate.cmd` to create a same-named `.eap` alongside it.
4. In a compatible EA client, open the generated project. For EA 12, enable Jet 4.0 and restart EA first. See [how to open the sample](docs/usage.md#open-the-sample-in-ea-12).

## JSON example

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
- [Compatibility and internals](docs/technical.md) records the author’s tests, the template SHA-256, the six model tables, and Alpha limitations.

## Licensing

The project’s source code is under the [MIT License](LICENSE). Bundled dependencies retain their own licenses. [Third-party notices](THIRD-PARTY-NOTICES.txt)

The source and binary distributions include sample JSON. You supply your own blank EABase template to generate `.eap` files locally. Sparx templates are subject to their rights holder’s terms. Check the applicable permissions before distributing files containing Sparx template content. [Sparx Enterprise Architect EULA](https://sparxsystems.com/products/ea/17.2/eula.html)

EA Generator is an independent project with no affiliation, endorsement, or sponsorship from Sparx Systems.
