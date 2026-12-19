# Round-Robin Racing Game

A Java simulation where car threads race to a finish line while the main thread schedules turns in round-robin order. Optional weather and random-event bonuses affect movement.

## Requirements

- Java JDK 11 or newer.
- Bash on Linux/macOS for `run.sh`, or Windows for `run.bat`.

## Build and run

Run from the project directory:

```bash
./run.sh
./run.sh --default
```

On Windows, run `run.bat` or `run.bat --default`. The `--default` (also `--defaults`) option skips setup and uses cars A/B/C, speeds 3/4/5, finish line 100, quantum 3, and both bonuses off.

## Setup inputs

In interactive mode, answer each prompt on its own line; press Enter to use its default. `y`/`yes` and `n`/`no` are accepted for bonus questions.

| Prompt | Range | Default |
|---|---:|---|
| Number of cars | 3–8 | 3 |
| Finish-line distance | 10–10,000 units | 100 |
| Time quantum | 1–100 steps per turn | 3 |
| Each car's name | Up to 12 characters; names must be unique | Car1, Car2, Car3, … |
| Each car's speed | 1–50 units per step | 3, 4, 5, then repeats |
| Dynamic weather | Yes or no | No |
| Random events | Yes or no | No |

Each car's name and speed are requested in sequence. A step takes 100 ms.

## Bonus features

- **Weather:** when enabled, the weather thread changes the weather every 2–3 seconds and notifies every car thread by signaling its `turnStarted` condition; each unfinished car wakes, reads the new weather (`[CAR] Red received weather update: FOG (speed x0.5)`) and goes back to waiting for its turn. Output includes `[WEATHER]`, for example `[WEATHER] Clear -> Rain (cars slow down) - notifying car threads`, `[WEATHER] Rain -> Clear (normal speed)`, and `[WEATHER] Clear -> Fog (cars slow down a lot)`.
- **Random events:** when enabled, cars can lose a turn to an obstacle, enter one of 2–3 boost zones, receive a short boost, or break down briefly at speed 1. Events use the `[EVENT]` prefix, for example `[EVENT] Car2 hit an obstacle and loses its turn`, `[EVENT] Car1 entered boost zone 31-37 (speed x2)`, `[EVENT] Car3 got a short boost for 3 steps`, `[EVENT] Car2 broke down (speed 1 for 3 steps)`, and `[EVENT] Car2 recovered`.
- **Reproducible randomness:** set the JVM property `race.seed`, for example `JAVA_TOOL_OPTIONS="-Drace.seed=42" ./run.sh`. In PowerShell, set `$env:JAVA_TOOL_OPTIONS = "-Drace.seed=42"` before running `.\run.bat`.

## Shared data and synchronization

Shared race data is stored in `RaceState` and protected by one `ReentrantLock`. Each car waits on its own `turnStarted` condition; the scheduler signals that condition to start the car's turn. The car signals the shared `turnEnded` condition when its turn is complete, and the scheduler waits for it before continuing.

## GUI

Start the optional Swing interface with `./run.sh --gui` or `run.bat --gui`. The setup dialog uses the console setup ranges and defaults. The center track shows animated car lanes, boost zones, weather effects, and the finish marker; the right panel shows the Round-Robin cycle and queue, active/blocked/finished cars, quantum, and finish count. The bottom event log shows weather, event, and winner lines. After the race, a results dialog shows the winner, finishing order, capped final positions, and turns used. Closing the race window stops and joins the race worker threads.

## Credits / Art

The GUI's pixel-art farm tiles, cars, scenery, and effects are original sprites generated in code. Optional PNG overrides can be placed in `src/racegame/gui/assets/`; see that directory's README for filenames and base sizes. Any third-party artwork added later must include creator/source and license credits.
