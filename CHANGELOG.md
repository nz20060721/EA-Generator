# Changelog

## 0.2.0 (unreleased)

- Added IR v1 and a bundled JSON Schema for UML use case input. Legacy JSON is accepted and returned in canonical form by `validate --json`.
- Added `capabilities` and `validate`, and added structured JSON responses and stable exit codes to all four commands.
- Added a SQLite backend that generates and inspects `.qea` and `.qeax` projects from a user-provided blank template. The separate Jet 4.0 backend retains `.eap` generation, `.eap` and `.eapx` inspection, the positional command, and the Windows script.
- Added a runnable Agent example and automated tests using self-created Jet and SQLite databases. The v0.2.0 Jet library project passed an open, edit, save and reopen check in EA 12.0.1209. EA 16/17 client verification is pending.

## 0.1.0 Alpha

- Generated a single UML use case diagram in a Jet 4.0 `.eap` from JSON and a blank EABase template.
- The project author verified the library example on EA 12.0.1209. [Published Alpha notes](https://github.com/nz20060721/EA-Generator/releases/tag/v0.1.0-alpha)
