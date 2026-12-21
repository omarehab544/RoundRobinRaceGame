# CarThread Documentation

## 1. Overview

The `CarThread` class represents each racing car as an independent Java thread in the Round-Robin Racing Game.

Each car executes its movement independently while following the scheduling mechanism controlled by the shared `RaceState` object.

## 2. Main Responsibilities

- Managing each car's thread execution.
- Waiting for the car's scheduled turn.
- Executing car movement according to the assigned time quantum.
- Updating the car's status during the race.
- Handling weather changes.
- Applying race events that may affect car movement.
- Detecting when a car reaches the finish line.

## 3. Main Methods

### Constructor
`CarThread(Car car, RaceState race)`

Initializes the car thread with its associated car and shared race state.

### run()
Controls the main execution of the car thread. It waits for its turn, executes the movement, and notifies the scheduler when the turn is completed.

### playTurn()
Executes one complete racing turn based on the configured time quantum. It also handles events and checks whether the car has finished.

### pauseStep()
Controls the delay between movement steps while allowing the thread to respond to race completion and weather updates.

### checkWeatherUpdate()
Detects weather changes and displays a notification when a new weather condition is received.

### getCar()
Returns the car associated with the current thread.

## 4. Thread Synchronization

The class uses:

- `ReentrantLock` through the shared race state to coordinate access.
- `Condition` objects to manage turn execution.
- Signaling to notify the scheduler when a car finishes its turn.

## 5. Conclusion

The `CarThread` class is responsible for connecting individual car movement with the Round-Robin scheduling mechanism, ensuring organized turn execution and coordination between racing threads.
