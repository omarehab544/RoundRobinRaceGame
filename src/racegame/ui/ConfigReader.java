package racegame.ui;

import racegame.model.RaceConfig;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import java.util.Set;

// Owner: Member 4 — Setup & Display
/**
 * Reads the race setup from the user (console).
 * - Every question has a default value: just press Enter to accept it.
 * - Invalid input is rejected with a message and the question is asked again.
 * - If the input ends (e.g. piped input / Ctrl+D), the defaults are used for the rest.
 * - Run with "--default" to skip all questions.
 */
public final class ConfigReader {

    // Limits (MIN_CARS / MAX_CARS come from RaceConfig)
    private static final int DEFAULT_CARS = 3;
    private static final int DEFAULT_FINISH_LINE = 100;
    private static final int MIN_FINISH_LINE = 10;
    private static final int MAX_FINISH_LINE = 10_000;
    private static final int DEFAULT_QUANTUM = 3;
    private static final int MAX_QUANTUM = 100;
    private static final int MIN_SPEED = 1;
    private static final int MAX_SPEED = 50;
    private static final int MAX_NAME_LENGTH = 12;
    private static final int STEP_MILLIS = 100;
    private static final int[] DEFAULT_SPEEDS = {3, 4, 5};

    private ConfigReader() {
    }

    public static RaceConfig read(String[] args) {
        for (String a : args) {
            if (a.equalsIgnoreCase("--default") || a.equalsIgnoreCase("--defaults")) {
                return RaceConfig.defaults();
            }
        }

        // Not closed on purpose: closing it would close System.in.
        Scanner in = new Scanner(System.in);

        System.out.println("================ RACE SETUP ================");
        System.out.println("(press Enter on any question to use the default value)");
        System.out.println();

        int numCars = readInt(in, "Number of cars (" + RaceConfig.MIN_CARS + "-" + RaceConfig.MAX_CARS + ")",
                RaceConfig.MIN_CARS, RaceConfig.MAX_CARS, DEFAULT_CARS);
        int finishLine = readInt(in, "Finish line distance in units (" + MIN_FINISH_LINE + "-" + MAX_FINISH_LINE + ")",
                MIN_FINISH_LINE, MAX_FINISH_LINE, DEFAULT_FINISH_LINE);
        int quantum = readInt(in, "Time quantum in simulation steps per turn (1-" + MAX_QUANTUM + ")",
                1, MAX_QUANTUM, DEFAULT_QUANTUM);

        System.out.println();
        System.out.println("--- Cars (name up to " + MAX_NAME_LENGTH + " chars, speed " + MIN_SPEED + "-" + MAX_SPEED
                + " units per step) ---");

        List<String> names = new ArrayList<>();
        List<Integer> speeds = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < numCars; i++) {
            String defName = freeDefaultName(used, i + 1);
            String name = readName(in, "Car " + (i + 1) + " name", defName, used);
            int defSpeed = DEFAULT_SPEEDS[i % DEFAULT_SPEEDS.length];
            int speed = readInt(in, "Car " + (i + 1) + " (" + name + ") speed", MIN_SPEED, MAX_SPEED, defSpeed);
            used.add(name.toLowerCase(Locale.ROOT));
            names.add(name);
            speeds.add(speed);
        }

        System.out.println();
        boolean weather = readYesNo(in, "Enable dynamic weather (bonus)?", false);
        boolean events = readYesNo(in, "Enable random obstacles / boosts / breakdowns (bonus)?", false);
        System.out.println();

        return new RaceConfig(names, speeds, finishLine, quantum, STEP_MILLIS, weather, events);
    }

    // ---------------------------------------------------------------- helpers

    /** Returns the next line, or null when the input has ended. */
    private static String readLine(Scanner in) {
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    private static int readInt(Scanner in, String question, int min, int max, int def) {
        while (true) {
            System.out.print(question + " [default " + def + "]: ");
            String line = readLine(in);
            if (line == null) {
                System.out.println(def);
                return def;
            }
            if (line.isEmpty()) {
                return def;
            }
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  Invalid: enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Invalid: \"" + line + "\" is not a whole number. Try again.");
            }
        }
    }

    private static String readName(Scanner in, String question, String def, Set<String> used) {
        while (true) {
            System.out.print(question + " [default " + def + "]: ");
            String line = readLine(in);
            if (line == null || line.isEmpty()) {
                if (line == null) {
                    System.out.println(def);
                }
                return def;
            }
            if (line.length() > MAX_NAME_LENGTH) {
                System.out.println("  Invalid: the name is too long (max " + MAX_NAME_LENGTH + " characters).");
            } else if (used.contains(line.toLowerCase(Locale.ROOT))) {
                System.out.println("  Invalid: the name \"" + line + "\" is already used. Each car needs a unique name.");
            } else {
                return line;
            }
        }
    }

    private static boolean readYesNo(Scanner in, String question, boolean def) {
        while (true) {
            System.out.print(question + " (y/n) [default " + (def ? "y" : "n") + "]: ");
            String line = readLine(in);
            if (line == null) {
                System.out.println(def ? "y" : "n");
                return def;
            }
            if (line.isEmpty()) {
                return def;
            }
            String l = line.toLowerCase(Locale.ROOT);
            if (l.equals("y") || l.equals("yes")) {
                return true;
            }
            if (l.equals("n") || l.equals("no")) {
                return false;
            }
            System.out.println("  Invalid: answer y or n.");
        }
    }

    /** "Car1", "Car2", ... — skips names the user already typed for earlier cars. */
    private static String freeDefaultName(Set<String> used, int start) {
        int n = start;
        while (used.contains(("car" + n).toLowerCase(Locale.ROOT))) {
            n++;
        }
        return "Car" + n;
    }
}