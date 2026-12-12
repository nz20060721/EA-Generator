# Project IR v1

[JSON Schema](../src/main/resources/schema/ea-generator.schema.json) · [CLI](agent-cli.md) · [Compatibility](technical.md)

The v0.4.0 loader accepts legacy use-case JSON, single-diagram IR, and project IR. A project has `irVersion: 1`, `kind: "project"`, a `model` name, and one or more `diagrams`. Each diagram has a `kind`, `packageName`, `diagram` name, `elements`, and `relationships`. Elements have `id`, `kind`, and `name`; `notes` are optional. Relationship endpoints refer to IDs local to that diagram. Package and diagram names together identify a diagram within input JSON.

| Kind | Elements | Relationships and fields |
| --- | --- | --- |
| `use-case` | `actor`, `useCase` | `association`, `include`, `extend` |
| `class` | `class`, with optional attributes and operations | `association`, optional `name`, `sourceMultiplicity`, `targetMultiplicity` |
| `component` | `component`, `interface` | `dependency`, `realization` |
| `sequence` | `lifeline`, `actor` | `message`, `asyncMessage`, `reply`; array order defines message order |
| `activity` | `action`, `initial`, `final`, `decision`, `merge`, `fork`, `join`, `partition` | `controlFlow` with optional `guard`; a node’s optional `lane` refers to a local partition |
| `state-machine` | `state`, `initial`, `final` | `transition` with optional `event`, `guard`, `effect` |
| `deployment` | `node`, `device`, `executionEnvironment`, `artifact` | `deploy` from an artifact to a target; `communicationPath` between targets |

[Three-diagram library example](../examples/library-project.json) · [Four-diagram order example](../examples/order-fulfilment.json)

Activity forks require one input and at least two outputs. Joins require at least two inputs and one output. Subgraphs such as combined sequence fragments, hierarchical state regions, and nested deployment containers are outside IR v1. Run `validate --json` for constraints involving references, graph degree, or UTF-16 string length.

## Project snapshots and portable IR

`export PROJECT --json` returns a versioned snapshot of accessible repository tables, preserving column definitions, values, EA GUIDs, geometry, classes, members, and unrecognized model records. Column and table names use lowercase. Rows are canonicalized for comparison. Tagged JSON values represent binary and temporal values. The SHA-256 `revision` covers the exported representation. The EA file remains the source for DB indexes, system data, and file recovery.

`export PROJECT --ir` projects supported diagrams and relationships into authoring JSON. Element IDs use their EA GUIDs. Diagram layout, EA extensions, package nesting, visibility, and unplaced content are outside portable IR. Use the table snapshot when that information matters. Unsupported diagram features that cannot be represented by the projection return an error with the reason.

Within a generated diagram, a local input element ID maps to a reproducible EA GUID under that diagram’s GUID. A generated project keeps its own GUID namespace. Updates use existing EA GUIDs and preserve local row IDs and GUIDs.

## XMI profile

XMI models use UML classifiers, dependencies, associations, interface realizations, include and extend links, communication paths, and deployments. Each source diagram is represented by a UML package. A namespaced XMI extension preserves the source package name, diagram kind, and element IDs on round-trip. The subset covers use case, class, component, and deployment diagrams, local end references, comments, primitive member type names, operation parameters and return types, and numeric or unlimited multiplicity. Import accepts the documented subset and rejects unsupported constructs. EA’s native extensions, UMLDI, behavior diagrams, and external references are outside this profile.

```sh
java -jar target/ea-generator.jar xmi-export examples/library-project.json library.xmi
java -jar target/ea-generator.jar xmi-import library.xmi > library-imported.json
java -jar target/ea-generator.jar diff examples/library-project.json library-imported.json --json
```
