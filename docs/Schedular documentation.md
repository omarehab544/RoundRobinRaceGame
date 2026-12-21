# Scheduler Documentation — Round-Robin Racing Game

- **Course:** CSE233 - Operating Systems
- **Language:** Java
- **Owner:** Member 2 (Round-Robin Scheduler)

## 1. Overview
The project simulates a car race where each car runs as its own independent thread. The **Scheduler** controls which car moves next using a **Round-Robin** algorithm: each car gets one turn per cycle in order, then the turn passes to the next car, wrapping back to the first car when the cycle finishes. Once a car reaches the finish line, it is skipped in subsequent turns.

The Scheduler runs on the **main thread**, so no extra thread is created for it—`main` starts and shuts down the race.

### Relevant Files
| File | Location | Description |
| :--- | :--- | :--- |
| `Scheduler.java` | `src/racegame/scheduler/` | Complete Round-Robin scheduling logic (my work) |
| `Main.java` | `src/racegame/` | Creates threads, invokes the Scheduler, and joins threads (Member 1, calls my work) |
| `RaceState.java` | `src/racegame/model/` | Shared state, Lock, and Conditions (Member 1) |
| `CarThread.java` | `src/racegame/car/` | Other half of the turn-handoff protocol (Member 3) |

## 2. Requirements Covered by the Scheduler
| Requirement | Implementation |
| :--- | :--- |
| Main component to start and end the race | `Main` calls `Scheduler.run()` and closes everything in `shutdown()` |
| One thread per car and starting them | `Main` creates a `CarThread` for each car and calls `start()` |
| Sequential turns wrapping back to the first car | Nested loop: outer `cycles` loop, inner loop `0` to `numCars - 1` |
| Wait for a car to finish its turn | `giveTurn()` awaits `turnEnded` until `turnDone == true` |
| Skip finished cars | `if (car.isFinished()) continue;` |
| Count cycles | `race.incrementCycle()` once per cycle |
| Stop when all cars finish | `while (!race.allFinished() && !race.isRaceOver())` |
| Join threads without hanging | `join()` in `Main` + `shutdown()` waking all cars |

## 3. Design

### 3.1 Threads and Their Roles
- **Main thread (Scheduler):** Grants turns, waits for completion, increments the cycle, and shuts down the race.
- **CarThread:** Each car waits for its turn, moves once, and signals that its turn is done.
- **Weather Thread (optional bonus):** Separate thread for weather; not part of Round-Robin scheduling.

### 3.2 Quantum Measurement
The quantum is measured in simulation steps. During a single turn, a car moves:

$$\text{movement} = \text{speed} \times \text{quantum}$$

Example: If Car A has `speed = 3` and `quantum = 3`, it moves `9` units per turn.

### 3.3 Shared Variables and Protection
All shared data lives in `RaceState` and `Car`, protected by a single shared `ReentrantLock` across all threads.

| Variable | Location | Read / Modified By | Protection |
| :--- | :--- | :--- | :--- |
| `currentTurn` | `RaceState` | Written by Scheduler, read by cars | Lock + `checkLock()` |
| `turnDone` | `RaceState` | Written by car, read and reset by Scheduler | Lock + `checkLock()` |
| `cycle` | `RaceState` | Scheduler only | Lock + `checkLock()` |
| `raceOver` | `RaceState` | Written by Scheduler, read by cars | Lock + `checkLock()` |
| `finishOrder` | `RaceState` | Updated via `recordFinish` for each car | Lock + `checkLock()` |
| `position` / `status` | `Car` | Only the car whose turn it is | Lock + `checkGuard()` |

Every method touching these variables calls `checkLock()` or `checkGuard()`, throwing `IllegalStateException` if the calling thread does not hold the lock. This guarantees no unprotected modifications occur.

### 3.4 Signaling Primitives
- `turnStarted[i]`: One `Condition` per car. The Scheduler calls `signal()` on it to wake only the car whose turn it is.
- `turnEnded`: One `Condition` for the Scheduler. The car calls `signal()` on it when its turn finishes.
- There is zero busy waiting; every thread sleeps and wakes via condition signals.

## 4. Turn Handoff Protocol
This is the core contract between the Scheduler and `CarThread`:

**Scheduler side (`giveTurn`):**
1. `setTurnDone(false)`
2. `setCurrentTurn(id)`
3. `turnStartedCondition(id).signal()` to wake the car
4. `while (!isTurnDone())` -> `turnEndedCondition().awaitNanos(...)` (releases the lock while waiting)
5. After waking up: `setCurrentTurn(NO_TURN)` and `setTurnDone(false)`

