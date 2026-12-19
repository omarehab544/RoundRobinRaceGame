package racegame.gui;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

final class SpriteFactory {
    static final int SCALE = 3;
    private static final String RESOURCE_PATH = "/racegame/gui/assets/";
    private final Map<String, BufferedImage> sprites = new HashMap<>();

    BufferedImage get(String name) {
        return sprites.computeIfAbsent(name, this::createScaled);
    }

    BufferedImage renderPreviewSheet() {
        String[] names = {"grass.png", "dirt.png", "dirt-variant.png", "fence.png", "tree.png", "bush.png",
                "flower.png", "rock.png", "hay.png", "obstacle-log.png", "finish.png", "flag.png",
                "car-1.png", "car-2.png", "car-3.png", "car-4.png", "car-5.png", "car-6.png",
                "car-7.png", "car-8.png"};
        int cellWidth = 160;
        int cellHeight = 100;
        BufferedImage preview = new BufferedImage(cellWidth * 4, cellHeight * 5, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();
        g.setColor(new Color(235, 226, 190));
        g.fillRect(0, 0, preview.getWidth(), preview.getHeight());
        g.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.BOLD, 12));
        for (int i = 0; i < names.length; i++) {
            int x = (i % 4) * cellWidth;
            int y = (i / 4) * cellHeight;
            g.setColor(new Color(82, 53, 35));
            g.drawRect(x + 4, y + 4, cellWidth - 8, cellHeight - 8);
            g.drawImage(get(names[i]), x + 14, y + 10, null);
            g.drawString(names[i], x + 14, y + cellHeight - 12);
        }
        g.dispose();
        return preview;
    }

    private BufferedImage createScaled(String name) {
        BufferedImage generated = generate(name);
        BufferedImage source = loadOverride(name, generated.getWidth(), generated.getHeight());
        if (source == null) {
            source = generated;
        }
        BufferedImage scaled = new BufferedImage(source.getWidth() * SCALE, source.getHeight() * SCALE,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.drawImage(source, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
        g.dispose();
        return scaled;
    }

    private BufferedImage loadOverride(String name, int width, int height) {
        BufferedImage loaded = null;
        try (InputStream resource = SpriteFactory.class.getResourceAsStream(RESOURCE_PATH + name)) {
            if (resource != null) {
                loaded = ImageIO.read(resource);
            }
        } catch (IOException ignored) {
            return null;
        }
        if (loaded == null) {
            Path sourcePath = Paths.get("src", "racegame", "gui", "assets", name);
            if (Files.isRegularFile(sourcePath)) {
                try (InputStream source = Files.newInputStream(sourcePath)) {
                    loaded = ImageIO.read(source);
                } catch (IOException ignored) {
                    return null;
                }
            }
        }
        if (loaded == null) {
            return null;
        }

        BufferedImage normalized = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = normalized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.drawImage(loaded, 0, 0, width, height, null);
        g.dispose();
        return normalized;
    }

    private static BufferedImage generate(String name) {
        switch (name) {
            case "grass.png":
                return grassTile();
            case "dirt.png":
                return dirtTile(false);
            case "dirt-variant.png":
                return dirtTile(true);
            case "fence.png":
                return fenceTile();
            case "tree.png":
                return treeSprite();
            case "bush.png":
                return bushSprite();
            case "flower.png":
                return flowerSprite();
            case "rock.png":
                return rockSprite();
            case "hay.png":
                return haySprite();
            case "obstacle-log.png":
                return logSprite();
            case "finish.png":
                return finishSprite();
            case "flag.png":
                return flagSprite();
            case "rain-drop.png":
                return rainSprite();
            case "wood-panel.png":
                return woodPanelTile();
            case "parchment.png":
                return parchmentTile();
            default:
                if (name.matches("car-[1-8](-running)?\\.png")) {
                    int carNumber = Integer.parseInt(name.substring(4, 5));
                    return carSprite(carNumber - 1, name.contains("running"));
                }
                return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }
    }

    private static BufferedImage grassTile() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(233);
        Color[] colors = {new Color(81, 151, 69), new Color(91, 163, 73), new Color(71, 139, 66),
                new Color(112, 174, 77)};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                image.setRGB(x, y, colors[random.nextInt(colors.length)].getRGB());
            }
        }
        pixel(image, 3, 4, new Color(188, 212, 105));
        pixel(image, 4, 4, new Color(224, 202, 106));
        pixel(image, 11, 12, new Color(228, 223, 141));
        pixel(image, 12, 12, new Color(241, 238, 186));
        return image;
    }

    private static BufferedImage dirtTile(boolean variant) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(variant ? 918 : 419);
        Color[] colors = variant
                ? new Color[]{new Color(166, 112, 65), new Color(176, 121, 71), new Color(153, 98, 56)}
                : new Color[]{new Color(181, 126, 76), new Color(190, 135, 82), new Color(166, 111, 63)};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                Color color = colors[random.nextInt(colors.length)];
                if (y < 2 || y > 13) {
                    color = new Color(119, 77, 48);
                }
                image.setRGB(x, y, color.getRGB());
            }
        }
        pixel(image, variant ? 5 : 10, 7, new Color(217, 164, 103));
        pixel(image, variant ? 6 : 11, 7, new Color(129, 83, 50));
        return image;
    }

    private static BufferedImage fenceTile() {
        BufferedImage image = new BufferedImage(16, 6, BufferedImage.TYPE_INT_ARGB);
        fill(image, new Color(95, 57, 35));
        rect(image, 1, 1, 14, 1, new Color(190, 131, 72));
        rect(image, 1, 4, 14, 1, new Color(165, 104, 57));
        rect(image, 2, 0, 2, 6, new Color(112, 68, 40));
        rect(image, 12, 0, 2, 6, new Color(112, 68, 40));
        pixel(image, 2, 1, new Color(222, 166, 97));
        pixel(image, 12, 4, new Color(220, 159, 87));
        return image;
    }

    private static BufferedImage treeSprite() {
        BufferedImage image = new BufferedImage(16, 20, BufferedImage.TYPE_INT_ARGB);
        rect(image, 7, 12, 3, 8, new Color(104, 65, 39));
        rect(image, 5, 16, 6, 2, new Color(129, 82, 45));
        int[] widths = {4, 8, 12, 14, 16, 16, 14, 10, 6};
        for (int row = 0; row < widths.length; row++) {
            int x = (16 - widths[row]) / 2;
            rect(image, x, row + 1, widths[row], 1, row < 2 ? new Color(42, 105, 51)
                    : new Color(48, 125 + (row % 2) * 10, 56));
        }
        rect(image, 4, 4, 2, 2, new Color(110, 178, 78));
        rect(image, 10, 7, 3, 2, new Color(113, 184, 82));
        rect(image, 6, 10, 2, 1, new Color(132, 192, 91));
        return image;
    }

    private static BufferedImage bushSprite() {
        BufferedImage image = new BufferedImage(16, 12, BufferedImage.TYPE_INT_ARGB);
        rect(image, 2, 6, 12, 5, new Color(38, 99, 48));
        rect(image, 4, 3, 5, 6, new Color(51, 128, 58));
        rect(image, 9, 4, 5, 5, new Color(61, 143, 63));
        rect(image, 5, 4, 2, 2, new Color(119, 181, 75));
        pixel(image, 11, 5, new Color(135, 190, 81));
        return image;
    }

    private static BufferedImage flowerSprite() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        pixel(image, 3, 5, new Color(50, 119, 48));
        pixel(image, 4, 6, new Color(50, 119, 48));
        pixel(image, 2, 3, new Color(239, 216, 92));
        pixel(image, 3, 2, new Color(255, 242, 165));
        pixel(image, 4, 2, new Color(251, 246, 202));
        pixel(image, 5, 3, new Color(238, 202, 77));
        pixel(image, 3, 4, new Color(249, 183, 77));
        pixel(image, 4, 3, new Color(180, 103, 55));
        return image;
    }

    private static BufferedImage rockSprite() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        rect(image, 1, 4, 6, 3, new Color(73, 78, 78));
        rect(image, 2, 2, 4, 3, new Color(129, 139, 135));
        rect(image, 3, 2, 2, 1, new Color(176, 185, 175));
        pixel(image, 2, 5, new Color(154, 160, 151));
        return image;
    }

    private static BufferedImage haySprite() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        rect(image, 2, 8, 12, 7, new Color(139, 89, 39));
        rect(image, 3, 6, 10, 8, new Color(222, 170, 61));
        rect(image, 4, 4, 8, 3, new Color(242, 203, 91));
        rect(image, 5, 5, 1, 9, new Color(251, 222, 126));
        rect(image, 8, 4, 1, 10, new Color(190, 130, 48));
        rect(image, 11, 6, 1, 8, new Color(250, 220, 119));
        return image;
    }

    private static BufferedImage logSprite() {
        BufferedImage image = new BufferedImage(16, 8, BufferedImage.TYPE_INT_ARGB);
        rect(image, 1, 2, 13, 5, new Color(68, 43, 30));
        rect(image, 2, 1, 11, 5, new Color(139, 82, 48));
        rect(image, 3, 2, 8, 1, new Color(177, 112, 67));
        rect(image, 5, 3, 1, 3, new Color(108, 61, 38));
        rect(image, 11, 2, 2, 3, new Color(210, 154, 91));
        return image;
    }

    private static BufferedImage finishSprite() {
        BufferedImage image = new BufferedImage(8, 24, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 24; y++) {
            for (int x = 0; x < 8; x++) {
                image.setRGB(x, y, ((x / 4 + y / 4) % 2 == 0 ? Color.WHITE : new Color(49, 42, 41)).getRGB());
            }
        }
        return image;
    }

    private static BufferedImage flagSprite() {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        rect(image, 1, 1, 1, 7, new Color(96, 59, 38));
        rect(image, 2, 1, 5, 4, new Color(217, 87, 67));
        rect(image, 2, 1, 2, 2, new Color(247, 215, 111));
        return image;
    }

    private static BufferedImage rainSprite() {
        BufferedImage image = new BufferedImage(3, 6, BufferedImage.TYPE_INT_ARGB);
        pixel(image, 1, 0, new Color(103, 176, 219));
        pixel(image, 0, 1, new Color(82, 155, 201));
        pixel(image, 1, 1, new Color(112, 190, 227));
        rect(image, 0, 2, 2, 3, new Color(61, 133, 188));
        pixel(image, 0, 4, new Color(100, 177, 218));
        return image;
    }

    private static BufferedImage woodPanelTile() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        fill(image, new Color(137, 82, 49));
        rect(image, 0, 2, 16, 1, new Color(160, 102, 62));
        rect(image, 0, 8, 16, 1, new Color(111, 65, 43));
        rect(image, 0, 13, 16, 1, new Color(156, 95, 55));
        rect(image, 3, 0, 1, 2, new Color(100, 59, 39));
        rect(image, 12, 9, 1, 4, new Color(99, 59, 39));
        return image;
    }

    private static BufferedImage parchmentTile() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(78);
        Color[] palette = {new Color(248, 236, 196), new Color(244, 228, 181), new Color(250, 240, 207)};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                image.setRGB(x, y, palette[random.nextInt(palette.length)].getRGB());
            }
        }
        return image;
    }

    private static BufferedImage carSprite(int index, boolean running) {
        Color[][] palettes = {
                {new Color(157, 50, 48), new Color(226, 85, 68), new Color(249, 151, 102)},
                {new Color(44, 90, 153), new Color(68, 139, 205), new Color(125, 194, 225)},
                {new Color(101, 57, 136), new Color(156, 91, 184), new Color(207, 151, 217)},
                {new Color(48, 105, 59), new Color(79, 159, 78), new Color(165, 202, 112)},
                {new Color(153, 102, 39), new Color(221, 165, 58), new Color(248, 211, 108)},
                {new Color(38, 116, 123), new Color(51, 171, 168), new Color(129, 219, 194)},
                {new Color(153, 69, 97), new Color(212, 105, 129), new Color(242, 166, 158)},
                {new Color(87, 91, 105), new Color(130, 144, 164), new Color(190, 201, 202)}
        };
        Color[] palette = palettes[index % palettes.length];
        BufferedImage image = new BufferedImage(16, 12, BufferedImage.TYPE_INT_ARGB);
        Color outline = new Color(48, 39, 43);
        rect(image, 1, 5, 14, 5, outline);
        rect(image, 4, 2, 8, 4, outline);
        rect(image, 5, 3, 6, 2, palette[1]);
        rect(image, 2, 6, 12, 3, palette[0]);
        rect(image, 3, 6, 5, 1, palette[2]);
        rect(image, 5, 3, 2, 2, new Color(168, 218, 228));
        rect(image, 8, 3, 2, 2, new Color(168, 218, 228));
        rect(image, 1, 8, 14, 2, palette[1]);
        rect(image, 0, 8, 2, 2, outline);
        rect(image, 14, 8, 2, 2, outline);
        int wheelOffset = running ? 1 : 0;
        rect(image, 3 + wheelOffset, 9, 3, 3, outline);
        rect(image, 10 - wheelOffset, 9, 3, 3, outline);
        pixel(image, 4 + wheelOffset, 10, new Color(207, 190, 142));
        pixel(image, 11 - wheelOffset, 10, new Color(207, 190, 142));
        pixel(image, 14, 6, new Color(255, 225, 133));
        return image;
    }

    private static void fill(BufferedImage image, Color color) {
        rect(image, 0, 0, image.getWidth(), image.getHeight(), color);
    }

    private static void rect(BufferedImage image, int x, int y, int width, int height, Color color) {
        for (int row = Math.max(0, y); row < Math.min(image.getHeight(), y + height); row++) {
            for (int column = Math.max(0, x); column < Math.min(image.getWidth(), x + width); column++) {
                image.setRGB(column, row, color.getRGB());
            }
        }
    }

    private static void pixel(BufferedImage image, int x, int y, Color color) {
        if (x >= 0 && x < image.getWidth() && y >= 0 && y < image.getHeight()) {
            image.setRGB(x, y, color.getRGB());
        }
    }
}