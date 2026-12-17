package racegame.model;

import java.util.List;

public class RaceConfig {
    public static final int MIN_CARS = 3;
    public static final int MAX_CARS = 8;

    private final List<String> names;
    private final List<Integer> speeds;
    private final int finishLine;
    private final int quantum;
    private final int stepMillis;
    private final boolean weatherEnabled;
    private final boolean eventsEnabled;

    public RaceConfig(List<String> names, List<Integer> speeds, int finishLine, int quantum,
                      int stepMillis, boolean weatherEnabled, boolean eventsEnabled) {
        if (names.size() != speeds.size()) {
            throw new IllegalArgumentException("Each car needs a name and a speed");
        }
        if (names.size() < MIN_CARS || names.size() > MAX_CARS) {
            throw new IllegalArgumentException("Number of cars must be between " + MIN_CARS + " and " + MAX_CARS);
        }
        if (finishLine <= 0 || quantum <= 0 || stepMillis < 0) {
            throw new IllegalArgumentException("Finish line and quantum must be positive");
        }
        this.names = List.copyOf(names);
        this.speeds = List.copyOf(speeds);
        this.finishLine = finishLine;
        this.quantum = quantum;
        this.stepMillis = stepMillis;
        this.weatherEnabled = weatherEnabled;
        this.eventsEnabled = eventsEnabled;
    }

    public static RaceConfig defaults() {
        return new RaceConfig(List.of("A", "B", "C"), List.of(3, 4, 5), 100, 3, 100, false, false);
    }

    public int getNumCars() {
        return names.size();
    }

    public List<String> getNames() {
        return names;
    }

    public List<Integer> getSpeeds() {
        return speeds;
    }

    public int getFinishLine() {
        return finishLine;
    }

    public int getQuantum() {
        return quantum;
    }

    public int getStepMillis() {
        return stepMillis;
    }

    public boolean isWeatherEnabled() {
        return weatherEnabled;
    }

    public boolean isEventsEnabled() {
        return eventsEnabled;
    }
}
