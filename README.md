# AI Usage

Native Kotlin app to track your AI coding agents: daily and weekly token usage, usage limits, live sessions and Goliat, a pixel-art mascot that reacts to what the agent is doing. Desktop app plus an Android companion.

- **Kotlin Multiplatform** — shared code for desktop (JVM) and Android.
- **Compose Multiplatform** — declarative UI with Material 3.
- **Ktor** — LAN server that feeds the Android app.
- **kotlinx.serialization** + **kotlinx-datetime** — JSON parsing and local-day buckets.
- **Geist** — Geist, Geist Mono and Geist Pixel fonts.
- **ktlint** — linting and formatting; **kotlin.test** — unit tests.
- **Gradle** — build, with version catalog and wrapper.

![cover](./public/cover.webp)

## Features

- **Detection**: only the agents installed on the machine (`~/.claude`, `~/.codex`) are shown.
- **Usage**: tokens today and over the last 7 days per agent (input, output, cache), daily chart and per-model totals.
- **Limits**: Claude 5-hour and weekly limits, Codex primary/secondary rate limits, with reset countdown.
- **Live agents**: sessions active in the last 10 minutes with project, title, model, tokens and state
  (thinking, using a tool, waiting for approval, done).
- **Goliat**: animated mascot per state (speech bubble while thinking, bobbing while using tools, blinking
  bubble while waiting, calm when done, dimmed when idle).
- **Android**: enter the address and code shown in «Conectar el móvil» at the top of the desktop app (same Wi-Fi). On Android 17+ it asks for
  «Dispositivos cercanos» (`ACCESS_LOCAL_NETWORK`), required to reach the desktop on the LAN.
- **Theme**: follows the system light/dark mode.

### Data sources

| Agent       | Usage and sessions                                    | Limits                                                                                   |
| :---------- | :---------------------------------------------------- | :--------------------------------------------------------------------------------------- |
| Claude Code | `~/.claude/projects/**/*.jsonl` (`CLAUDE_CONFIG_DIR`) | `api.anthropic.com/api/oauth/usage` (`claude` CLI sign-in in `~/.claude/.credentials.json`) |
| Codex       | `~/.codex/sessions/**/rollout-*.jsonl` (`CODEX_HOME`) | `rate_limits` in the latest rollout                                                      |

> Everything is read locally and only shared with your paired phone over the LAN; the only outgoing request is
> the Claude usage endpoint, with your own token. Prompts and replies are never
> read beyond the fields listed above.

### Windows firewall

If the phone shows «Sin conexión con el escritorio», Windows is probably blocking port `47821` (common when the
network is marked as Public, where Java is blocked). In an elevated PowerShell, on your home network only:

```powershell
# Enable: mark the network as Private and allow the sync port there
Set-NetConnectionProfile -InterfaceAlias Ethernet -NetworkCategory Private
New-NetFirewallRule -DisplayName "AI Usage sync" -Direction Inbound -Protocol TCP -LocalPort 47821 -Action Allow -Profile Private
```

```powershell
# Disable: remove the rule and set the network back to Public
Remove-NetFirewallRule -DisplayName "AI Usage sync"
Set-NetConnectionProfile -InterfaceAlias Ethernet -NetworkCategory Public
```

> Use your adapter name from `Get-NetConnectionProfile` (e.g. `Wi-Fi`) instead of `Ethernet`.

## Project Structure

```
/
├── androidApp/                  # Android entry point + LAN client
├── desktopApp/
│   └── src/main/kotlin/.../aiusage/
│       ├── desktop/
│       │   ├── DashboardService.kt  # Builds the dashboard every 15 s
│       │   ├── LimitsReader.kt      # Claude endpoint + Codex rate limits
│       │   ├── SyncServer.kt        # Ktor LAN server, AES-GCM sealed responses
│       │   └── UsageScanner.kt      # Cached transcript scanner
│       └── Main.kt                  # Window, refresh loop, pairing card
├── shared/
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/font/   # Geist TTFs
│       │   └── kotlin/.../aiusage/
│       │       ├── goliat/          # Mascot sprite and animations
│       │       ├── ui/              # Theme, cards, dashboard and pairing screens
│       │       ├── usage/           # Parsers, limits, sessions, aggregation
│       │       ├── App.kt           # Base layout (content + credit)
│       │       ├── Dashboard.kt     # Data shared by desktop and Android
│       │       └── Sync.kt          # JSON, auth and pairing helpers
│       └── commonTest/              # Unit tests
├── gradle/libs.versions.toml        # Dependency versions
└── build.gradle.kts                 # ktlint tasks
```

## Available Scripts

| Command                                                 | Action                     |
| :------------------------------------------------------ | :------------------------- |
| `./gradlew :desktopApp:run`                             | Run the desktop app        |
| `./gradlew :androidApp:assembleDebug`                   | Build the debug APK        |
| `./gradlew :desktopApp:packageDistributionForCurrentOS` | Build the native installer |
| `./gradlew ktlintCheck`                                 | Lint                       |
| `./gradlew ktlintFormat`                                | Fix lint issues            |
| `./gradlew allTests :desktopApp:test`                   | Run unit tests             |

---

Developed by Héctor Olivares Sánchez.

Inspired by [phonebox](https://github.com/ersinkoc/phonebox).
