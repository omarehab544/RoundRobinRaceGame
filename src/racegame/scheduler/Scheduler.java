package racegame.scheduler;

import racegame.model.Car;
import racegame.model.RaceState;
import racegame.ui.Display;

import java.util.concurrent.TimeUnit;

// Owner: Member 2 — Round-Robin Scheduler
public class Scheduler {

    private static final long TURN_TIMEOUT_MARGIN_MS = 10_000;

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

                    System.out.println("Cycle " + race.getCycle() + " | " + car.getName()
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

        long timeoutMs = (long) race.getQuantum() * race.getStepMillis() + TURN_TIMEOUT_MARGIN_MS;
        long nanos = TimeUnit.MILLISECONDS.toNanos(timeoutMs);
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
