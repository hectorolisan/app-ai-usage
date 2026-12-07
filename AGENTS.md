# AGENTS.md

This file provides guidance to coding agents when working with code in this repository.

## Project

Native Kotlin app to track AI coding agents (Claude Code, Codex): daily/weekly token usage, usage limits, live
sessions and Goliat, a pixel-art mascot that animates with the agent state. UI in Spanish.

- Kotlin Multiplatform + Compose Multiplatform. Targets: desktop (JVM) and Android.
- The desktop app reads the agents' local files; the Android app connects to it over the LAN.
- Kotlin 2.5, Compose Multiplatform 1.13, AGP 9.5 (`com.android.kotlin.multiplatform.library`), Gradle 9.9.
- ktlint 2 (CLI via `JavaExec`, no plugin), kotlin.test. No UI/E2E tests.

## Commands

```bash
./gradlew :desktopApp:run              # run desktop app
./gradlew :androidApp:assembleDebug    # build debug APK
./gradlew ktlintCheck                  # lint
./gradlew ktlintFormat                 # autofix lint
./gradlew allTests :desktopApp:test    # unit tests
./gradlew :desktopApp:packageDistributionForCurrentOS  # msi/dmg/deb
```

Verify with `./gradlew ktlintCheck allTests :desktopApp:test`.

Release: push a `vX.Y.Z` tag; `release.yml` builds msi/dmg/deb and a debug-signed APK into a GitHub Release.

## Architecture

- `shared/`: KMP module (`jvm` + `androidLibrary`). Models, pure logic, Compose UI and theme.
  - `ui/Theme.kt`: `AiUsageTheme` + `AppTheme.colors/mono/pixel`. Tokens with shadcn names, same values as
    `clock-web` (palette `#333b4b`, Geist / Geist Mono / Geist Pixel). Dark mode follows the system.
  - `ui/Accent.kt`: primary color choices (Tailwind 4 tones). Persisted under `accent` in `SettingsStore`.
  - `ui/Credit.kt`: footer credit (Canary flag pixel heart + link).
  - `composeResources/font/`: Geist TTFs (OFL, license in `composeResources/files/`).
- `desktopApp/`: JVM entry point, `java.util.prefs` settings.
- `androidApp/`: Android entry point, `SharedPreferences` settings.

## Conventions

- Use `AppTheme.colors` tokens, never hardcoded colors in UI.
- Pure logic in `shared/commonMain` with tests in `commonTest`.
- UI text in Spanish; code, comments and docs in English. Minimal comments.
- Versions in `gradle/libs.versions.toml`. No Dependabot: dependencies are updated by hand.
- CI actions pinned to SHA with version comment.
- Commits: Conventional Commits, English, lowercase (`feat(usage): ...`, `fix(goliat): ...`).
