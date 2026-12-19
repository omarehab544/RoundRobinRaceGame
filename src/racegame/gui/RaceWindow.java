package racegame.gui;

import racegame.model.CarStatus;
import racegame.model.RaceConfig;
import racegame.model.RaceState;
import racegame.model.Weather;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.PrintStream;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public final class RaceWindow {
    private final RaceState race;
    private final Runnable shutdownAction;
    private final SpriteFactory sprites = new SpriteFactory();
    private final JFrame frame = new JFrame("CSE233 Round-Robin Racing Game");
    private final JLabel raceStatus = new JLabel("Waiting for the first race snapshot");
    private final JTextPane eventLog = new JTextPane();
    private final BlockingQueue<String> logLines = new LinkedBlockingQueue<>();
    private final TrackPanel trackPanel;
    private final SchedulerPanel schedulerPanel;
    private final Timer snapshotTimer;
    private final Timer animationTimer;
    private volatile boolean closeRequested;
    private volatile boolean logForwarderRunning;
    private volatile Thread closeThread;
    private Thread logThread;
    private boolean snapshotUpdatePending;
    private PrintStream originalOut;
    private GuiLogPrintStream outputTee;

    public RaceWindow(RaceState race, int carCount, Runnable shutdownAction) {
        this.race = race;
        this.shutdownAction = shutdownAction;
        trackPanel = new TrackPanel(carCount, sprites);
        schedulerPanel = new SchedulerPanel(carCount, sprites);

        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1080, 690));
        frame.setSize(1280, 820);
        frame.setLocationRelativeTo(null);
        frame.setContentPane(createContent());
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                requestClose();
            }
        });

        snapshotTimer = new Timer(75, event -> pollSnapshot());
        animationTimer = new Timer(33, event -> trackPanel.advanceFrame());
    }

    public static RaceConfig showSetupDialog() {
        return GuiSetupDialog.showDialog(new SpriteFactory());
    }

    public void showWindow() {
        frame.setVisible(true);
        snapshotTimer.start();
        animationTimer.start();
    }

    public boolean isCloseRequested() {
        return closeRequested;
    }

    public void installConsoleTee() {
        if (outputTee != null) {
            return;
        }
        originalOut = System.out;
        logForwarderRunning = true;
        logThread = new Thread(this::forwardLogLines, "Race-GUI-Log");
        logThread.setDaemon(true);
        logThread.start();
        outputTee = new GuiLogPrintStream(originalOut, logLines::offer);
        System.setOut(outputTee);
    }

    public void restoreConsoleOutput() {
        if (originalOut == null) {
            return;
        }
        System.setOut(originalOut);
        outputTee.flush();
        logForwarderRunning = false;
        logThread.interrupt();
        try {
            logThread.join();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        originalOut = null;
        outputTee = null;
    }

    public void joinCloseHandler() throws InterruptedException {
        Thread thread = closeThread;
        if (thread != null) {
            thread.join();
        }
    }

    public void showResultsDialog(RaceSnapshot snapshot) {
        snapshotTimer.stop();
        animationTimer.stop();
        if (closeRequested) {
            frame.dispose();
            return;
        }

        JDialog dialog = new JDialog(frame, "Race results", true);
        WoodPanel content = new WoodPanel(sprites, new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(62, 39, 30), 3),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        RaceSnapshot.CarSnapshot winner = snapshot.finishOrder.isEmpty() ? null : snapshot.finishOrder.get(0);
        JLabel winnerLabel = new JLabel(winner == null ? "No car reached the finish line."
                : "Winner: " + winner.name + "  (" + winner.turnsUsed + " turn(s))");
        winnerLabel.setForeground(new Color(58, 89, 39));
        winnerLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 18));
        content.add(winnerLabel, BorderLayout.NORTH);

        DefaultTableModel tableModel = new DefaultTableModel(
                new Object[]{"Place", "Car", "Final position", "Turns used"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (RaceSnapshot.CarSnapshot car : snapshot.finishOrder) {
            tableModel.addRow(new Object[]{placeText(car.finishPlace), car.name,
                    Math.min(car.position, snapshot.finishLine), car.turnsUsed});
        }
        for (RaceSnapshot.CarSnapshot car : snapshot.cars) {
            if (car.status != CarStatus.FINISHED) {
                tableModel.addRow(new Object[]{"—", car.name, Math.min(car.position, snapshot.finishLine), car.turnsUsed});
            }
        }
        JTable table = new JTable(tableModel);
        table.setBackground(new Color(248, 236, 199));
        table.setForeground(new Color(65, 47, 35));
        table.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        table.setFillsViewportHeight(true);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(new Color(248, 236, 199));
        content.add(tableScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setOpaque(false);
        JLabel capNote = new JLabel("Positions are capped at the finish line; overshoot is from the final step.");
        capNote.setForeground(new Color(248, 236, 199));
        footer.add(capNote, BorderLayout.CENTER);
        JButton closeButton = new JButton("Close");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        buttons.add(closeButton);
        footer.add(buttons, BorderLayout.SOUTH);
        content.add(footer, BorderLayout.SOUTH);
        closeButton.addActionListener(event -> dialog.dispose());

        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(content);
        dialog.setMinimumSize(new Dimension(580, 380));
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        frame.dispose();
    }

    private JPanel createContent() {
        WoodPanel content = new WoodPanel(sprites, new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        raceStatus.setForeground(new Color(248, 236, 199));
        raceStatus.setFont(new Font(Font.MONOSPACED, Font.BOLD, 15));
        content.add(raceStatus, BorderLayout.NORTH);

        JScrollPane trackScroll = new JScrollPane(trackPanel);
        trackScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(69, 45, 33), 2), "Meadow race track"));
        JScrollPane schedulerScroll = new JScrollPane(schedulerPanel);
        schedulerScroll.setPreferredSize(new Dimension(270, 460));
        schedulerScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(69, 45, 33), 2), "Course control"));
        JPanel raceArea = new JPanel(new BorderLayout(8, 0));
        raceArea.setOpaque(false);
        raceArea.add(trackScroll, BorderLayout.CENTER);
        raceArea.add(schedulerScroll, BorderLayout.EAST);
        content.add(raceArea, BorderLayout.CENTER);

        eventLog.setEditable(false);
        eventLog.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        eventLog.setBackground(new Color(248, 236, 199));
        eventLog.setForeground(new Color(62, 46, 34));
        eventLog.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane logScroll = new JScrollPane(eventLog);
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(69, 45, 33), 2), "Weather and event log"));
        logScroll.setPreferredSize(new Dimension(850, 150));
        content.add(logScroll, BorderLayout.SOUTH);
        return content;
    }

    private void pollSnapshot() {
        if (snapshotUpdatePending || closeRequested) {
            return;
        }
        RaceSnapshot snapshot = RaceSnapshot.tryCapture(race);
        if (snapshot == null) {
            return;
        }
        snapshotUpdatePending = true;
        SwingUtilities.invokeLater(() -> {
            snapshotUpdatePending = false;
            if (!closeRequested) {
                trackPanel.setSnapshot(snapshot);
                schedulerPanel.setSnapshot(snapshot);
                String weather = snapshot.weatherEnabled ? "   Weather: " + displayWeather(snapshot.weather) : "";
                raceStatus.setText("Cycle " + snapshot.cycle + "    Finished: " + snapshot.finishedCount
                        + "/" + snapshot.cars.size() + weather);
            }
        });
    }

    private void requestClose() {
        if (closeRequested) {
            return;
        }
        closeRequested = true;
        snapshotTimer.stop();
        animationTimer.stop();
        frame.dispose();
        closeThread = new Thread(shutdownAction, "Race-GUI-Shutdown");
        closeThread.start();
    }

    private void forwardLogLines() {
        while (logForwarderRunning || !logLines.isEmpty()) {
            try {
                String line = logLines.take();
                String plain = stripAnsi(line);
                if (isRaceLog(plain)) {
                    SwingUtilities.invokeLater(() -> appendEventLine(plain));
                }
            } catch (InterruptedException interrupted) {
                if (!logForwarderRunning) {
                    break;
                }
            }
        }
        String line;
        while ((line = logLines.poll()) != null) {
            String plain = stripAnsi(line);
            if (isRaceLog(plain)) {
                SwingUtilities.invokeLater(() -> appendEventLine(plain));
            }
        }
    }

    private void appendEventLine(String line) {
        StyledDocument document = eventLog.getStyledDocument();
        SimpleAttributeSet style = new SimpleAttributeSet();
        if (line.startsWith("[WEATHER]") || line.startsWith("[CAR]")) {
            StyleConstants.setForeground(style, new Color(50, 105, 166));
        } else if (line.startsWith("[EVENT]")) {
            StyleConstants.setForeground(style, new Color(176, 88, 30));
            String obstacleText = " hit an obstacle and loses its turn";
            int obstacleAt = line.indexOf(obstacleText);
            if (obstacleAt >= 0 && line.startsWith("[EVENT] ")) {
                trackPanel.showObstacle(line.substring("[EVENT] ".length(), obstacleAt));
            }
        } else {
            StyleConstants.setForeground(style, new Color(55, 127, 59));
            StyleConstants.setBold(style, true);
        }
        try {
            document.insertString(document.getLength(), line + System.lineSeparator(), style);
        } catch (javax.swing.text.BadLocationException ignored) {
            return;
        }
        eventLog.setCaretPosition(document.getLength());
    }

    private static boolean isRaceLog(String line) {
        return line.startsWith("[WEATHER]") || line.startsWith("[EVENT]") || line.startsWith("[CAR]")
                || line.startsWith(">>> WINNER");
    }

    private static String displayWeather(Weather weather) {
        String name = weather.name().toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static String placeText(int place) {
        if (place == 1) return "1st";
        if (place == 2) return "2nd";
        if (place == 3) return "3rd";
        return place + "th";
    }

    private static String stripAnsi(String line) {
        return line.replaceAll("\\u001B\\[[;\\d]*m", "");
    }

    private static final class WoodPanel extends JPanel {
        private final SpriteFactory sprites;

        private WoodPanel(SpriteFactory sprites, java.awt.LayoutManager layout) {
            super(layout);
            this.sprites = sprites;
            setOpaque(true);
            setBackground(new Color(128, 77, 47));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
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
    }
}