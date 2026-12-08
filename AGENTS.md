# AGENTS.md

This file provides guidance to coding agents when working with code in this repository.

## Project

Native Kotlin app to track AI coding agents (Claude Code, Codex): daily/weekly token usage, usage limits, live
sessions and Goliat, a pixel-art mascot that animates with the agent state. UI in Spanish.

- Kotlin Multiplatform + Compose Multiplatform. Targets: desktop (JVM) and Android.
- The desktop app reads the agents' local files and serves them over the LAN; the Android app polls it.
- Kotlin 2.5, Compose Multiplatform 1.13, AGP 9.5 (`com.android.kotlin.multiplatform.library`), Gradle 9.9,
  Ktor 3.6 (CIO server, desktop only), kotlinx.serialization, kotlinx-datetime.
- ktlint 2 (CLI via `JavaExec` in the root build, no plugin), kotlin.test. No UI/E2E tests.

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

Release: push a `vX.Y.Z` tag; `release.yml` builds msi/dmg/deb and an APK into a GitHub Release. The APK is
release-signed when the `ANDROID_KEYSTORE_B64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`
secrets exist, debug-signed otherwise.

## Architecture

- **Data flow**: `desktopApp` scans files → `DashboardService` builds a `Dashboard` (shared, `@Serializable`)
  every 15 s → rendered by `DashboardScreen` and served by `SyncServer` (`GET /api/dashboard`, port 47821). The
  pairing code never travels: `SyncKeys` (`shared/jvmCommonMain`, PBKDF2) derives `Authorization: Bearer <auth>` and an
  AES-GCM key; the response is the sealed JSON. Android fetches it every 5 s and renders the same screen.
- **Sources** (`shared/usage/`, pure functions, no IO):
  - `ClaudeParser`: `~/.claude/projects/**/*.jsonl` (`CLAUDE_CONFIG_DIR` overrides). `assistant` lines with
    `message.usage`; one response spans several lines with the same `message.id` + `requestId`, last wins.
  - `CodexParser`: `~/.codex/sessions/**/rollout-*.jsonl` (`CODEX_HOME`). `event_msg`/`token_count`
    `info.last_token_usage`; `input_tokens` includes `cached_input_tokens`. Model/cwd from `turn_context`.
  - `Limits.kt`: Claude from the undocumented `api.anthropic.com/api/oauth/usage` (token from
    `.credentials.json` → `claudeAiOauth.accessToken`, only set by the `claude` CLI sign-in, polled at most every
    3 min). `LimitsReader` refreshes it like the CLI (`platform.claude.com/v1/oauth/token`, CLI `client_id`) when it
    expires in < 5 min or on 401, and writes it back to `.credentials.json` keeping the other fields); Codex from the newest `rate_limits` snapshot in its rollouts.
  - `Sessions.kt`: `SessionSnapshot` per transcript (state from the last event) and `at(now)` time adjustments
    (pending Claude tool > 30 s → `Waiting`, no activity > 10 min → `Idle`, hidden).
  - `Aggregate.kt`: `summarize` → today, rolling 7 days, per-day buckets and per-model totals (local time zone).
- `AgentDirs.installed()`: agents whose data folder exists → `Dashboard.agents`; the UI lists only those.
- `desktopApp/desktop/UsageScanner`: walks files modified in the last 8 days, re-parses only when size/mtime
  change. Subagent transcripts (`subagents/`) count for usage but are not sessions.
- `shared/goliat/`: `GoliatPixels.kt` is generated from `ai-chat/src/components/goliat.tsx` (don't hand-edit);
  `goliatFrame(state, tick)` picks layers/offset/alpha per `AgentState`. `GoliatIcon` is the window icon;
  `desktopApp/icons/*` and Android `mipmap-*/ic_launcher.png` are PNG renders of it.
- `shared/ui/`: `AiUsageTheme` + `AppTheme.colors/mono/pixel`, tokens with shadcn names and the same values as
  `clock-web` (palette `#333b4b`, Geist / Geist Mono / Geist Pixel). Dark mode follows the system. No header: content
  + credit only; desktop shows a collapsible `PairCard` at the top of the dashboard (values blurred until clicked, «Regenerar código»
  swaps the token; `SyncServer` reads it per request; «Desactivar sincronización» stops the server, saved as `sync`), Android a «Desvincular» button.
- Settings: `java.util.prefs` on desktop (also stores the pairing token), `SharedPreferences` on Android.

## Conventions

- Use `AppTheme.colors` tokens, never hardcoded colors in UI (agent colors live in `agentColor`).
- Pure logic in `shared/commonMain` with tests in `commonTest`; IO only in the platform modules.
- New `Dashboard` fields need defaults so older clients keep decoding (`ignoreUnknownKeys`).
- UI text in Spanish; code, comments and docs in English. Minimal comments.
- Versions in `gradle/libs.versions.toml`. No Dependabot: dependencies are updated by hand; after a bump run
  `./gradlew lockDependencies --write-locks` and commit the `gradle.lockfile`s (OSV-Scanner reads them in CI).
- CI actions pinned to SHA with version comment.
- Commits: Conventional Commits, English, lowercase (`feat(usage): ...`, `fix(goliat): ...`).
