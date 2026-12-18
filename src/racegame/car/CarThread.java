package racegame.car;

import racegame.bonus.Events;
import racegame.model.Car;
import racegame.model.CarStatus;
import racegame.model.RaceState;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;

// Owner: Member 3 — Car Threads
public class CarThread extends Thread {
    private final Car car;
    private final RaceState race;
    private final Condition stepPause;

    public CarThread(Car car, RaceState race) {
        super("Car-" + car.getName());
        this.car = car;
        this.race = race;
        this.stepPause = race.getLock().newCondition();
    }

    public Car getCar() {
        return car;
    }

    @Override
    public void run() {
        int id = car.getId();
        race.getLock().lock();
        try {
            while (true) {
                while (race.getCurrentTurn() != id && !race.isRaceOver()) {
                    race.turnStartedCondition(id).awaitUninterruptibly();
                }
                if (race.isRaceOver()) return;

                playTurn();

                race.setCurrentTurn(RaceState.NO_TURN);
                race.setTurnDone(true);
                race.turnEndedCondition().signal();

                if (car.isFinished()) return;
            }
        } finally {
            race.getLock().unlock();
        }
    }

    private void playTurn() {
        if (race.getConfig().isEventsEnabled() && Events.shouldSkipTurn(car, race)) {
            car.setStatus(CarStatus.BLOCKED);
            car.incrementTurns();
            return;
        }

        car.setStatus(CarStatus.RUNNING);
        for (int step = 0; step < race.getQuantum(); step++) {
            car.advance(Events.effectiveSpeed(car, race));
            if (car.getPosition() >= race.getFinishLine()) break;
            pauseStep();
        }
        car.incrementTurns();

        if (car.getPosition() >= race.getFinishLine()) {
            int place = race.recordFinish(car);
            if (place == 1) {
                System.out.println(">>> WINNER: " + car.getName() + " reached the finish line first!");
            }
        } else {
            car.setStatus(CarStatus.WAITING);
        }
    }

    private void pauseStep() {
        long nanos = TimeUnit.MILLISECONDS.toNanos(race.getStepMillis());
        while (nanos > 0) {
            try {
                nanos = stepPause.awaitNanos(nanos);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
