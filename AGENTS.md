# Working on EA Generator

- EA Generator turns a JSON model into an EA project with use case, class, or component diagrams. Start with the [README](README.md) or [简体中文 README](README.zh-CN.md) for the current scope and workflow.
- Build and test from the repository root with JDK 17 and `mvn clean verify`. The tests create their SQLite and Jet fixtures locally from [synthetic test data](src/test/resources/synthetic-ea.sql). Use that data for repository tests and CI.
- The [Agent CLI contract](docs/agent-cli.md) documents JSON responses and exit codes. Check [Main.java](src/main/java/io/eagenerator/Main.java) and [CliFailure.java](src/main/java/io/eagenerator/CliFailure.java) when editing CLI examples. Use the [project IR example](examples/library-project.json), [schema](src/main/resources/schema/ea-generator.schema.json), and [Python workflow](examples/agent-workflow.py) as integration references.
- Real project generation requires a compatible blank template that the user is authorized to use. Keep official templates and projects containing their content out of the repository and CI.
- Update both README languages together when project guidance changes. Describe EA client verification separately from database tests and follow the evidence recorded in [compatibility and internals](docs/technical.md).
