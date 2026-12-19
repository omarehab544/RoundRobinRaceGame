package racegame.gui;

import racegame.model.CarStatus;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;

final class SchedulerPanel extends JPanel {
    private final int carCount;
    private final SpriteFactory sprites;
    private final JLabel cycle;
    private final JLabel quantum;
    private final JLabel finished;
    private final JLabel active;
    private final JPanel queue = new JPanel(new GridLayout(0, 1, 4, 4));

    SchedulerPanel(int carCount, SpriteFactory sprites) {
        super(new BorderLayout(6, 8));
        this.carCount = carCount;
        this.sprites = sprites;
        cycle = parchmentLabel("Cycle 0");
        quantum = parchmentLabel("Time quantum: —");
        finished = parchmentLabel("Finished: 0/0");
        active = parchmentLabel("Active turn: —");
        setOpaque(false);
        setPreferredSize(new Dimension(258, 480));

        JPanel summary = new JPanel(new GridLayout(0, 1, 4, 5));
        summary.setOpaque(false);
        summary.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        cycle.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
        active.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
        summary.add(cycle);
        summary.add(quantum);
        summary.add(finished);
        summary.add(active);
        add(summary, BorderLayout.NORTH);

        queue.setOpaque(false);
        queue.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(78, 47, 33), 2),
                "Round-Robin turn order"));
        add(queue, BorderLayout.CENTER);
    }

    void setSnapshot(RaceSnapshot snapshot) {
        cycle.setText("Cycle " + snapshot.cycle);
        quantum.setText("Quantum: " + snapshot.quantum + " step(s)");
        finished.setText("Finished: " + snapshot.finishedCount + "/" + carCount);
        RaceSnapshot.CarSnapshot activeCar = snapshot.currentTurn >= 0
                ? snapshot.cars.get(snapshot.currentTurn) : null;
        active.setText(activeCar == null ? "Active turn: —" : "Active: " + activeCar.name);

        queue.removeAll();
        int first = snapshot.currentTurn >= 0 ? snapshot.currentTurn : 0;
        for (int offset = 0; offset < snapshot.cars.size(); offset++) {
            RaceSnapshot.CarSnapshot car = snapshot.cars.get((first + offset) % snapshot.cars.size());
            JLabel row = new JLabel(queueText(car, car.id == snapshot.currentTurn));
            row.setOpaque(true);
            row.setFont(new Font(Font.MONOSPACED, Font.BOLD, 13));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(126, 87, 52)),
                    BorderFactory.createEmptyBorder(7, 7, 7, 7)));
            if (car.status == CarStatus.FINISHED) {
                row.setForeground(new Color(113, 107, 92));
                row.setBackground(new Color(231, 220, 187));
            } else if (car.id == snapshot.currentTurn) {
                row.setForeground(new Color(43, 76, 43));
                row.setBackground(new Color(203, 229, 144));
            } else if (car.status == CarStatus.BLOCKED) {
                row.setForeground(new Color(118, 47, 35));
                row.setBackground(new Color(247, 203, 163));
            } else {
                row.setForeground(new Color(67, 48, 35));
                row.setBackground(new Color(248, 236, 199));
            }
            queue.add(row);
        }
        queue.revalidate();
        queue.repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        var tile = sprites.get("wood-panel.png");
        for (int y = 0; y < getHeight(); y += tile.getHeight()) {
            for (int x = 0; x < getWidth(); x += tile.getWidth()) {
                g.drawImage(tile, x, y, null);
            }
        }
        g.setColor(new Color(61, 39, 31));
        g.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
        g.dispose();
    }

    private JLabel parchmentLabel(String text) {
        return new JLabel(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                var tile = sprites.get("parchment.png");
                for (int y = 0; y < getHeight(); y += tile.getHeight()) {
                    for (int x = 0; x < getWidth(); x += tile.getWidth()) {
                        g.drawImage(tile, x, y, null);
                    }
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
    }

    private static String queueText(RaceSnapshot.CarSnapshot car, boolean active) {
        String name = escapeHtml(car.name);
        if (car.status == CarStatus.FINISHED) {
            return "<html><strike>" + name + "</strike> &nbsp; " + place(car.finishPlace) + "</html>";
        }
        if (car.status == CarStatus.BLOCKED) {
            return name + "   [BLOCKED]";
        }
        return active ? "▶  " + name + "   [ACTIVE]" : name;
    }

    private static String place(int value) {
        if (value == 1) return "1st";
        if (value == 2) return "2nd";
        if (value == 3) return "3rd";
        return value + "th";
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}