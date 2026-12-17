package racegame.scheduler;

import racegame.model.RaceState;

// Owner: Member 2 — Round-Robin Scheduler
public class Scheduler {
    private final RaceState race;

    public Scheduler(RaceState race) {
        this.race = race;
    }

    public void run() {
        race.getLock().lock();
        try {
            race.setRaceOver(true);
            for (int i = 0; i < race.getNumCars(); i++) {
                race.turnStartedCondition(i).signal();
            }
        } finally {
            race.getLock().unlock();
        }
    }
}
