# __PROJECT_NAME__

__DESCRIPTION__

A Kotlin + Compose app with an emulator of its own: the UI runs inside a phone frame on
your computer — no Android SDK, no adb, no virtual machine.

```bash
./run                  # dev environment, asks which runnable
./run dev              # test environment (sample data)
./run --real           # production environment (data written to disk)
./run dev -r emulator  # pick the runnable up front
./run --list           # show the runnables
```

In `cmd` or PowerShell, use `run` instead of `./run`.

---

## The two environments

| Command | Environment | Config | Data | Debug tools |
|---|---|---|---|---|
| `./run dev` | development | `config/dev.properties` | sample, in memory | on, DEV badge on screen |
| `./run --real` | production | `config/prod.properties` | `data/prod/tasks.json` | off |

What each environment uses is decided in
`app/src/main/kotlin/.../di/AppContainer.kt` — one file, no annotations, no code
generation.

---

## The runnables

Every time you run, the script asks **what** to run:

```
  Available runnables:
   *1. App in the emulator    Opens the UI inside a phone frame, right here on the desktop
    2. App in console mode    Runs domain and data with no UI, straight in the terminal
    3. Unit tests             Runs the :app module tests
    4. Full build             Compiles everything and runs the tests
    5. Clean build output     Deletes the build directory of every module
```

The list comes from **`runnables.json`** at the root. To add yours, append an item:

```json
{
  "id": "seed",
  "name": "Seed the database",
  "description": "Generates test data",
  "task": ":app:run",
  "args": "--seed 50",
  "debug": true
}
```

`task` is any Gradle task; `args` reaches the runnable's `main()`; `debug: true` enables
`--debug` (port 5005).

---

## The emulator

`./run dev -r emulator` opens the window:

- **Left panel** — device (Pixel 9, Galaxy S24, foldable, tablet…), zoom, rotate,
  light/dark theme, network on and off, restart the app, screenshot.
- **Center** — the device: frame, status bar with clock and environment badge, and the
  navigation bar with back / home / recents.
- **Bottom** — the console: everything the app sends to `AppLog`, with a filter. It is
  this emulator's logcat, with no adb in the middle.

| Shortcut | Does |
|---|---|
| `Esc` | back |
| `Ctrl+R` | restart the app (clears its state) |
| `Ctrl+G` | rotate the screen |
| `Ctrl+D` | switch the theme |
| `Ctrl+N` | network on/off |
| `Ctrl+H` | go to the home screen |
| `Ctrl+S` | take a screenshot (saved to `screenshots/`) |

The emulator measures the screen in **dp**, just like Android: switching devices really
does change the measurements your layout receives. A button that does not fit at 360dp
will not fit here either.

---

## Structure

```
__PROJECT_SLUG__/
├── run, run.bat            entry point (environment + runnable choice)
├── runnables.json          what can be run
├── config/
│   ├── dev.properties      test environment
│   └── prod.properties     production environment
├── app/                    ALL of the application
│   └── src/main/kotlin/__PACKAGE_PATH__/
│       ├── App.kt              AppRoot(): the root of the UI
│       ├── Main.kt             console runnable
│       ├── config/             AppConfig, Environment
│       ├── core/               AppLog (feeds the emulator console)
│       ├── di/                 AppContainer: decides dev vs prod
│       ├── domain/             model, repository (contracts), usecase
│       ├── data/               implementations: memory (dev) and file (prod)
│       ├── runtime/            bridge to the emulator: DeviceInfo, BackHandler, Toaster
│       └── ui/                 theme, components, navigation, screens
├── emulator/               OUR emulator (Compose Desktop)
│   └── src/main/kotlin/__PACKAGE_PATH__/emulator/
│       ├── EmulatorMain.kt     window, shortcuts, arguments
│       ├── EmulatorState.kt    device, theme, network, console
│       ├── device/             device catalog
│       └── ui/                 frame, bars, panel, console
└── gradle/libs.versions.toml   versions in a single place
```

The dependency runs one way only: **`:emulator` → `:app`**. The app never imports
anything from the emulator — it only reads the composition locals in `runtime/`. That is
what lets you publish the same `AppRoot()` on another host later without rewriting a
single screen.

---

## In VS Code

`Ctrl+Shift+P` → **Run Task**:

| Task | What it does |
|---|---|
| Run (choose runnable) | same as `./run` |
| Emulator (dev) | opens the emulator with sample data |
| Emulator (--real) | opens it in the production environment |
| Emulator (dev) with debugger | starts waiting for the attach on port 5005 |
| Console (dev) | runs with no UI |
| Tests / Full build | `gradlew test` / `gradlew build` |

**Debugging:** run the task with the debugger and, under *Run and Debug*, pick
**Attach to runnable (port 5005)**. Breakpoints apply to the app code running inside
the emulator.

Recommended extensions (VS Code offers them when you open the project): `fwcd.kotlin`,
`vscjava.vscode-gradle`, `vscjava.vscode-java-debug`, `redhat.java`.

---

## Tests

```bash
./run dev -r tests      # or ./gradlew test
```

Tests run in the `test` environment, which inherits `config/dev.properties` and always
uses the in-memory repository — no test ever touches the disk.

---

## Where to start

1. `ui/screens/HomeScreen.kt` — the first screen.
2. `domain/model/Task.kt` — swap the sample model for your own.
3. `data/` — the production repository writes to a JSON file today; that is where your
   API goes.
4. `config/*.properties` — endpoints and flags per environment.
5. `runnables.json` — register the commands your team runs every day.

Generated with Kotlin Studio (__ORG__) on __DATE__.
