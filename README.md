# AI Usage

Native Kotlin app to track your AI coding agents: daily and weekly token usage, usage limits, live sessions and
Goliat, a pixel-art mascot that reacts to what the agent is doing.

- **Kotlin Multiplatform** — shared code for desktop (JVM) and Android.
- **Compose Multiplatform** — declarative UI with Material 3.
- **Geist** — Geist, Geist Mono and Geist Pixel fonts.
- **ktlint** — linting and formatting; **kotlin.test** — unit tests.
- **Gradle** — build, with version catalog and wrapper.

![cover](./public/cover.webp)

## Project Structure

```
/
├── androidApp/                  # Android entry point
├── desktopApp/                  # Desktop entry point
├── shared/
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/
│       │   │   └── font/        # Geist TTFs
│       │   └── kotlin/.../aiusage/
│       │       ├── ui/
│       │       │   ├── Accent.kt        # Primary color choices
│       │       │   ├── AccentPicker.kt  # Color picker
│       │       │   ├── Credit.kt        # Footer credit
│       │       │   └── Theme.kt         # Tokens, typography, dark mode
│       │       ├── App.kt               # Base layout
│       │       ├── Format.kt            # Number formatting
│       │       └── Settings.kt          # Key-value settings store
│       └── commonTest/          # Unit tests
├── gradle/libs.versions.toml    # Dependency versions
└── build.gradle.kts             # ktlint tasks
```

## Available Scripts

| Command                                               | Action                      |
| :---------------------------------------------------- | :-------------------------- |
| `./gradlew :desktopApp:run`                           | Run the desktop app         |
| `./gradlew :androidApp:assembleDebug`                 | Build the debug APK         |
| `./gradlew :desktopApp:packageDistributionForCurrentOS` | Build the native installer |
| `./gradlew ktlintCheck`                               | Lint                        |
| `./gradlew ktlintFormat`                              | Fix lint issues             |
| `./gradlew allTests :desktopApp:test`                 | Run unit tests              |

---

Developed by Héctor Olivares Sánchez.

Inspired by [phonebox](https://github.com/ersinkoc/phonebox).
