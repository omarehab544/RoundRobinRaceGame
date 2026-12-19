package racegame.gui;

import racegame.model.CarStatus;
import racegame.model.Weather;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class TrackPanel extends JPanel {
    private static final int TOP_MARGIN = 64;
    private static final int BOTTOM_MARGIN = 64;
    private static final int LANE_STEP = 72;
    private static final long ANIMATION_NANOS = 180_000_000L;
    private final SpriteFactory sprites;
    private final List<Decoration> decorations;
    private final double[] displayedPositions;
    private final Map<String, Long> obstacleUntil = new HashMap<>();
    private double[] startPositions;
    private double[] targetPositions;
    private RaceSnapshot snapshot;
    private long animationStartNanos;
    private int animationFrame;

    TrackPanel(int carCount, SpriteFactory sprites) {
        this.sprites = sprites;
        displayedPositions = new double[carCount];
        startPositions = new double[carCount];
        targetPositions = new double[carCount];
        decorations = createDecorations();
        setOpaque(true);
        setBackground(new Color(80, 146, 66));
        setPreferredSize(new Dimension(790, TOP_MARGIN + carCount * LANE_STEP + BOTTOM_MARGIN));
    }

    void setSnapshot(RaceSnapshot snapshot) {
        double[] current = currentPositions();
        this.snapshot = snapshot;
        startPositions = current;
        targetPositions = new double[snapshot.cars.size()];
        for (int i = 0; i < snapshot.cars.size(); i++) {
            targetPositions[i] = snapshot.cars.get(i).position;
        }
        animationStartNanos = System.nanoTime();
        repaint();
    }

    void advanceFrame() {
        animationFrame++;
        repaint();
    }

    void showObstacle(String carName) {
        obstacleUntil.put(carName, System.nanoTime() + 1_800_000_000L);
        repaint();
    }

    private double[] currentPositions() {
        if (snapshot == null) {
            return displayedPositions.clone();
        }
        double progress = Math.min(1.0, (double) (System.nanoTime() - animationStartNanos) / ANIMATION_NANOS);
        double[] current = new double[displayedPositions.length];
        for (int i = 0; i < current.length; i++) {
            current[i] = startPositions[i] + (targetPositions[i] - startPositions[i]) * progress;
        }
        return current;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        tileGrass(g);
        Weather weather = snapshot != null && snapshot.weatherEnabled ? snapshot.weather : Weather.CLEAR;
        paintWeather(g, weather);
        paintDecorations(g);
        if (snapshot != null) {
            paintLanes(g, snapshot, currentPositions());
        }
        if (weather == Weather.RAIN) {
            paintRain(g);
        }
        g.dispose();
    }

    private void tileGrass(Graphics2D g) {
        int tileSize = 16 * SpriteFactory.SCALE;
        var grass = sprites.get("grass.png");
        for (int y = 0; y < getHeight(); y += tileSize) {
            for (int x = 0; x < getWidth(); x += tileSize) {
                g.drawImage(grass, x, y, null);
            }
        }
    }

    private void paintWeather(Graphics2D g, Weather weather) {
        if (weather == Weather.RAIN) {
            g.setColor(new Color(61, 97, 135, 68));
            g.fillRect(0, 0, getWidth(), getHeight());
        } else if (weather == Weather.FOG) {
            g.setColor(new Color(197, 205, 207, 85));
            g.fillRect(0, 0, getWidth(), getHeight());
            long tick = System.nanoTime() / 120_000_000L;
            for (int i = 0; i < 6; i++) {
                int x = (int) ((i * 163L + tick * (i % 2 == 0 ? 1 : -1) + getWidth() * 4L) % (getWidth() + 120)) - 60;
                int y = (i * 97 + 12) % Math.max(1, getHeight());
                g.setColor(new Color(241, 243, 237, 80));
                g.fillOval(x, y, 108, 34);
                g.setColor(new Color(224, 229, 226, 65));
                g.fillOval(x + 38, y - 10, 90, 43);
            }
        }
    }

    private void paintDecorations(Graphics2D g) {
        for (Decoration decoration : decorations) {
            int x = (int) (decoration.xFraction * Math.max(0, getWidth() - 48));
            int y = decoration.bottom ? getHeight() - spriteHeight(decoration.sprite) - 2 : 2;
            g.drawImage(sprites.get(decoration.sprite), x, y, null);
        }
    }

    private void paintLanes(Graphics2D g, RaceSnapshot state, double[] positions) {
        int trackStart = 155;
        int finishX = getWidth() - 104;
        int trackWidth = Math.max(1, finishX - trackStart);
        var dirt = sprites.get("dirt.png");
        var dirtVariant = sprites.get("dirt-variant.png");
        var fence = sprites.get("fence.png");
        var finish = sprites.get("finish.png");

        for (int i = 0; i < state.cars.size(); i++) {
            RaceSnapshot.CarSnapshot car = state.cars.get(i);
            int laneY = TOP_MARGIN + i * LANE_STEP;
            boolean active = car.id == state.currentTurn && car.status != CarStatus.FINISHED;
            if (active) {
                g.setColor(new Color(255, 222, 113, 120));
                g.setStroke(new BasicStroke(3f));
                g.drawRoundRect(5, laneY + 2, getWidth() - 11, LANE_STEP - 6, 12, 12);
                g.setColor(new Color(255, 239, 167));
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
                g.drawString("▶", 17, laneY + 43);
            }

            g.setColor(new Color(247, 232, 190));
            g.fillRoundRect(43, laneY + 5, 100, 21, 5, 5);
            g.setColor(new Color(77, 50, 37));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
            g.drawString(car.name, 48, laneY + 20);

            for (int x = trackStart, tile = 0; x < finishX; x += 16 * SpriteFactory.SCALE, tile++) {
                g.drawImage((tile + i) % 3 == 0 ? dirtVariant : dirt, x, laneY + 12, null);
            }

            if (state.eventsEnabled) {
                for (RaceSnapshot.BoostZoneSnapshot zone : state.boostZones) {
                    int zoneX = trackStart + (int) ((long) zone.start * trackWidth / state.finishLine);
                    int zoneEnd = trackStart + (int) ((long) zone.endExclusive * trackWidth / state.finishLine);
                    g.setColor(new Color(255, 207, 67, 72));
                    g.fillRect(zoneX, laneY + 14, Math.max(2, zoneEnd - zoneX), 43);
                    g.drawImage(sprites.get("hay.png"), zoneX, laneY + 15, null);
                }
            }

            g.drawImage(finish, finishX, laneY + 3, null);
            g.setColor(new Color(54, 43, 35));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 11));
            g.drawString(Math.min(car.position, state.finishLine) + "/" + state.finishLine, finishX + 27, laneY + 37);

            double fraction = Math.max(0, Math.min(1.0, positions[i] / state.finishLine));
            int carX = trackStart + (int) Math.round(fraction * Math.max(0, trackWidth - 48));
            int carY = laneY + 20 + (active && (animationFrame / 7) % 2 == 1 ? -2 : 0);
            String carSprite = "car-" + (car.id + 1) + (car.status == CarStatus.RUNNING
                    && (animationFrame / 7) % 2 == 1 ? "-running" : "") + ".png";
            g.drawImage(sprites.get(carSprite), carX, carY, null);

            if (car.status == CarStatus.BLOCKED) {
                g.setColor(new Color(92, 48, 34));
                g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
                g.drawString("!", carX + 46, carY + 1);
            } else if (car.status == CarStatus.FINISHED) {
                g.drawImage(sprites.get("flag.png"), carX + 39, carY - 17, null);
            }

            Long obstacleDeadline = obstacleUntil.get(car.name);
            if (obstacleDeadline != null) {
                if (obstacleDeadline > System.nanoTime()) {
                    g.drawImage(sprites.get("obstacle-log.png"), carX + 12, laneY + 43, null);
                } else {
                    obstacleUntil.remove(car.name);
                }
            }

            g.drawImage(fence, trackStart, laneY + 54, null);
            for (int x = trackStart + 16 * SpriteFactory.SCALE; x < finishX; x += 16 * SpriteFactory.SCALE) {
                g.drawImage(fence, x, laneY + 54, null);
            }
        }
    }

    private void paintRain(Graphics2D g) {
        var drop = sprites.get("rain-drop.png");
        int phase = animationFrame * 5;
        for (int i = 0; i < 18; i++) {
            int x = (i * 71 + 17) % Math.max(1, getWidth());
            int y = (i * 43 + phase) % Math.max(1, getHeight());
            g.drawImage(drop, x, y, null);
        }
    }

    private List<Decoration> createDecorations() {
        List<Decoration> result = new ArrayList<>();
        Random random = new Random(233233L);
        String[] types = {"tree.png", "bush.png", "flower.png", "rock.png"};
        for (int i = 0; i < 18; i++) {
            String type = types[random.nextInt(types.length)];
            float x = 0.02f + random.nextFloat() * 0.92f;
            result.add(new Decoration(type, x, random.nextBoolean()));
        }
        return List.copyOf(result);
    }

    private static int spriteHeight(String sprite) {
        if (sprite.equals("tree.png")) return 20 * SpriteFactory.SCALE;
        if (sprite.equals("bush.png")) return 12 * SpriteFactory.SCALE;
        return 8 * SpriteFactory.SCALE;
    }


    private static final class Decoration {
        private final String sprite;
        private final float xFraction;
        private final boolean bottom;

        private Decoration(String sprite, float xFraction, boolean bottom) {
            this.sprite = sprite;
            this.xFraction = xFraction;
            this.bottom = bottom;
        }
    }
}