**Car side (`CarThread.run`):**
1. `while (currentTurn != id && !raceOver)`
2. `turnStarted[id].awaitUninterruptibly()` (exits if `raceOver`)
3. Move once: `advance(speed * quantum)`
4. If finished: `recordFinish(car)` and announce winner if first place.
5. Reset the turn first: `setCurrentTurn(NO_TURN)`
6. `setTurnDone(true)` then `turnEnded.signal()`
7. If finished, exit; otherwise return to waiting.

```text
Scheduler                          Car (thread)
  |                                   |
  | currentTurn = id                  | (sleeping on turnStarted[id])
  | turnStarted[id].signal() ------>|
  | await turnEnded                   | moves once
  |                                   | currentTurn = NO_TURN
  |                                   | turnDone = true
  |<------ turnEnded.signal()         |
  | proceeds to next car              | sleeps again or exits if finished
```

## 5. Algorithm (Pseudocode)
```text
lock()
try:
    while (not allFinished and not raceOver):
        cycle++
        for i in 0 .. numCars - 1:
            if raceOver: break
            if car[i].finished: continue   // skip finished cars
            if not giveTurn(i): stop race  // timeout / interrupt
            print cycle, car, position
            Display.showTrack()
finally:
    shutdown()   // raceOver = true, wake every car
    unlock()
```

## 6. Code Walkthrough

### 6.1 Full Code (`Scheduler.java`)
```java
package racegame.scheduler;

import racegame.model.Car;
import racegame.model.RaceState;
import racegame.ui.Display;
import java.util.concurrent.TimeUnit;

public class Scheduler {
    private static final long TURN_TIMEOUT_MS = 10_000;
    private final RaceState race;

    public Scheduler(RaceState race) {
        this.race = race;
    }

    public void run() {
        race.getLock().lock();
        try {
            while (!race.allFinished() && !race.isRaceOver()) {
                race.incrementCycle();
                for (int i = 0; i < race.getNumCars(); i++) {
                    if (race.isRaceOver()) break;
                    Car car = race.getCar(i);
                    if (car.isFinished()) continue;
                    if (!giveTurn(i)) {
                        System.err.println("[Scheduler] " + car.getName()
                                + " did not end its turn. Stopping the race.");
                        return;
                    }
                    System.out.println("Cycle " + race.getCycle() + " "
                            + car.getName()
                            + " -> " + car.getPosition()
                            + (car.isFinished() ? " FINISHED place " + car.getFinishPlace() : ""));
                    Display.showTrack(race);
                }
            }
        } finally {
            shutdown();
            race.getLock().unlock();
        }
    }

    private boolean giveTurn(int id) {
        race.setTurnDone(false);
        race.setCurrentTurn(id);
        race.turnStartedCondition(id).signal();

        long nanos = TimeUnit.MILLISECONDS.toNanos(TURN_TIMEOUT_MS);
        try {
            while (!race.isTurnDone()) {
                if (nanos <= 0) return false;
                nanos = race.turnEndedCondition().awaitNanos(nanos);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        race.setCurrentTurn(RaceState.NO_TURN);
        race.setTurnDone(false);
        return true;
    }

    private void shutdown() {
        race.setCurrentTurn(RaceState.NO_TURN);
        race.setRaceOver(true);
        for (int i = 0; i < race.getNumCars(); i++) {
            race.turnStartedCondition(i).signalAll();
        }
    }
}
```

### 6.2 Constructor
Takes `RaceState` and stores a reference to it; all communication with the cars goes through it.

### 6.3 The `run()` Method
- Acquires the lock at the start (`race.getLock().lock()`) for the duration of scheduling, releasing it only while sleeping inside `awaitNanos`. This prevents other threads from modifying state while the Scheduler makes decisions.
- Outer loop `while (!allFinished && !raceOver)`: Each iteration is one cycle; stops when all cars finish or the race is terminated.
- `incrementCycle()`: Increments the cycle counter once at the start of each cycle.
- Inner `for` loop: Iterates through cars by `id` (0, 1, 2, ...), achieving round-robin ordering.
- `if (car.isFinished()) continue;`: Finished cars are skipped and receive no further turns.
- `if (!giveTurn(i))`: Stops the race with an error message if a turn fails (timeout or interrupt).
- Printing and `Display.showTrack(race)`: Called after each turn while still holding the lock (as agreed with Member 4).
- `finally`: Guarantees `shutdown()` and lock release even if an exception occurs.

