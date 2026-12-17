package racegame.model;

import java.util.concurrent.locks.ReentrantLock;

public class Car {
    private final int id;
    private final String name;
    private final int speed;
    private final ReentrantLock guard;

    private int position;
    private CarStatus status = CarStatus.WAITING;
    private int turnsUsed;
    private int finishPlace;

    Car(int id, String name, int speed, ReentrantLock guard) {
        this.id = id;
        this.name = name;
        this.speed = speed;
        this.guard = guard;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getSpeed() {
        return speed;
    }

    public int getPosition() {
        checkGuard();
        return position;
    }

    public void advance(int units) {
        checkGuard();
        position += units;
    }

    public CarStatus getStatus() {
        checkGuard();
        return status;
    }

    public void setStatus(CarStatus status) {
        checkGuard();
        this.status = status;
    }

    public boolean isFinished() {
        checkGuard();
        return status == CarStatus.FINISHED;
    }

    public int getTurnsUsed() {
        checkGuard();
        return turnsUsed;
    }

    public void incrementTurns() {
        checkGuard();
        turnsUsed++;
    }

    public int getFinishPlace() {
        checkGuard();
        return finishPlace;
    }

    void setFinishPlace(int finishPlace) {
        this.finishPlace = finishPlace;
    }

    private void checkGuard() {
        if (!guard.isHeldByCurrentThread()) {
            throw new IllegalStateException("Race lock must be held to access car " + name);
        }
    }
}
