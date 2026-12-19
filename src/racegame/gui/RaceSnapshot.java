package racegame.gui;

import racegame.bonus.Events;
import racegame.model.Car;
import racegame.model.CarStatus;
import racegame.model.RaceState;
import racegame.model.Weather;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RaceSnapshot {
    final int cycle;
    final int currentTurn;
    final int finishLine;
    final int quantum;
    final int finishedCount;
    final boolean raceOver;
    final boolean weatherEnabled;
    final boolean eventsEnabled;
    final Weather weather;
    final List<CarSnapshot> cars;
    final List<CarSnapshot> finishOrder;
    final List<BoostZoneSnapshot> boostZones;

    private RaceSnapshot(int cycle, int currentTurn, int finishLine, int quantum, int finishedCount,
                         boolean raceOver, boolean weatherEnabled, boolean eventsEnabled, Weather weather,
                         List<CarSnapshot> cars, List<CarSnapshot> finishOrder,
                         List<BoostZoneSnapshot> boostZones) {
        this.cycle = cycle;
        this.currentTurn = currentTurn;
        this.finishLine = finishLine;
        this.quantum = quantum;
        this.finishedCount = finishedCount;
        this.raceOver = raceOver;
        this.weatherEnabled = weatherEnabled;
        this.eventsEnabled = eventsEnabled;
        this.weather = weather;
        this.cars = List.copyOf(cars);
        this.finishOrder = List.copyOf(finishOrder);
        this.boostZones = List.copyOf(boostZones);
    }

    static RaceSnapshot tryCapture(RaceState race) {
        if (!race.getLock().tryLock()) {
            return null;
        }
        try {
            return captureLocked(race);
        } finally {
            race.getLock().unlock();
        }
    }

    public static RaceSnapshot capture(RaceState race) {
        race.getLock().lock();
        try {
            return captureLocked(race);
        } finally {
            race.getLock().unlock();
        }
    }

    private static RaceSnapshot captureLocked(RaceState race) {
        List<CarSnapshot> cars = new ArrayList<>(race.getNumCars());
        Map<Integer, CarSnapshot> carsById = new HashMap<>();
        for (Car car : race.getCars()) {
            CarSnapshot snapshot = new CarSnapshot(car.getId(), car.getName(), car.getSpeed(), car.getPosition(),
                    car.getStatus(), car.getFinishPlace(), car.getTurnsUsed());
            cars.add(snapshot);
            carsById.put(car.getId(), snapshot);
        }

        List<CarSnapshot> finishOrder = new ArrayList<>();
        for (Car car : race.getFinishOrder()) {
            finishOrder.add(carsById.get(car.getId()));
        }

        List<BoostZoneSnapshot> boostZones = new ArrayList<>();
        if (race.getConfig().isEventsEnabled()) {
            for (Events.BoostZoneView zone : Events.getBoostZones(race)) {
                boostZones.add(new BoostZoneSnapshot(zone.getStart(), zone.getEndExclusive()));
            }
        }

        return new RaceSnapshot(race.getCycle(), race.getCurrentTurn(), race.getFinishLine(), race.getQuantum(),
                race.getFinishedCount(), race.isRaceOver(), race.getConfig().isWeatherEnabled(),
                race.getConfig().isEventsEnabled(), race.getWeather(), cars, finishOrder, boostZones);
    }

    static final class CarSnapshot {
        final int id;
        final String name;
        final int speed;
        final int position;
        final CarStatus status;
        final int finishPlace;
        final int turnsUsed;

        private CarSnapshot(int id, String name, int speed, int position, CarStatus status,
                            int finishPlace, int turnsUsed) {
            this.id = id;
            this.name = name;
            this.speed = speed;
            this.position = position;
            this.status = status;
            this.finishPlace = finishPlace;
            this.turnsUsed = turnsUsed;
        }
    }

    static final class BoostZoneSnapshot {
        final int start;
        final int endExclusive;

        private BoostZoneSnapshot(int start, int endExclusive) {
            this.start = start;
            this.endExclusive = endExclusive;
        }
    }
}