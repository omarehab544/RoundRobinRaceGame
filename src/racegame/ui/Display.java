package racegame.ui;

import racegame.model.Car;
import racegame.model.CarStatus;
import racegame.model.RaceState;

import java.util.List;

// Owner: Member 4 — Setup & Display
// showTrack is called by the scheduler while it already holds the race lock.
public final class Display {

    private static final int TRACK_WIDTH = 50;

    // ANSI colors (turned off if NO_COLOR is set, or on a plain Windows console)
    private static final boolean COLOR = colorSupported();
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN = "\u001B[36m";
    private static final String GRAY = "\u001B[90m";
    private static final String[] CAR_COLORS = {
            "\u001B[31m", "\u001B[34m", "\u001B[35m", "\u001B[32m",
            "\u001B[33m", "\u001B[36m", "\u001B[91m", "\u001B[94m"
    };

    /** Turn counters seen at the last drawing — used to find which car just ran. */
    private static int[] lastTurns = new int[0];

    private Display() {
    }

    // ------------------------------------------------------------ race setup

    public static void showConfig(RaceState race) {
        List<Car> cars = race.getCars();
        int nameW = nameWidth(cars);

        System.out.println();
        System.out.println(c(BOLD, "============== RACE CONFIGURATION =============="));
        System.out.println("Cars            : " + race.getNumCars());
        System.out.println("Finish line     : " + race.getFinishLine() + " units");
        System.out.println("Time quantum    : " + race.getQuantum() + " simulation step(s) per turn");
        System.out.println("Movement rule   : in its turn a car moves  speed x quantum  units");
        System.out.println("Scheduling      : Round-Robin (cars take turns in order, finished cars are skipped)");
        System.out.println("Weather         : " + (race.getConfig().isWeatherEnabled() ? "ON" : "off"));
        System.out.println("Random events   : " + (race.getConfig().isEventsEnabled() ? "ON" : "off"));
        System.out.println();
        System.out.println(pad("#", 3) + pad("Car", nameW + 2) + pad("Speed", 8) + "Units per turn");
        System.out.println(repeat('-', 3 + nameW + 2 + 8 + 14));
        for (Car car : cars) {
            String name = c(carColor(car), pad(car.getName(), nameW));
            System.out.println(pad(String.valueOf(car.getId() + 1), 3) + name + "  "
                    + pad(String.valueOf(car.getSpeed()), 8)
                    + (car.getSpeed() * race.getQuantum()));
        }
        System.out.println(c(BOLD, "================================================"));
        System.out.println("Starting positions: all cars at 0.  Race starts now!");
        System.out.println();
    }

    // ----------------------------------------------------------- live track

    /**
     * Draws the track. The lock must be held (the scheduler holds it).
     * The car that just finished its turn is found automatically.
     */
    public static void showTrack(RaceState race) {
        List<Car> cars = race.getCars();
        if (lastTurns.length != cars.size()) {
            lastTurns = new int[cars.size()];
        }
        Car justRan = null;
        for (Car car : cars) {
            int turns = car.getTurnsUsed();
            if (turns != lastTurns[car.getId()]) {
                justRan = car;
                lastTurns[car.getId()] = turns;
            }
        }
        showTrack(race, justRan);
    }

    /** Same as {@link #showTrack(RaceState)} but the scheduler tells us which car just ran. */
    public static void showTrack(RaceState race, Car justRan) {
        List<Car> cars = race.getCars();
        int nameW = nameWidth(cars);
        int finish = race.getFinishLine();

        StringBuilder head = new StringBuilder();
        head.append("--- Cycle ").append(race.getCycle());
        if (justRan != null) {
            head.append(" | Turn: ").append(justRan.getName());
        }
        head.append(" | Finished: ").append(race.getFinishedCount()).append('/').append(cars.size());
        if (race.getConfig().isWeatherEnabled()) {
            head.append(" | Weather: ").append(race.getWeather());
        }
        head.append(" ---");
        System.out.println(c(BOLD, head.toString()));

        for (Car car : cars) {
            int pos = car.getPosition();
            CarStatus status = car.getStatus();
            boolean mine = (justRan != null && car.getId() == justRan.getId());

            StringBuilder line = new StringBuilder();
            line.append(c(carColor(car), pad(car.getName(), nameW))).append(" |");
            line.append(trackBar(car, pos, finish));
            line.append("| ").append(padLeft(Math.min(pos, finish) + "/" + finish, String.valueOf(finish).length() * 2 + 1));
            line.append("  ").append(statusText(car, status));
            if (mine) {
                line.append(c(CYAN, "  <-- turn"));
            }
            System.out.println(line);
        }
        System.out.println();
    }

