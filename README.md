# Round-Robin Racing Game

A multi-threaded Java simulation of a car race where each car runs on its own thread and the main thread schedules turns in **Round-Robin** order. Optional dynamic weather and random-event bonuses affect car movement during the race.

---

## Requirements

- **Java Development Kit (JDK) 11 or newer** (tested with `--release 11`).
  - Verify installation:
    ```bash
    javac -version
    java -version
    ```
- **Operating System:**
  - **Linux / macOS:** Bash shell to run `run.sh` (or run `javac` / `java` directly).
  - **Windows:** Command Prompt or PowerShell to run `run.bat` (or run `javac` / `java` directly).

---

## How to Compile and Run

### Option 1: Using the provided scripts (Recommended)

From the `RoundRobinRace` project root directory:

**Linux / macOS:**
```bash
chmod +x run.sh
./run.sh
```

**Windows (CMD / PowerShell):**
```bat
run.bat
```

To skip interactive setup and run immediately with default settings, pass `--default` (or `--defaults`):
```bash
./run.sh --default
```
```bat
run.bat --default
```

To open the graphical (Swing) version instead of the console, pass `--gui`:
```bash
./run.sh --gui
```
```bat
run.bat --gui
```
The GUI needs a desktop session (it will not start on a headless server). See [GUI](#gui) below.

In IntelliJ IDEA, run `racegame.Main` directly; add `--gui` (or `--default`) under **Run → Edit Configurations → Program arguments**.

### Option 2: Manual Compile and Run

**Linux / macOS:**
```bash
rm -rf out
mkdir -p out
javac --release 11 -d out $(find src -name "*.java")
java -cp out racegame.Main
```

**Windows (PowerShell):**
```powershell
if (Test-Path out) { Remove-Item -Recurse -Force out }
New-Item -ItemType Directory -Path out | Out-Null
$sources = Get-ChildItem -Recurse -Path src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 11 -d out $sources
java -cp out racegame.Main
```

To run with defaults manually:
```bash
java -cp out racegame.Main --default
```

---

## How to Enter Settings (Setup Inputs)

When running in **interactive mode** (without `--default`), the program prompts you for each setting one line at a time.
- Press **Enter** on any prompt to accept the shown default value.
- Invalid inputs (out-of-range numbers, non-integers, duplicate or over-length names, invalid yes/no answers) are rejected with an error message and prompted again.
- For yes/no bonus prompts, `y`, `yes`, `n`, and `no` (case-insensitive) are accepted.

| Prompt | Valid Range / Rule | Default |
|---|---|---|
| Number of cars | `3` – `8` | `3` |
| Finish line distance | `10` – `10000` units | `100` |
| Time quantum | `1` – `100` simulation steps per turn | `3` |
| Car name (per car) | `1` – `12` characters, must be unique (case-insensitive) | `Car1`, `Car2`, `Car3`, … |
| Car speed (per car) | `1` – `50` units per step | `3`, `4`, `5` (repeating) |
| Dynamic weather (bonus) | `y` / `n` | `n` (off) |
| Random events (bonus) | `y` / `n` | `n` (off) |

### `--default` Mode Values
Passing `--default` or `--defaults` configures:
- **Cars:** `A` (speed `3`), `B` (speed `4`), `C` (speed `5`)
- **Finish line:** `100` units
- **Time quantum:** `3` steps per turn (`100 ms` per step)
- **Weather & Random events:** both `off`

---

## Bonus Features and Reproducible Runs

- **Dynamic Weather (`WeatherThread`):** When enabled, weather changes every `2`–`3` seconds between `CLEAR` (1.0x speed), `RAIN` (0.7x speed), and `FOG` (0.5x speed). After each change the weather thread notifies every car thread by signaling its `turnStarted` condition; each unfinished car wakes, reads the new weather, and goes back to waiting for its turn. Changes are logged with `[WEATHER]` and each car's acknowledgement with `[CAR]`, for example `[CAR] Red received weather update: FOG (speed x0.5)`.
- **Random Events (`Events`):** When enabled, cars may:
  - Hit an obstacle (`10%` chance) and lose their turn (`BLOCKED`).
  - Enter one of `2`–`3` boost zones on the track (`2x` speed).
  - Trigger a short boost (`5%` chance) for `3`–`5` steps (`2x` speed).
  - Experience a temporary breakdown (`8%` chance) reducing speed to `1` for `3`–`5` steps (capped by quantum and remaining distance).
  - Events are logged with `[EVENT]`.
- **Reproducible Randomness (`race.seed`):** Pass `-Drace.seed=<number>` to get deterministic weather and event sequences:
  ```bash
  JAVA_TOOL_OPTIONS="-Drace.seed=42" ./run.sh
  ```
  In PowerShell:
  ```powershell
  $env:JAVA_TOOL_OPTIONS = "-Drace.seed=42"
  .\run.bat
  ```

---

## Project Structure

```text
RoundRobinRace/
├── run.sh                  # Linux/macOS build & run script
├── run.bat                 # Windows build & run script
├── README.md               # Setup, build, and usage guide
├── docs/
│   ├── REPORT.pdf              # Design, threads, scheduling, shared data & synchronization
│   ├── PRESENTATION.pdf        # Presentation slides (PDF)
│   ├── PRESENTATION.pptx       # Presentation slides (editable PowerPoint)
│   └── screenshots/            # Test evidence and GUI screenshots
└── src/racegame/
    ├── Main.java           # Entry point, thread creation, and joining
    ├── model/              # Core data & synchronization primitives
    │   ├── Car.java
    │   ├── CarStatus.java
    │   ├── RaceConfig.java
    │   ├── RaceState.java
    │   └── Weather.java
    ├── scheduler/          # Round-Robin turn scheduler
    │   └── Scheduler.java
    ├── car/                # Car worker thread
    │   └── CarThread.java
    ├── ui/                 # Input setup & console track/results display
    │   ├── ConfigReader.java
    │   └── Display.java
    ├── bonus/              # Optional weather thread & random events
    │   ├── WeatherThread.java
    │   └── Events.java
    └── gui/                # Optional Swing interface (--gui)
        ├── RaceWindow.java
        ├── GuiSetupDialog.java
        ├── TrackPanel.java
        ├── SchedulerPanel.java
        ├── RaceSnapshot.java
        ├── GuiLogPrintStream.java
        ├── SpriteFactory.java
        └── assets/README.md
```

---

## GUI

Start the optional Swing interface with `./run.sh --gui` or `run.bat --gui`. The race uses the same threads as the console version: one `CarThread` per car, the optional `WeatherThread`, and the Round-Robin `Scheduler` on the main thread. The GUI only reads a snapshot of the race state (taken while holding the race lock) and draws it on the Swing event thread, so it never changes the scheduling logic.

The setup dialog uses the console setup ranges and defaults. The center track shows animated car lanes, boost zones, weather effects, and the finish marker; the right panel shows the Round-Robin cycle and queue, active/blocked/finished cars, quantum, and finish count. The bottom event log shows weather, event, and winner lines. After the race, a results dialog shows the winner, finishing order, capped final positions, and turns used. Closing the race window stops and joins the race worker threads.

## Credits / Art

The GUI's pixel-art farm tiles, cars, scenery, and effects are original sprites generated in code. Optional PNG overrides can be placed in `src/racegame/gui/assets/`; see that directory's README for filenames and base sizes. Any third-party artwork added later must include creator/source and license credits.
