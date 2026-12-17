package racegame.model;

public enum Weather {
    CLEAR(1.0),
    RAIN(0.7),
    FOG(0.5);

    private final double speedFactor;

    Weather(double speedFactor) {
        this.speedFactor = speedFactor;
    }

    public double getSpeedFactor() {
        return speedFactor;
    }
}
