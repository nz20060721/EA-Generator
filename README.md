<div align="center">

# Sparx Enterprise Architect-Generator

**Turn JSON into UML diagrams you can open and edit in Enterprise Architect.**

Create a project with several diagrams, export an existing model, compare revisions, or let an Agent run the same workflow through MCP.

[Download v0.5.0](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/tag/v0.5.0) · [See the results](#see-the-results) · [Quick start](#quick-start) · [Layout Intelligence](#layout-intelligence-in-v050) · [Agent CLI and MCP](#agent-cli-and-mcp) · [简体中文](README.zh-CN.md)

[![Maven CI](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/actions/workflows/maven.yml/badge.svg?branch=main)](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/actions/workflows/maven.yml)
[![MIT license](https://img.shields.io/badge/license-MIT-267B78)](LICENSE)

</div>

## See the results

![Automotive dealership service components and interfaces rendered in Enterprise Architect 12](examples/dealership-service-components.png)

*An editable dealership service component diagram rendered in EA 12. The [source JSON](examples/dealership-service.json) includes this view and six other diagrams in one project.*

| Use cases | Classes |
| :---: | :---: |
| [![Dealership use case diagram in EA 12](examples/dealership-service-use-cases.png)](examples/dealership-service-use-cases.png) | [![Dealership class diagram in EA 12](examples/dealership-service-class-diagram.png)](examples/dealership-service-class-diagram.png) |
| [Actors and their interactions](examples/dealership-service-use-cases.json) | [Attributes, operations, and associations](examples/dealership-service-class-diagram.json) |

### Four more views of the same dealership

Each preview below is drawn from the [same seven-diagram JSON model](examples/dealership-service.json). Open an image for the full-size preview.

| Sequence · Book a service appointment | Activity · Authorize and complete a repair |
| :---: | :---: |
| [![Four lifelines follow a vehicle owner's appointment request to confirmation](examples/dealership-service-sequence.png)](examples/dealership-service-sequence.png) | [![Service advisor and technician swimlanes branch on owner approval](examples/dealership-service-activity.png)](examples/dealership-service-activity.png) |
| Request → reserve a workshop slot → confirm | Check in → inspect → authorize or decline → release |

| State machine · Repair order lifecycle | Deployment · Dealership runtime |
| :---: | :---: |
| [![Repair order states include cancellation, quality check, and rework](examples/dealership-service-state-machine.png)](examples/dealership-service-state-machine.png) | [![The service JAR deploys to a JVM linked to clients and backend servers](examples/dealership-service-deployment.png)](examples/dealership-service-deployment.png) |
| Open → authorize → repair → quality check, with rework and cancellation paths | Owner and advisor clients → dealer service JVM → management and inventory servers |

The seven diagrams share three packages. EA 12.0.1209 opened all seven from the generated `.eap`. CLI checks also found all seven in the generated `.qea` and `.qeax` files.

## What you can do

| I want to… | EA Generator gives me… |
| --- | --- |
| Turn a specification into diagrams | A native `.eap`, `.qea`, or `.qeax` project with support for seven UML diagram types. Diagrams can share a package in one project. |
| Control how a diagram is laid out | Automatic arrangement, pinned positions, custom sizes, and reuse of previously saved node rectangles for use case, class, and component diagrams. |
| Read an existing EA project | A read-only inventory with `inspect`, a raw snapshot of readable project tables with `export`, or portable model JSON with `export --ir`. |
| Review a model change | A JSON diff between projects, snapshots, or model files. Keep the input JSON in Git to review model changes as text. |
| Apply a small edit safely | A preview and transactional update for diagram names, element names, and element notes in QEA/QEAX. Apply with a backup and use the receipt to roll back. |
| Move structural UML between tools | XMI 2.5.1 import and export for the supported use case, class, component, and deployment subset. |
| Give an Agent an EA workflow | A CLI with machine-readable results and errors, plus a local MCP server with 10 tools. |

## Quick start

1. Install Java 17 or later and extract the [v0.5.0 binary ZIP](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/download/v0.5.0/EA-Generator-0.5.0-bin.zip). Run the commands below from the extracted folder.
2. Validate the bundled dealership model. This step needs only Java.

   ```sh
   java -jar ea-generator.jar validate examples/dealership-service.json --json
   ```

3. Copy your own compatible, closed [blank EA template](docs/usage.md#get-a-blank-template) into the folder. This example uses a Jet 4 template. EA Generator writes to a new file and preserves the template.

   ```sh
   java -jar ea-generator.jar generate examples/dealership-service.json --template blank.eapx --output dealership.eap
   java -jar ea-generator.jar inspect dealership.eap --json
   ```

4. Open `dealership.eap` in Enterprise Architect. The seven editable diagrams are under **Service Workflow**, **Domain Model**, and **Integration Architecture**. For a SQLite project, use a compatible `.qea` or `.qeax` template and a matching SQLite output extension.

Building from source? Run `mvn clean verify` with JDK 17 and Maven and use `target/ea-generator.jar` in the same commands. To write your own model, start with the [examples](examples), [JSON Schema](src/main/resources/schema/ea-generator.schema.json), or [model format guide](docs/model-format.md).

## Layout Intelligence in v0.5.0

These previews use node coordinates and associations read from the EAP files generated by v0.4.0 and v0.5.0 from the same [order desk model](examples/layout-comparison.json). The new use case layout orders the cases by their linked actors, removing the crossings in this example.

| v0.4.0 | v0.5.0 |
| :---: | :---: |
| [![Order task associations cross in the old layout](examples/layout-before.png)](examples/layout-before.png) | [![Order tasks align with their actors in the new layout](examples/layout-after.png)](examples/layout-after.png) |

Run these commands from the extracted folder with your own blank Jet 4 template. The [pinned example](examples/layout-pinned.json) fixes the portal at `(68, 70)` with a size of `250 × 100`, sets only the order service width, and lets the generator place the remaining nodes.

```sh
java -jar ea-generator.jar generate examples/layout-comparison.json --template blank.eapx --output orders.eap
java -jar ea-generator.jar generate examples/layout-pinned.json --template blank.eapx --output pinned.eap
java -jar ea-generator.jar generate examples/layout-comparison.json --template blank.eapx --output regenerated.eap --layout-from orders.eap
```

Add `layout: {"x": 68, "y": 70, "width": 250, "height": 100}` to an element. Supply `x` and `y` together to fix its position. Specify either size field independently. When every node has a position, the generator uses all those coordinates as written. To keep edits made in EA, save and close the source project before passing it to `--layout-from`. Explicit fields take precedence over inherited rectangles. [Layout fields, strategy, and matching rules](docs/model-format.md#diagram-layout)

## Preview a change to an existing project

Suppose `order.qea` is an order project and `desired.json` adds the note `Customer places an order.` to the Customer element. Export the current model, save your edited copy as `desired.json`, and review the diff before writing anything. Run these commands in Bash or PowerShell 7+ to save JSON as UTF-8.

```sh
java -jar ea-generator.jar export order.qea --ir > current.json
java -jar ea-generator.jar diff order.qea desired.json --json > changes.json
java -jar ea-generator.jar update order.qea changes.json --dry-run --json
```

For this edit, the preview reports `dryRun: true`, `field: "notes"`, `before: null`, and `after: "Customer places an order."`. The QEA file stays byte-for-byte identical. To apply an eligible patch, use `--backup` and save the receipt for `rollback`. The tool checks the project revision and the original field value before committing. [Update and rollback commands](docs/agent-cli.md#transactional-update)

## Agent CLI and MCP

Give an Agent the model requirements, the blank template, and the output path. A typical call sequence is `capabilities` → `validate` → `generate` → `inspect`. The `--json` response gives the Agent the output path, diagram inventory, and validation errors with the offending field when available. [CLI contract and error codes](docs/agent-cli.md)

For a local MCP client such as Codex, configure absolute paths for the JAR and workspace.

```toml
[mcp_servers.ea_generator]
command = "java"
args = ["-jar", "/path/to/ea-generator.jar", "mcp", "--workspace", "/path/to/ea-workspace"]
```

The Agent can call `ea_validate`, `ea_generate`, and `ea_inspect` for creation, or `ea_export`, `ea_diff`, and `ea_update` to review an existing project and preview eligible edits. File access is bounded by the configured workspace. [Tool arguments and configuration](docs/mcp.md)

In a **two-case pilot** with GPT-6.2 Sol High, the direct-generation route passed **1 of 2** independent database checklists, and the route using EA Generator passed **2 of 2**. Their median times were **90.8 s** and **12.4 s** respectively. [Benchmark setup, per-run checks, token counts, and runner](docs/benchmark.md)

## Compatibility and limits

| Project format | Supported operations | Evidence |
| --- | --- | --- |
| Jet 4 `.eap` | Generate, inspect, export, diff | **Verified** in EA 12.0.1209. Open, edit, save, and reopen. |
| SQLite `.qea` | Generate, inspect, export, diff, update, rollback | **Verified** in EA 17.2.0.1721 (64-bit, Build 1721) using a local QEA. CLI update and rollback are **Database-tested**. |
| SQLite `.qeax` | Generate, inspect, export, diff, update, rollback | **Verified** in the same EA build using a separately generated local QEAX. CLI update and rollback are **Database-tested**. |

In EA 17, each SQLite format opened all seven dealership diagrams and displayed the Chinese library example. Both retained an edited component name, position, width, and height after a client restart and passed post-edit `inspect` and SQLite integrity checks. The client adjusted the tested use case to a proportional width when the diagram was saved. Other EA 16/17 builds and concurrent access to a network-shared QEAX remain **Unverified**. [EA 17 test report and screenshots](docs/ea17-compatibility.md)

Generation uses a blank template that you supply. Transactional updates cover diagram names, element names, and element notes. Structural changes, layout changes, and Jet writes to existing projects are outside the update scope. The [XMI profile](docs/model-format.md#xmi-profile) covers structural UML. For sequence, activity, and state machine diagrams, use EA projects or the supported JSON model.

The next steps are expanding guarded edits and checking XMI exchange with another UML client. [Technical details](docs/technical.md) · [Release notes](https://github.com/nz20060721/Sparx-Enterprise-Architect-Generator/releases/tag/v0.5.0) · [Third-party notices](THIRD-PARTY-NOTICES.txt)
