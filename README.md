# Kotlin Studio

A generator for **Kotlin projects in VS Code** with an emulator of their own: you fill
in a form, click **Save**, and get a complete project — directory structure, a Compose
app, tests, environment configuration and an emulator that runs the UI right on your
computer, with no Android SDK, no adb and no virtual machine.

```bash
./new         # opens the wizard  (in cmd/PowerShell: new)
```

---

## What happens when you click Save

1. `scripts/generate.ps1` copies `template/`, replaces the markers (`__PACKAGE__`,
   `__PROJECT_NAME__`, …) and turns the `__PKG__` directory into the real path of your
   package — `com/example/myapp`.
2. Optionally initializes git, opens VS Code and boots the emulator.
3. The project is born running: `run dev` compiles, opens the emulator window and shows
   the app's first screen with sample data.

---

## The two environments, as asked

| Command | Environment | What changes |
|---|---|---|
| `./run dev` | tests | `config/dev.properties`, in-memory repository with sample data, **DEV** badge in the status bar, DEBUG logging |
| `./run --real` | production | `config/prod.properties`, data written to `data/prod/tasks.json`, debug tools off, INFO logging |

And in either one, **you choose the runnable**:

```
  Available runnables:
   *1. App in the emulator    Opens the UI inside a phone frame, right here on the desktop
    2. App in console mode    Runs domain and data with no UI, straight in the terminal
    3. Unit tests             Runs the :app module tests
    4. Full build             Compiles everything and runs the tests
    5. Clean build output     Deletes the build directory of every module

  Which runnable? [1-5] (Enter = default)
```

The list comes from the generated project's `runnables.json` — adding a runnable means
adding an object to that file. To skip the menu: `./run dev -r emulator`.

---

## The emulator

It is not a resized window pretending to be a phone. The screen is exactly
`device dp × zoom` pixels, and inside it Compose's `LocalDensity` is swapped for
`Density(zoom)`. From there on **1.dp written in the app is worth what it would be worth
on the device**: switching from a Pixel 9 to a 360dp compact breaks your layout here for
the same reasons it would break on a real phone.

What the window holds:

- **Device catalog** — Pixel 9, Pixel 9 Pro XL, Pixel 7a, Galaxy S24, 5" compact,
  open foldable and 10" tablet.
- **Frame, status bar** (clock, environment badge, battery, camera hole/pill) and a
  **navigation bar** with real back / home / recents — back walks the app's
  `BackHandler` stack, exactly like Android.
- **Rotate, light/dark theme, network on/off, zoom, restart the app** and
  **screenshots** (PNG in `screenshots/`).
- **Console** mirroring the app's `AppLog`, with a filter. This emulator's logcat.
- Shortcuts: `Esc`, `Ctrl+R`, `Ctrl+G`, `Ctrl+D`, `Ctrl+N`, `Ctrl+H`, `Ctrl+S`.

All of it is **code in the generated project** (the `:emulator` module), not a closed
binary: adding a new device takes three lines in `device/DeviceProfile.kt`.

---

## The project that comes out

```
my-app/
├── run, run.bat            environment + runnable choice
├── runnables.json          what can be run
├── project.json            the parameters the project was born with
├── config/                 dev.properties and prod.properties
├── app/                    ALL of the application
│   └── src/main/kotlin/com/example/myapp/
│       ├── App.kt              AppRoot(): the root of the UI
│       ├── Main.kt             console runnable
│       ├── config/             AppConfig, Environment
│       ├── core/               AppLog (shows up in the emulator console)
│       ├── di/                 AppContainer: decides dev vs prod
│       ├── domain/             model, repository (contracts), usecase
│       ├── data/               memory (dev) and file (prod)
│       ├── runtime/            bridge to the emulator: DeviceInfo, BackHandler, Toaster
│       └── ui/                 theme, components, navigation, screens
├── emulator/               the emulator (Compose Desktop)
├── .vscode/                tasks, debugging (port 5005), extensions
└── gradle/libs.versions.toml
```

The dependency runs one way only: **`:emulator` → `:app`**. The app imports nothing from
the emulator — it only reads the composition locals in `runtime/`. That is what lets you
take the same `AppRoot()` to another host later without rewriting a single screen.

It ships with 8 passing tests (`./run dev -r tests`) and a working sample app: a list
with progress, a detail screen, settings, theming, navigation and toasts.

---

## Without the window, from the command line

```powershell
powershell -File scripts/generate.ps1 `
    -Name "My App" `
    -Package com.example.myapp `
    -Destination D:\dev\my-app `
    -Description "Order taking app" `
    -Org "My Company" `
    -Jdk 21 `
    -Device pixel9
```

`-Force` overwrites an existing folder; `-Quiet` silences the output.

---

## How it is built

```
AndroidEmulator/
├── new, new.bat            opens the wizard
├── scripts/
│   ├── wizard.ps1          the window (Windows Forms - opens instantly, compiles nothing)
│   └── generate.ps1        the engine: copies, replaces, validates
└── template/               the model project, with __LIKE_THIS__ markers
```

**Want to change what gets generated?** Edit `template/` directly. It is a real Kotlin
project: the markers (`__PACKAGE__`, `__PROJECT_NAME__`, `__APP_LABEL__`, `__JDK__`,
`__DEVICE__`, `__VERSION__`, `__ORG__`, `__DESCRIPTION__`, `__DATE__`,
`__PROJECT_SLUG__`, `__PACKAGE_PATH__`) are replaced on copy, and the `__PKG__`
directory becomes the package path. There is no file list anywhere — whatever sits in
the template ships with it.

---

## Requirements

| | |
|---|---|
| **JDK 17+** | tested with the JDK 25 already installed on this machine (`java -version`) |
| **Windows** | the wizard and `run` use PowerShell 5.1, which ships with the system |
| **VS Code** | optional; the wizard opens the project when the `code` command exists |
| **Internet** | only on the first build, for Gradle to download Kotlin and Compose |

No Android SDK, adb, Google emulator or Android Studio required.

---

## Versions

Kotlin 2.5.0 · Compose Multiplatform 1.13.0 · Gradle 9.6 · kotlinx-coroutines 1.11.0 ·
kotlinx-serialization 1.13.0 · JUnit 4.13.2 — all of them in the generated project's
`gradle/libs.versions.toml`.
