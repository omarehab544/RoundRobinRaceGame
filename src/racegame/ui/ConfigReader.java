package racegame.ui;

import racegame.model.RaceConfig;

// Owner: Member 4 — Setup & Display
public final class ConfigReader {
    private ConfigReader() {
    }

    public static RaceConfig read(String[] args) {
        return RaceConfig.defaults();
    }
}
