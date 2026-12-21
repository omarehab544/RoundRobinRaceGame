package racegame.car;

import racegame.bonus.Events;
import racegame.model.Car;
import racegame.model.CarStatus;
import racegame.model.RaceState;
import racegame.model.Weather;

import java.util.concurrent.TimeUnit;

// Owner: Manar Samir — Car Threads
public class CarThread extends Thread {
    private final Car car;
    private final RaceState race;
    private Weather knownWeather;

    public CarThread(Car car, RaceState race) {
        super("Car-" + car.getName());
        this.car = car;
        this.race = race;
    }

    public Car getCar() {
        return car;
    }

    @Override
    public void run() {
        int id = car.getId();
        race.getLock().lock();
        try {
            knownWeather = race.getWeather();
            while (true) {
                while (race.getCurrentTurn() != id && !race.isRaceOver()) {
                    race.turnStartedCondition(id).awaitUninterruptibly();
                    checkWeatherUpdate();
                }
                if (race.isRaceOver()) return;

                checkWeatherUpdate();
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
        while (nanos > 0 && !race.isRaceOver()) {
            try {
                nanos = race.turnStartedCondition(car.getId()).awaitNanos(nanos);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            checkWeatherUpdate();
        }
    }

    private void checkWeatherUpdate() {
        if (!race.getConfig().isWeatherEnabled()) return;
        Weather now = race.getWeather();
        if (now != knownWeather) {
            knownWeather = now;
            System.out.println("[CAR] " + car.getName() + " received weather update: " + now
                    + " (speed x" + now.getSpeedFactor() + ")");
        }
    }
}
