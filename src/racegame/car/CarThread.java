package racegame.car;

import racegame.model.Car;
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
    }
}
