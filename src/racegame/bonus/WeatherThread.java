package racegame.bonus;

import racegame.model.RaceState;
import racegame.model.Weather;

import java.util.Locale;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;

// Owner: Member 5 — Bonus Features
public class WeatherThread extends Thread {
    private static final long WAIT_SLICE_NANOS = TimeUnit.MILLISECONDS.toNanos(250);

    private final RaceState race;
    private final Condition changeWait;
    private final Random random;

    public WeatherThread(RaceState race) {
        super("Weather");
        this.race = race;
        this.changeWait = race.getLock().newCondition();
        this.random = createRandom();
    }

    @Override
    public void run() {
        race.getLock().lock();
        try {
            while (!race.isRaceOver()) {
                long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(2_000L + random.nextInt(1_001));
                long remainingNanos = deadline - System.nanoTime();
                while (remainingNanos > 0 && !race.isRaceOver()) {
                    try {
                        changeWait.awaitNanos(Math.min(remainingNanos, WAIT_SLICE_NANOS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                    remainingNanos = deadline - System.nanoTime();
                }

                if (race.isRaceOver()) {
                    break;
                }

                Weather previous = race.getWeather();
                Weather[] weatherOptions = Weather.values();
                int nextIndex = random.nextInt(weatherOptions.length - 1);
                if (nextIndex >= previous.ordinal()) {
                    nextIndex++;
                }
                Weather next = weatherOptions[nextIndex];
                race.setWeather(next);
                System.out.println("[WEATHER] " + displayName(previous) + " -> " + displayName(next)
                        + " (" + weatherEffect(next) + ") - notifying car threads");
                for (int i = 0; i < race.getNumCars(); i++) {
                    race.turnStartedCondition(i).signalAll();
                }
            }
        } finally {
            race.getLock().unlock();
        }
    }

    private static Random createRandom() {
        String seed = System.getProperty("race.seed");
        if (seed != null) {
            try {
                return new Random(Long.parseLong(seed));
            } catch (NumberFormatException ignored) {
            }
        }
        return new Random();
    }

    private static String displayName(Weather weather) {
        String name = weather.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static String weatherEffect(Weather weather) {
        switch (weather) {
            case CLEAR:
                return "normal speed";
            case RAIN:
                return "cars slow down";
            case FOG:
                return "cars slow down a lot";
            default:
                throw new IllegalArgumentException("Unknown weather: " + weather);
        }
    }
}
