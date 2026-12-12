# EA Generator v0.4.0

Generate sequence, activity, state machine, and deployment diagrams alongside the existing use case, class, and component diagrams. Existing IR v1 and legacy use-case JSON remain valid.

- Read accessible project tables as JSON, export supported diagrams as portable IR, and compare projects, snapshots, and JSON models.
- Preview, apply, and undo guided name and notes edits on QEA and QEAX. Writes check the snapshot revision and old values, keep stable GUIDs, and require a full pre-write backup.
- Exchange the documented structural UML XMI subset and expose the same operations through a local MCP server.
- Run synthetic regressions for EAP, QEA, and QEAX and reproduce the [paired Agent benchmark](benchmark.md) locally.

EA 16/17 QEA/QEAX client testing remains pending. Jet 4 updates and structural rewrites are outside the transactional editor. See the [model format](model-format.md) and [compatibility details](technical.md) for exact boundaries.
