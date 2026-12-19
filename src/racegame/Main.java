package racegame;

import racegame.bonus.WeatherThread;
import racegame.car.CarThread;
import racegame.gui.RaceSnapshot;
import racegame.gui.RaceWindow;
import racegame.model.Car;
import racegame.model.RaceConfig;
import racegame.model.RaceState;
import racegame.scheduler.Scheduler;
import racegame.ui.ConfigReader;
import racegame.ui.Display;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        if (hasGuiFlag(args)) {
            runGui();
            System.exit(0);
            return;
        }

        runConsole(args);
    }

    private static void runConsole(String[] args) throws InterruptedException {
        RaceConfig config = ConfigReader.read(args);
        RaceState race = new RaceState(config);

        Display.showConfig(race);

        List<CarThread> carThreads = new ArrayList<>();
        for (Car car : race.getCars()) {
            CarThread t = new CarThread(car, race);
            carThreads.add(t);
            t.start();
        }

        WeatherThread weatherThread = null;
        if (config.isWeatherEnabled()) {
            weatherThread = new WeatherThread(race);
            weatherThread.start();
        }

        new Scheduler(race).run();

        for (CarThread t : carThreads) {
            t.join();
            System.out.println("Thread for car " + t.getCar().getName() + " joined");
        }
        if (weatherThread != null) {
            weatherThread.join();
            System.out.println("Weather thread joined");
        }

        Display.showResults(race);
    }

    private static void runGui() throws InterruptedException {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("Cannot start --gui because this environment is headless.");
            return;
        }

        AtomicReference<RaceConfig> selectedConfig = new AtomicReference<>();
        invokeOnEdtAndWait(() -> selectedConfig.set(RaceWindow.showSetupDialog()));
        RaceConfig config = selectedConfig.get();
        if (config == null) {
            return;
        }

        RaceState race = new RaceState(config);
        List<Car> raceCars;
        race.getLock().lock();
        try {
            Display.showConfig(race);
            raceCars = new ArrayList<>(race.getCars());
        } finally {
            race.getLock().unlock();
        }
        List<CarThread> carThreads = new ArrayList<>();
        for (Car car : raceCars) {
            carThreads.add(new CarThread(car, race));
        }
        WeatherThread weatherThread = config.isWeatherEnabled() ? new WeatherThread(race) : null;

        AtomicReference<RaceWindow> windowReference = new AtomicReference<>();
        Runnable shutdownAction = () -> stopRaceFromGui(race, carThreads, weatherThread);
        invokeOnEdtAndWait(() -> {
            RaceWindow window = new RaceWindow(race, config.getNumCars(), shutdownAction);
            window.installConsoleTee();
            window.showWindow();
            windowReference.set(window);
        });
        RaceWindow window = windowReference.get();

        for (CarThread carThread : carThreads) {
            carThread.start();
        }
        if (weatherThread != null) {
            weatherThread.start();
        }
        Thread schedulerThread = new Thread(() -> new Scheduler(race).run(), "Round-Robin-Scheduler");
        schedulerThread.start();
        schedulerThread.join();

        for (CarThread carThread : carThreads) {
            carThread.join();
            System.out.println("Thread for car " + carThread.getCar().getName() + " joined");
        }
        if (weatherThread != null) {
            weatherThread.join();
            System.out.println("Weather thread joined");
        }
        window.joinCloseHandler();

        if (window.isCloseRequested()) {
            window.restoreConsoleOutput();
            return;
        }

        Display.showResults(race);
        RaceSnapshot finalSnapshot = RaceSnapshot.capture(race);
        invokeOnEdtAndWait(() -> window.showResultsDialog(finalSnapshot));
        window.restoreConsoleOutput();
    }

    private static void stopRaceFromGui(RaceState race, List<CarThread> carThreads, WeatherThread weatherThread) {
        race.getLock().lock();
        try {
            race.setRaceOver(true);
            for (int i = 0; i < race.getNumCars(); i++) {
                race.turnStartedCondition(i).signalAll();
            }
        } finally {
            race.getLock().unlock();
        }

        for (CarThread carThread : carThreads) {
            carThread.interrupt();
        }
        if (weatherThread != null) {
            weatherThread.interrupt();
        }
    }

    private static boolean hasGuiFlag(String[] args) {
        for (String arg : args) {
            if (arg.equalsIgnoreCase("--gui")) {
                return true;
            }
        }
        return false;
    }

    private static void invokeOnEdtAndWait(Runnable task) throws InterruptedException {
        try {
            SwingUtilities.invokeAndWait(task);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("GUI action failed", e.getCause());
        }
    }
}
