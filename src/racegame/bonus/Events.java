package racegame.bonus;

import racegame.model.Car;
import racegame.model.RaceState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

// Owner: Member 5 — Bonus Features
public final class Events {
    private static final double OBSTACLE_CHANCE = 0.10;
    private static final double BREAKDOWN_CHANCE = 0.08;
    private static final double SHORT_BOOST_CHANCE = 0.05;
    private static final Map<RaceState, EventState> RACE_EVENTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private Events() {
    }

    public static int effectiveSpeed(Car car, RaceState race) {
        double factor = race.getConfig().isWeatherEnabled() ? race.getWeather().getSpeedFactor() : 1.0;
        double speed = car.getSpeed() * factor;
        if (!race.getConfig().isEventsEnabled()) {
            return Math.max(1, (int) Math.round(speed));
        }

        EventState state = stateFor(race);
        int carId = car.getId();
        int position = car.getPosition();
        boolean inBoostZone = state.enterBoostZones(car, carId, position);

        if (state.breakdownStepsRemaining[carId] > 0) {
            state.breakdownStepsRemaining[carId]--;
            if (state.breakdownStepsRemaining[carId] == 0) {
                System.out.println("[EVENT] " + car.getName() + " recovered");
            }
            return 1;
        }

        if (state.shortBoostStepsRemaining[carId] > 0) {
            speed *= 2;
            state.shortBoostStepsRemaining[carId]--;
        }
        if (inBoostZone) {
            speed *= 2;
        }
        return Math.max(1, (int) Math.round(speed));
    }

    public static boolean shouldSkipTurn(Car car, RaceState race) {
        if (!race.getConfig().isEventsEnabled()) {
            return false;
        }

        EventState state = stateFor(race);
        int carId = car.getId();
        if (state.skippedPreviousTurn[carId]) {
            state.skippedPreviousTurn[carId] = false;
            return false;
        }

        if (state.random.nextDouble() < OBSTACLE_CHANCE) {
            state.skippedPreviousTurn[carId] = true;
            System.out.println("[EVENT] " + car.getName() + " hit an obstacle and loses its turn");
            return true;
        }

        if (state.breakdownStepsRemaining[carId] == 0 && state.random.nextDouble() < BREAKDOWN_CHANCE) {
            int remainingDistance = Math.max(1, race.getFinishLine() - car.getPosition());
            int breakdownSteps = Math.min(3 + state.random.nextInt(3),
                    Math.min(race.getQuantum(), remainingDistance));
            state.breakdownStepsRemaining[carId] = breakdownSteps;
            System.out.println("[EVENT] " + car.getName() + " broke down (speed 1 for "
                    + breakdownSteps + " steps)");
        }

        if (state.shortBoostStepsRemaining[carId] == 0 && state.random.nextDouble() < SHORT_BOOST_CHANCE) {
            state.shortBoostStepsRemaining[carId] = 3 + state.random.nextInt(3);
            System.out.println("[EVENT] " + car.getName() + " got a short boost for "
                    + state.shortBoostStepsRemaining[carId] + " steps");
        }
        return false;
    }

    public static List<BoostZoneView> getBoostZones(RaceState race) {
        if (!race.getLock().isHeldByCurrentThread()) {
            throw new IllegalStateException("Race lock must be held to read boost zones");
        }
        if (!race.getConfig().isEventsEnabled()) {
            return List.of();
        }

        List<BoostZoneView> zones = new ArrayList<>();
        for (BoostZone zone : stateFor(race).boostZones) {
            zones.add(new BoostZoneView(zone.start, zone.endExclusive));
        }
        return List.copyOf(zones);
    }

    private static EventState stateFor(RaceState race) {
        return RACE_EVENTS.computeIfAbsent(race, EventState::new);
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

    private static List<BoostZone> createBoostZones(int finishLine, Random random) {
        int count = 2 + random.nextInt(2);
        List<BoostZone> zones = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int length = Math.max(1, (int) Math.round(finishLine * (0.05 + random.nextDouble() * 0.03)));
            int maxStart = Math.max(1, finishLine - length - 1);
            int center = (i + 1) * finishLine / (count + 1);
            int jitter = Math.max(1, finishLine / (count * 6));
            center += random.nextInt(jitter * 2 + 1) - jitter;
            int start = Math.max(1, Math.min(center - length / 2, maxStart));
            zones.add(new BoostZone(start, start + length));
        }
        return List.copyOf(zones);
    }

    private static final class EventState {
        private final Random random = createRandom();
        private final List<BoostZone> boostZones;
        private final boolean[][] announcedZones;
        private final int[] breakdownStepsRemaining;
        private final int[] shortBoostStepsRemaining;
        private final boolean[] skippedPreviousTurn;

        private EventState(RaceState race) {
            boostZones = createBoostZones(race.getFinishLine(), random);
            announcedZones = new boolean[race.getNumCars()][boostZones.size()];
            breakdownStepsRemaining = new int[race.getNumCars()];
            shortBoostStepsRemaining = new int[race.getNumCars()];
            skippedPreviousTurn = new boolean[race.getNumCars()];
        }

        private boolean enterBoostZones(Car car, int carId, int position) {
            boolean inBoostZone = false;
            for (int zoneIndex = 0; zoneIndex < boostZones.size(); zoneIndex++) {
                BoostZone zone = boostZones.get(zoneIndex);
                if (position >= zone.start && position < zone.endExclusive) {
                    inBoostZone = true;
                    if (!announcedZones[carId][zoneIndex]) {
                        announcedZones[carId][zoneIndex] = true;
                        System.out.println("[EVENT] " + car.getName() + " entered boost zone " + zone.start + "-"
                                + (zone.endExclusive - 1) + " (speed x2)");
                    }
                }
            }
            return inBoostZone;
        }
    }

    private static final class BoostZone {
        private final int start;
        private final int endExclusive;

        private BoostZone(int start, int endExclusive) {
            this.start = start;
            this.endExclusive = endExclusive;
        }
    }

    public static final class BoostZoneView {
        private final int start;
        private final int endExclusive;

        private BoostZoneView(int start, int endExclusive) {
            this.start = start;
            this.endExclusive = endExclusive;
        }

        public int getStart() {
            return start;
        }

        public int getEndExclusive() {
            return endExclusive;
        }
    }
}
