# Blockmate development

Read the implementation notes in [CLAUDE.md](CLAUDE.md) and the [data layer guide](docs/DATA_LAYER_README.md).

- Use Java and Groovy Gradle scripts. Keep the app offline and store money in integer cents.
- Provide English and Simplified Chinese resources for every user-facing string.
- Keep the ledger append-only. Route data access through the repository and test changes to calculations with JUnit.
- Run `bash ./gradlew testDebugUnitTest assembleDebug` before committing. Report the test count.
- Record changes in [the contribution log](docs/CONTRIBUTIONS.md) by role.
