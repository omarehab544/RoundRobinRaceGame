package racegame.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class RaceState {
    public static final int NO_TURN = -1;

    private final RaceConfig config;
    private final List<Car> cars;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition[] turnStarted;
    private final Condition turnEnded = lock.newCondition();
    private final List<Car> finishOrder = new ArrayList<>();

    private int currentTurn = NO_TURN;
    private boolean turnDone;
    private int cycle;
    private boolean raceOver;
    private Weather weather = Weather.CLEAR;

    public RaceState(RaceConfig config) {
        this.config = config;
        int n = config.getNumCars();
        List<Car> list = new ArrayList<>(n);
        turnStarted = new Condition[n];
        for (int i = 0; i < n; i++) {
            list.add(new Car(i, config.getNames().get(i), config.getSpeeds().get(i), lock));
            turnStarted[i] = lock.newCondition();
        }
        cars = Collections.unmodifiableList(list);
    }

    public RaceConfig getConfig() {
        return config;
    }

    public List<Car> getCars() {
        return cars;
    }

    public Car getCar(int id) {
        return cars.get(id);
    }

    public int getNumCars() {
        return cars.size();
    }

    public int getFinishLine() {
        return config.getFinishLine();
    }

    public int getQuantum() {
        return config.getQuantum();
    }

    public int getStepMillis() {
        return config.getStepMillis();
    }

    public ReentrantLock getLock() {
        return lock;
    }

    public Condition turnStartedCondition(int carId) {
        return turnStarted[carId];
    }

    public Condition turnEndedCondition() {
        return turnEnded;
    }

    public int getCurrentTurn() {
        checkLock();
        return currentTurn;
    }

    public void setCurrentTurn(int carId) {
        checkLock();
        currentTurn = carId;
    }

    public boolean isTurnDone() {
        checkLock();
        return turnDone;
    }

    public void setTurnDone(boolean turnDone) {
        checkLock();
        this.turnDone = turnDone;
    }

    public int getCycle() {
        checkLock();
        return cycle;
    }

    public void incrementCycle() {
        checkLock();
        cycle++;
    }

    public boolean isRaceOver() {
        checkLock();
        return raceOver;
    }

    public void setRaceOver(boolean raceOver) {
        checkLock();
        this.raceOver = raceOver;
    }

    public Weather getWeather() {
        checkLock();
        return weather;
    }

    public void setWeather(Weather weather) {
        checkLock();
        this.weather = weather;
    }

    public int recordFinish(Car car) {
        checkLock();
        car.setStatus(CarStatus.FINISHED);
        finishOrder.add(car);
        car.setFinishPlace(finishOrder.size());
        return finishOrder.size();
    }

    public List<Car> getFinishOrder() {
        checkLock();
        return List.copyOf(finishOrder);
    }

    public Car getWinner() {
        checkLock();
        return finishOrder.isEmpty() ? null : finishOrder.get(0);
    }

    public int getFinishedCount() {
        checkLock();
        return finishOrder.size();
    }

    public boolean allFinished() {
        checkLock();
        return finishOrder.size() == cars.size();
    }

    private void checkLock() {
        if (!lock.isHeldByCurrentThread()) {
            throw new IllegalStateException("Race lock must be held to access shared race data");
        }
    }
}
