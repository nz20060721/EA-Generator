# Usage guide

[Project home](../README.md) · [简体中文](usage.zh-CN.md)

## Get a blank template

For `.qea` or `.qeax`, obtain a compatible blank SQLite project or use the **Base Project (QEA) - SQLite** from the [Sparx Systems repositories page](https://sparxsystems.com/resources/repositories/). Close it in EA before using it as the template. Follow the [Agent CLI example](agent-cli.md) for the current SQLite workflow.

### Jet 4.0

The generator needs a writable, blank Jet 4.0 EABase template that you obtain yourself. The release contains the generator and sample JSON. The template comes from Sparx Systems or from a compatible blank template you already have.

1. In the **Schema 1220** section of the [Sparx Systems repositories page](https://sparxsystems.com/resources/repositories/), find **Base Project (EAPX) - Microsoft Jet 4.0** and download `eabase-1220-jet4.zip`. It contains `EABase_JET4.eapx`.
2. For the Windows script, place the extracted file at `templates/EABase-1220-Jet4.eapx`, relative to the folder containing `generate.cmd`. The same path works for a compatible blank template you already have. The command line also accepts an explicit path to a compatible `.eap` or `.eapx` template.

If your archive tool reports a checksum error when extracting the official ZIP, request a valid download from Sparx Systems or use a compatible blank template you already have.

Use `inspect` to check the file format and model table row counts. A blank template has one root model package in `t_package` and no rows in the other five [model tables](technical.md#model-tables). Jet 3.x templates and projects that already contain a model are unsupported.

## Open the sample in EA 12

1. In EA 12, go to **Tools → Options → General**, enable **Use JET 4.0 - requires restart**, then close and reopen EA. [Sparx instructions for EA 12.1 and earlier](https://sparxsystems.com/support/faq/modelingfaq.html)
2. From the EA start page, choose **Open File** and open `examples/library-generated.eap`.
3. In the Project Browser, expand **图书借阅系统 → 借阅用例** (Library borrowing system → Borrowing use cases) and double-click **图书借阅用例图** (Library borrowing use case diagram). These labels come from the bundled Chinese-language sample.

Java and the template are sufficient to generate the file. Viewing and editing it requires a compatible EA client.

## JSON input

Save inputs as UTF-8. Start with the [multi-diagram project](../examples/library-project.json), the [single component diagram](../examples/component-ir.json), or the [single use case diagram](../examples/use-case-ir.json). See the [JSON Schema](../src/main/resources/schema/ea-generator.schema.json) and [CLI contract](agent-cli.md) for IR v1.

The table below covers the legacy [`examples/library.json`](../examples/library.json), which continues to generate one use case diagram.

| Field | Value |
| --- | --- |
| `model`, `packageName`, `diagram` | Nonblank, single-line names for the root model, package, and diagram. Each can be up to 255 characters. |
| `actors`, `useCases` | Arrays with at least one item each. Each item needs an `id` unique across both arrays and a `name`. The `notes` and `layout` fields are optional. |
| `relationships` | Array of objects containing `type`, `from`, and `to`. The endpoints must refer to two different element IDs. Use `[]` for a diagram without relationships. |

| Relationship type | Endpoints |
| --- | --- |
| `association` | An actor and a use case, in either order. |
| `include` | From the base use case to the included use case. |
| `extend` | From the extending use case to the extended use case. |

Element IDs must be nonblank and have no leading or trailing whitespace. Duplicate relationships are rejected, including an association repeated with its endpoints reversed.

Automatic layout places actors and use cases on opposite sides of the diagram and orders them by their connections. Add `layout` to fix a node's coordinates or set its size. EA renders the connectors and lets you edit the diagram. [Layout fields and regeneration](model-format.md#diagram-layout)

## Build from source

With JDK 17 or later and Maven installed, run this in the repository root.

```sh
mvn clean verify
```

This builds `target/ea-generator.jar`. On Windows, `generate.cmd` looks there first and falls back to `ea-generator.jar` in the script’s directory. The binary ZIP supplies that root-level JAR.

## Command line

From the extracted binary directory, run the following to inspect the template, generate a project at a custom output path, and inspect the result. When using a source build, replace `ea-generator.jar` with `target/ea-generator.jar`.

```powershell
java -jar ea-generator.jar inspect templates/EABase-1220-Jet4.eapx
java -jar ea-generator.jar generate examples/library.json templates/EABase-1220-Jet4.eapx examples/another-library.eap
java -jar ea-generator.jar inspect examples/another-library.eap
```

The Jet output must end in `.eap`. SQLite output uses `.qea` or `.qeax`. The parent folder must already exist. If the destination file already exists, the generator reports the conflict and leaves the file in place.
