# Contributing

Issues and pull requests are welcome.

- Build and test with `./gradlew build` and `./gradlew runGameTestServer`. Both run in CI.
- Rules that do not need the game (speed, connections, routing, extraction) live in the `logic`
  package and should come with a unit test.
- Behaviour that needs the world should come with a game test in `gametest/PipeGameTests.java`.
- `src/generated` is written by `./gradlew runData`; do not edit it by hand. Commit the regenerated
  files with your change.
- Do not add Create's or BuildCraft's art or code to the repository. Create's assets are All Rights
  Reserved; reference them from the installed mod instead, as the cog model does.
