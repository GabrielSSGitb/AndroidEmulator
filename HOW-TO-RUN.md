# How to run

## 1. Create the project

```bash
./new           # in cmd or PowerShell: new
```

Fill it in and click **Save and generate**:

| Field | What it is for |
|---|---|
| Project name | title, folder name and the name shown in the app |
| Package | `com.example.myapp` — becomes the source directory |
| Destination folder | where the project is created |
| Version / JDK | `1.0.0` and the bytecode target (21 is the safe default) |
| App display name | what shows up in the app bar |
| Default device | which phone the emulator opens with |
| When done | open in VS Code, init git, boot the emulator |

The window opens instantly - nothing is compiled first. It is drawn with WPF, so it
stays sharp at any display scaling, and the panel on the left previews the folder and
package that will be created while you type.

When it finishes, the same window shows where the project landed and offers **Open
folder**, **Open in VS Code** and **Run the emulator**.

---

## 2. Run it

Inside the generated project folder:

```bash
./run                  # dev environment, asks which runnable
./run dev              # test environment
./run --real           # production environment
./run dev -r emulator  # pick the runnable up front
./run --list           # just list the runnables
./run dev --debug      # start waiting for the debugger on port 5005
```

The first run downloads Kotlin and Compose (1 to 2 minutes). Later ones start in
seconds.

---

## 3. Inside the emulator

- Left panel: device, zoom, rotate, theme, network, restart, screenshot.
- On the phone: status bar with clock and environment badge; at the bottom, back,
  home and recents.
- Footer: the console with the app log, filterable.

| Shortcut | |
|---|---|
| `Esc` | back |
| `Ctrl+R` | restart the app |
| `Ctrl+G` | rotate |
| `Ctrl+D` | light/dark theme |
| `Ctrl+N` | network on/off |
| `Ctrl+H` | home screen |
| `Ctrl+S` | screenshot into `screenshots/` |

---

## 4. In VS Code

`Ctrl+Shift+P` → **Run Task** → *Run (choose runnable)*, *Emulator (dev)*,
*Emulator (--real)*, *Tests*, *Full build*.

To debug: run **Emulator (dev) with debugger** and, under *Run and Debug*, pick
**Attach to runnable (port 5005)**.

---

## Common problems

| Symptom | Cause | Fix |
|---|---|---|
| The wizard window does not open | execution policy or MTA host | use `new.bat` (it passes `-ExecutionPolicy Bypass -Sta`) |
| `JAVA_HOME` not found | JDK missing from PATH | install a JDK 17+ and reopen the terminal |
| Slow first run | Gradle downloading dependencies | normal; only the first time |
| Black emulator window | old graphics driver | uncomment `org.jetbrains.skiko.renderApi=SOFTWARE` in `gradle.properties` |
| The screenshot caught another window | another window was on top during capture | the emulator raises itself before capturing; if it persists, click the window first |
| `./run` rejects the runnable | wrong id | `./run --list` shows the valid ids |