    private static String trackBar(Car car, int pos, int finish) {
        int clamped = Math.min(Math.max(pos, 0), finish);
        int col = (int) ((long) clamped * TRACK_WIDTH / finish);
        if (col >= TRACK_WIDTH) {
            col = TRACK_WIDTH - 1;
        }
        boolean done = pos >= finish;
        StringBuilder sb = new StringBuilder();
        String dots = c(GRAY, repeat('.', col));
        sb.append(dots);
        sb.append(c(carColor(car) + BOLD, done ? "#" : ">"));
        sb.append(c(GRAY, repeat('.', TRACK_WIDTH - col - 1)));
        return sb.toString();
    }

    private static String statusText(Car car, CarStatus status) {
        switch (status) {
            case FINISHED:
                return c(GREEN, "FINISHED (place " + car.getFinishPlace() + ")");
            case RUNNING:
                return c(YELLOW, "RUNNING");
            case BLOCKED:
                return c(YELLOW, "BLOCKED");
            default:
                return "WAITING";
        }
    }

    // --------------------------------------------------------------- results

    public static void showResults(RaceState race) {
        race.getLock().lock();
        try {
            List<Car> order = race.getFinishOrder();
            List<Car> cars = race.getCars();
            int nameW = nameWidth(cars);

            System.out.println();
            System.out.println(c(BOLD, "================= RACE RESULTS ================="));
            Car winner = race.getWinner();
            if (winner != null) {
                System.out.println(c(GREEN + BOLD, "WINNER: " + winner.getName()
                        + "  (reached the finish line in " + winner.getTurnsUsed() + " turns)"));
            } else {
                System.out.println("No car reached the finish line.");
            }
            System.out.println();
            System.out.println("Finishing order (finish line = " + race.getFinishLine() + "):");
            System.out.println(pad("Place", 7) + pad("Car", nameW + 2) + pad("Final position", 16) + "Turns");
            System.out.println(repeat('-', 7 + nameW + 2 + 16 + 5));
            for (Car car : order) {
                System.out.println(pad(String.valueOf(car.getFinishPlace()), 7)
                        + c(carColor(car), pad(car.getName(), nameW)) + "  "
                        + pad(String.valueOf(car.getPosition()), 16)
                        + car.getTurnsUsed());
            }
            // cars that did not finish (race stopped early)
            boolean header = false;
            for (Car car : cars) {
                if (!car.isFinished()) {
                    if (!header) {
                        System.out.println();
                        System.out.println("Did not finish:");
                        header = true;
                    }
                    System.out.println(pad("-", 7) + pad(car.getName(), nameW + 2)
                            + pad(String.valueOf(car.getPosition()), 16) + car.getTurnsUsed());
                }
            }
            System.out.println(c(BOLD, "================================================"));
        } finally {
            race.getLock().unlock();
        }
    }

    // --------------------------------------------------------------- helpers

    private static String carColor(Car car) {
        return CAR_COLORS[car.getId() % CAR_COLORS.length];
    }

    private static String c(String color, String text) {
        return COLOR ? color + text + RESET : text;
    }

    private static boolean colorSupported() {
        if (System.getenv("NO_COLOR") != null) {
            return false;
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return System.getenv("WT_SESSION") != null || System.getenv("TERM") != null;
        }
        return true;
    }

    private static int nameWidth(List<Car> cars) {
        int w = 3;
        for (Car car : cars) {
            w = Math.max(w, car.getName().length());
        }
        return w;
    }

    private static String pad(String s, int width) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }

    private static String padLeft(String s, int width) {
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < width; i++) {
            sb.append(' ');
        }
        return sb.append(s).toString();
    }

    private static String repeat(char ch, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(ch);
        }
        return sb.toString();
    }
}