### 6.4 The `giveTurn(int id)` Method
1. `setTurnDone(false)`: Resets the turn-done flag before starting a new turn.
2. `setCurrentTurn(id)`: Assigns the active car ID. This is the condition the car checks before moving.
3. `turnStartedCondition(id).signal()`: Wakes only that specific car, since each car has its own `Condition`.
4. `awaitNanos`: Puts the Scheduler to sleep while temporarily releasing the lock so the car can acquire it and move. Uses `awaitNanos` instead of plain `await` to enforce a 10-second timeout, preventing indefinite hangs if a car fails to signal.
5. `while (!isTurnDone())`: Uses a `while` loop instead of `if` to guard against spurious wakeups.
6. After waking, resets `currentTurn` and `turnDone` and returns `true`.

### 6.5 The `shutdown()` Method
Always called at the end. Sets `raceOver = true` and calls `signalAll()` on every car's condition. Without it, sleeping cars would wait forever and cause `join()` in `Main` to hang. Once woken, each car sees `raceOver` and exits its `run()` method.

### 6.6 Execution Order in `Main`
1. Create `RaceState` from configuration.
2. Create and `start()` a thread for each car. All cars immediately sleep because `currentTurn == NO_TURN`.
3. Call `new Scheduler(race).run()` on the main thread (blocks until the race ends).
4. Call `join()` on all car threads to ensure they finish before printing final results.
5. Call `Display.showResults(race)`.

## 7. How We Avoided Common Concurrency Issues
| Issue | Solution |
| :--- | :--- |
| Busy waiting | Every thread sleeps on a `Condition` instead of spinning in a loop |
| Race condition | Single shared lock + `checkLock()` / `checkGuard()` (throws exception if accessed unlocked) |
| Deadlock | Single lock (no conflicting lock ordering), and both Scheduler and cars release the lock during `await` |
| Scheduler hang | Timeout using `awaitNanos` |
| `join()` hang | `shutdown()` wakes all cars so they can exit |
| Spurious wakeup | `await` is always inside a `while` loop |
| Car moving out of turn | `currentTurn == id` check + resetting `currentTurn` after each turn |

## 8. Issue Encountered & How It Was Solved
- **Symptom:** In the first test run, cars finished with high values (e.g., 108, 108, 105).
- **Cause:** After finishing its move, a car signaled the Scheduler while still holding the lock. It looped back to the top of `while(true)`, saw `currentTurn` was still its own ID, and kept moving repeatedly before the Scheduler could wake up and switch turns.
- **Fix:** The car resets the turn before signaling (`setCurrentTurn(NO_TURN)` → `setTurnDone(true)` → `signal()`), and the Scheduler waits on `while (!isTurnDone())`.
- **Takeaway:** Turn handoff must be explicit from both sides; otherwise, the thread holding the lock can steal its own turn again.

## 9. Testing and Results
- **Configuration:** 3 cars (A speed 3, B speed 4, C speed 5), finish line = 100, quantum = 3 steps.

```text
Cars: 3 | Finish line: 100 | Quantum: 3 steps
Cycle 1  A -> 9
Cycle 1  B -> 12
Cycle 1  C -> 15
Cycle 2  A -> 18
Cycle 2  B -> 24
Cycle 2  C -> 30
...
Cycle 7  A -> 63
Cycle 7  B -> 84
>>> WINNER: C <<<
Cycle 7  C -> 105 FINISHED place 1
Cycle 8  A -> 72
Cycle 8  B -> 96
Cycle 9  A -> 81
Cycle 9  B -> 108 FINISHED place 2
Cycle 10 A -> 90
Cycle 11 A -> 99
Cycle 12 A -> 108 FINISHED place 3
Thread for car A joined
Thread for car B joined
Thread for car C joined
1. C - 105
2. B - 108
3. A - 108
```

| Test Case | Result | Evidence in Output |
| :--- | :--- | :--- |
| Normal race | Passed | Turns alternate A → B → C every cycle |
| Different time quantum | Tested by changing quantum | Movement per turn = `speed × quantum`; larger quantum reduces cycles |
| Car finishes early | Passed | C skipped after Cycle 7, B skipped after Cycle 9 |
| Simultaneous access | Passed | Consistent values, no exceptions or hangs |
| Race termination | Passed | Race stopped after last car (A) finished in Cycle 12 |
| Thread cleanup | Passed | All 3 threads joined and exit code = 0 |

**Manual verification:** C moves 15 per turn → reaches 105 in 7 turns; B moves 12 per turn → reaches 108 in 9 turns; A moves 9 per turn → reaches 108 in 12 turns. Matches output.

## 10. How to Run the Project
1. Open the project in IntelliJ (JDK 15 or newer).
2. Or run from the terminal:
   ```bash
   javac -d out $(find src -name "*.java")
   java -cp out racegame.Main
   ```

