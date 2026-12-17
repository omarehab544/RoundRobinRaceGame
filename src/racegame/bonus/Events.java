package racegame.bonus;

import racegame.model.Car;
import racegame.model.RaceState;

// Owner: Member 5 — Bonus Features
// Called by CarThread while holding the race lock.
public final class Events {
    private Events() {
    }

    public static int effectiveSpeed(Car car, RaceState race) {
        double factor = race.getConfig().isWeatherEnabled() ? race.getWeather().getSpeedFactor() : 1.0;
        return Math.max(1, (int) Math.round(car.getSpeed() * factor));
    }

    public static boolean shouldSkipTurn(Car car, RaceState race) {
        return false;
    }
}
