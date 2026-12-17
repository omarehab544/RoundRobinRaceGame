package racegame;

import racegame.bonus.WeatherThread;
import racegame.car.CarThread;
import racegame.model.Car;
import racegame.model.RaceConfig;
import racegame.model.RaceState;
import racegame.scheduler.Scheduler;
import racegame.ui.ConfigReader;
import racegame.ui.Display;

import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws InterruptedException {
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
}
