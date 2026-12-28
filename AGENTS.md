# Repository Guidelines

## Project Structure & Module Organization

Olympus targets Minecraft 26.3 on NeoForge and requires Curios and GeckoLib. Check `gradle.properties` for current versions.

- `common/src/main/`: shared entry point, platform API, and resources.
- `neoforge/src/main/java/dev/xylonity/olympus/`: gameplay in `common/`, rendering in `client/`, plus `registry/`, `network/`, `config/`, and `mixins/`.
- `neoforge/src/main/resources/`: assets under `assets/olympus/`, gameplay data under `data/olympus/`, and loader metadata under `META-INF/`.
- `neoforge/src/gameTest/`: server and client regression tests in the separate `olympus_tests` mod. Keep it out of release JARs.
- `fabric/`: loader scaffold, currently disabled in `settings.gradle`.
- `buildSrc/src/main/groovy/`: shared Gradle conventions. Dependency versions and mod metadata live in `gradle.properties`.

## Build, Test, and Development Commands

Use Java 25 and the checked-in Gradle 9.2.0 wrapper. Run from the repository root; on Unix, replace `.\gradlew.bat` with `./gradlew`.

| Command | Purpose |
| --- | --- |
| `.\gradlew.bat build` | Compile enabled modules, run checks including server GameTests, and package JARs under each module's `build/libs/`. |
| `.\gradlew.bat check` | Run verification tasks including server GameTests. |
| `.\gradlew.bat :neoforge:runGameTestServer` | Run the dedicated server regression suite. |
| `.\gradlew.bat :neoforge:runClientTest` | Run server GameTests, copy their world, then run automated checks in a hidden Minecraft client. Requires a graphical session. |
| `.\gradlew.bat :neoforge:verifyMigration` | Run the NeoForge build and both regression suites. |
| `.\gradlew.bat :neoforge:runClient` | Launch the development client. |
| `.\gradlew.bat :neoforge:runServer` | Launch the dedicated development server. |
| `.\gradlew.bat :neoforge:runData` | Generate resources into `neoforge/src/generated/resources/`; review changes before committing. |

## Coding Style & Naming Conventions

Use four-space indentation and same-line opening braces. Follow existing `dev.xylonity.olympus` packages, `PascalCase` types, `lowerCamelCase` methods/fields, and `UPPER_SNAKE_CASE` constants. Resource names use `lower_snake_case`, such as `harpy_spawn_egg`. Keep client-only code in `client/`. No formatter or linter is configured; match nearby code and honor `.gitattributes` line endings.

## Items, Abilities & Configuration

- Register items in `OlympusItems`. Keep item behavior in `common/item/` and check `OlympusServerEvents` for related combat and player events. Update both `assets/olympus/lang/en_us.json` and `de_de.json` for new player-facing text.
- Define configurable values for new items and abilities in `config/OlympusConfig.java`. Use the same values for gameplay and tooltips. `OlympusNeoForge` registers `olympus-server.toml` as `ModConfig.Type.SYNCED`.
- World overrides live in `<world>/syncedconfig/olympus-server.toml`. The global fallback is `config/olympus-server.toml` under the run directory (e.g. `neoforge/runs/client/`). When migrating older worlds, copy custom settings from the world's `serverconfig/` to `syncedconfig/`.

## Testing Guidelines

- Extend `OlympusGameTests.java` for gameplay and payload codecs, and `OlympusClientTests.java` for rendering, effects, and client handlers.
- Run `build` for code changes. For client, networking, or migration changes, run `.\gradlew.bat build :neoforge:verifyMigration` as in CI. Check dedicated-server startup for server-facing changes and inspect runtime logs. Verify visual changes and world generation in-game using disposable worlds.
- Check `results.xml` and `client-results.json` under `neoforge/build/reports/gametest/`. Test runs can replace worlds and settings under `neoforge/runs/gametest/` and `neoforge/runs/client-test/`. Keep personal saves outside these directories.

## Commit & Pull Request Guidelines

History favors short, emoji-prefixed English summaries describing one change, such as `🐛 Fix marble column alignment`; no formal Conventional Commits scheme is established. Keep commits focused. PRs should explain behavior changes, link relevant issues, list validation performed, and include screenshots or clips for visual changes. Exclude build outputs and development worlds.

## Licensing & Agent Instructions

Read `LICENSE` and `ASSETS_LICENSE`. Preserve attribution to Xylonity and mongoose_artist and respect separate asset restrictions.

CI and releases share `.github/actions/build-neoforge/action.yml`. When adding CI, adapt the saved [reuse-github-ci skill](C:/Users/wsj31/.codex/skills/reuse-github-ci/SKILL.md) to this Gradle project. Preserve the Telegram fallback. If either the App API ID or Hash is missing, use the Bot API and skip local-service builds. Attach files up to 50 MB and provide download links above that limit.
