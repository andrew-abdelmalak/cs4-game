# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.2.0] - 2026-12-14

### Added

- Swing desktop GUI (`views`, `controller`) built on the unchanged engine, written in 2026. The original themed course GUI source was lost, so this is a new implementation. Sprites are drawn in code.
- Runnable jar: `mvn package` sets `Main-Class` to `views.GuiMain` and bundles `heroes.csv`.
- Headless controller tests (`tests.GameControllerTest`).
- `THIRD_PARTY.md`.
- A project site with a playable browser build of the engine, compiled with TeaVM, and a GitHub Pages workflow.

### Changed

- Documentation uses the project name instead of course and milestone labels, and the repository links are updated.
- Maven plugin and GitHub Actions updates.
- The README and site state the full test count: 317.

## [1.1.0] - 2026-11-14

### Added

- Maven build configuration (`pom.xml`) for Java 17 and JUnit 4.13.2.
- Console entry point (`engine.ConsoleMain`) with `--demo` walkthrough and interactive terminal play.
- Gameplay test suite (`tests.EngineGameplayTest`) covering hero loading, movement, combat, specials, curing, and CLI execution.
- Architecture and turn-loop diagrams (`docs/diagrams/`), community health files (`.github/`), and CodeQL/Dependabot workflows.

### Changed

- Updated `README.md` with verified mechanics, complete 9-hero roster table from `heroes.csv`, and working Maven and `javac` commands.
- Replaced Franco-Arabic comments and variable names in `Game`, `Hero`, and `Zombie` with English identifiers, and deduplicated spawn-placement loops in `Game`.

### Fixed

- Fixed `Medic.useSpecial()` so healing a full-HP hero succeeds without throwing `InvalidTargetException` and removed the redundant `setSpecialAction(false)` call in the adjacency fallback branch.
- Fixed test-order dependency in `M1PublicTests.testConstructorInitializationZombie()` by resetting `Zombie.ZOMBIES_COUNT` and added `@AfterClass` cleanup for temporary `test_*.csv` files.
- Silenced `-Xlint:serial` warnings across all five classes in `exceptions` with `@SuppressWarnings("serial")`.

## [1.0.0] - 2026-03-19

### Added

- Initial published release of *The Last of Us: Legacy* Java game engine (`engine`, `exceptions`, `model.characters`, `model.collectibles`, `model.world`) with `heroes.csv` and course test suites (`M1PublicTests`, `M2PublicTests`).

[Unreleased]: https://github.com/andrew-abdelmalak/last-of-us-legacy/compare/v1.2.0...HEAD
[1.2.0]: https://github.com/andrew-abdelmalak/last-of-us-legacy/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/andrew-abdelmalak/last-of-us-legacy/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/andrew-abdelmalak/last-of-us-legacy/releases/tag/v1.0.0
