# Round-Robin Racing Game — CSE233

Cars race as threads; the main thread schedules them with Round-Robin, one time quantum per turn.

## Requirements

- Java JDK 11 or newer
- Linux (works on Windows too via `run.bat`)

## Build & Run

```bash
./run.sh
```

Arguments after `./run.sh` are passed to the program.

## Project Structure

| Package | File | Owner |
|---|---|---|
| `racegame` | `Main.java` | Member 1 + Member 2 |
| `racegame.model` | `Car`, `CarStatus`, `RaceConfig`, `RaceState`, `Weather` | Member 1 |
| `racegame.scheduler` | `Scheduler.java` | Member 2 |
| `racegame.car` | `CarThread.java` | Member 3 |
| `racegame.ui` | `ConfigReader.java`, `Display.java` | Member 4 |
| `racegame.bonus` | `WeatherThread.java`, `Events.java` | Member 5 |
| docs / tests | `README.md`, report, screenshots | Member 6 |

## Shared Data & Synchronization

All shared race data lives in `RaceState` and is protected by a single `ReentrantLock` (`race.getLock()`).

| Shared data | Protected by |
|---|---|
| Car position, status, turns used | race lock |
| Current turn, turn done flag, cycle | race lock |
| Race over flag, finish order | race lock |
| Weather | race lock |

Signaling:

- `race.turnStartedCondition(carId)` — the scheduler signals a car that its turn started.
- `race.turnEndedCondition()` — the car signals the scheduler that its turn ended.

## Team Rules

1. Never touch shared data without holding the lock. Accessing it without the lock throws `IllegalStateException` on purpose.
2. Always use this pattern:
   ```java
   race.getLock().lock();
   try {
       ...
   } finally {
       race.getLock().unlock();
   }
   ```
3. Always wait on a condition inside a `while` loop, never an `if`.
4. No busy waiting: no empty loops, no `Thread.sleep` to wait for a turn.
5. Do not change files in `racegame.model` yourself — ask Member 1.
6. Work only on your own branch, then open a Pull Request to `main`.

## Git Workflow

```bash
git clone <repo-url>
cd RoundRobinRace
git checkout -b member2-scheduler
# work...
git add .
git commit -m "Scheduler: round-robin loop"
git push -u origin member2-scheduler
```

Then open a Pull Request on GitHub.
