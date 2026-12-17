package racegame.ui;

import racegame.model.Car;
import racegame.model.RaceState;

// Owner: Member 4 — Setup & Display
// showTrack is called by the scheduler while it already holds the race lock.
public final class Display {
    private Display() {
    }

    public static void showConfig(RaceState race) {
        System.out.println("Cars: " + race.getNumCars()
                + " | Finish line: " + race.getFinishLine()
                + " | Quantum: " + race.getQuantum() + " steps");
    }

    public static void showTrack(RaceState race) {
    }

    public static void showResults(RaceState race) {
        race.getLock().lock();
        try {
            for (Car car : race.getFinishOrder()) {
                System.out.println(car.getFinishPlace() + ". " + car.getName() + " - " + car.getPosition());
            }
        } finally {
            race.getLock().unlock();
        }
    }
}
