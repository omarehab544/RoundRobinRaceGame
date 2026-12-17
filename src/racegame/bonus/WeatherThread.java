package racegame.bonus;

import racegame.model.RaceState;

// Owner: Member 5 — Bonus Features
public class WeatherThread extends Thread {
    private final RaceState race;

    public WeatherThread(RaceState race) {
        super("Weather");
        this.race = race;
    }

    @Override
    public void run() {
    }
}
