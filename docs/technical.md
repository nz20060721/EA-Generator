# Compatibility and internals

[Project home](../README.md) · [简体中文](technical.zh-CN.md)

## Alpha scope

EA Generator 0.1.0 Alpha uses Java 17 and Jackcess 5.0.0 to write a Jet 4.0 `.eap` file from UTF-8 JSON and a compatible blank EABase template. Each input produces one root model, one package, and one UML use case diagram. QEA/QEAX and other UML diagram types are outside this version’s supported formats and features. This is an early preview for evaluation. [Published Alpha release notes](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha)

Generation writes to a temporary copy of the template and moves it to the requested output path only after the write succeeds. The template is kept intact. Generation runs without the EA client or its automation interface. [Generator implementation](../src/main/java/io/eagenerator/EapGenerator.java)

## Compatibility tests

These results are from the project author’s Alpha validation. The EA client tested was **Enterprise Architect 12.0.1209**.

| File | Jackcess detection | Observed result |
| --- | --- | --- |
| `EABase.eap` and `EAExample.eap` supplied with EA 12.0.1209 | `V1997 [VERSION_3]` | Both were readable. Jackcess refused to write when the author tried to rename the root package in a copy of the blank template. |
| Blank Schema 1220 Jet 4.0 template used for the Alpha tests | `V2000 [VERSION_4]` | The template could be written and read back, including Chinese names. |
| Library project generated from [`examples/library.json`](../examples/library.json) | `V2000 [VERSION_4]` | With Jet 4.0 enabled, the author opened, edited, saved, and reopened the project in EA 12.0.1209. |

Jackcess supports Access 97 databases in read-only mode. For EA 12.1 and earlier, Sparx documents how to enable Jet 4.0 and restart the client. [Jackcess format support](https://jackcess.sourceforge.io/faq.html) · [Sparx Jet 4.0 setup](https://sparxsystems.com/support/faq/modelingfaq.html)

### Template SHA-256

SHA-256 of the **specific template file used in the Alpha tests**:

```text
EFD3F7EF3997DE7041CD53CDCFF69DCC91B05E6FECF752926ECCA7B0F1AFBD0F
```

Compatible blank templates can have a different hash. For acquisition and validation steps, see [Get a blank template](usage.md#get-a-blank-template).

## Model tables

The generator writes to six EA model tables. In the author’s comparison, their column names, field types, and AutoNumber settings matched the local EA 12 template.

| Table | Contents in the full library example |
| --- | --- |
| `t_package` | Two rows for the root model and its child package. The child package’s `Parent_ID` points to the root. |
| `t_object` | Seven rows for the child package’s corresponding object, two actors, and four use cases. |
| `t_diagram` | One diagram with `Diagram_Type` set to `Use Case`. |
| `t_diagramobjects` | Six element placements. EA stores `RectTop` and `RectBottom` as negative coordinates. |
| `t_connector` | Five connectors with references to the related objects: three associations, one include, and one extend. |
| `t_diagramlinks` | Five diagram links, one for each connector on the diagram. |

Jackcess readback checked the package hierarchy, Chinese names, element rectangles, relationship endpoints, and diagram link references. In an earlier validation run, the author used the EA 12.0.1209 automation interface to read six diagram elements and five connectors and export the [library diagram image](../examples/library-ea12.png). The author also checked that edits to element names and positions persisted after the project was reopened. The EA automation interface was used only for that validation.

## Third-party terms

The [MIT License](../LICENSE) covers the project’s own source. Bundled dependencies such as Jackcess, Jackson, and SLF4J follow their respective licenses, with details in the [third-party notices](../THIRD-PARTY-NOTICES.txt).

Obtain the blank EABase template yourself. The source and binary distributions provide sample JSON so you can generate an `.eap` locally using your own template. Sparx template content is subject to its rights holder’s terms. Check the applicable permissions before distributing files that contain it. [Sparx Enterprise Architect EULA](https://sparxsystems.com/products/ea/17.2/eula.html)
