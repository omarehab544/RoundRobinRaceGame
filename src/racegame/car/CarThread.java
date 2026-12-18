package racegame.car;

import racegame.model.Car;
import racegame.model.CarStatus;
import racegame.model.RaceState;

// Owner: Member 3 — Car Threads
public class CarThread extends Thread {
    private final Car car;
    private final RaceState race;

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
            while (true) {
                // Block (no busy waiting) until the scheduler gives me the turn or the race ends
                while (race.getCurrentTurn() != id && !race.isRaceOver()) {
                    race.turnStartedCondition(id).awaitUninterruptibly();
                }
                if (race.isRaceOver()) return;

                // My turn: move once by speed * quantum
                car.setStatus(CarStatus.RUNNING);
                car.advance(car.getSpeed() * race.getQuantum());
                car.incrementTurns();

                if (car.getPosition() >= race.getFinishLine()) {
                    race.recordFinish(car);          // marks FINISHED + finish place
                } else {
                    car.setStatus(CarStatus.WAITING);
                }

                // End my turn: clear the turn FIRST, then tell the scheduler
                race.setCurrentTurn(RaceState.NO_TURN);
                race.setTurnDone(true);
                race.turnEndedCondition().signal();

                if (car.isFinished()) return;        // finished cars get no more turns
            }
        } finally {
            race.getLock().unlock();
        }
    }
}
