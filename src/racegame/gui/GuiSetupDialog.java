package racegame.gui;

import racegame.model.RaceConfig;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class GuiSetupDialog {
    private static final int[] DEFAULT_SPEEDS = {3, 4, 5};
    private static final int STEP_MILLIS = 100;

    private final SpriteFactory sprites;
    private final JDialog dialog = new JDialog((Frame) null, "Race setup", Dialog.ModalityType.APPLICATION_MODAL);
    private final JSpinner carsSpinner = new JSpinner(new SpinnerNumberModel(3, 3, 8, 1));
    private final JSpinner finishSpinner = new JSpinner(new SpinnerNumberModel(100, 10, 10_000, 1));
    private final JSpinner quantumSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 100, 1));
    private final JCheckBox weatherCheck = new JCheckBox("Enable dynamic weather");
    private final JCheckBox eventsCheck = new JCheckBox("Enable random events");
    private final JPanel carRows = new JPanel(new GridLayout(0, 3, 8, 5));
    private final List<CarFields> carFields = new ArrayList<>();
    private RaceConfig result;

    private GuiSetupDialog(SpriteFactory sprites) {
        this.sprites = sprites;
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(createContent());
        carsSpinner.addChangeListener(event -> updateCarRows());
        updateCarRows();
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(560, 390));
        dialog.setLocationRelativeTo(null);
    }

    static RaceConfig showDialog(SpriteFactory sprites) {
        GuiSetupDialog setup = new GuiSetupDialog(sprites);
        setup.dialog.setVisible(true);
        return setup.result;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(10, 10)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                var wood = sprites.get("wood-panel.png");
                for (int y = 0; y < getHeight(); y += wood.getHeight()) {
                    for (int x = 0; x < getWidth(); x += wood.getWidth()) {
                        g.drawImage(wood, x, y, null);
                    }
                }
                g.dispose();
            }
        };
        content.setBackground(new java.awt.Color(128, 77, 47));
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(67, 43, 35), 3),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        JPanel settings = new JPanel(new GridLayout(0, 2, 8, 8));
        settings.setOpaque(false);
        settings.add(new JLabel("Number of cars (3-8)"));
        settings.add(carsSpinner);
        settings.add(new JLabel("Finish line (10-10000)"));
        settings.add(finishSpinner);
        settings.add(new JLabel("Time quantum (1-100)"));
        settings.add(quantumSpinner);
        settings.add(weatherCheck);
        settings.add(eventsCheck);
        content.add(settings, BorderLayout.NORTH);

        JPanel carInput = new JPanel(new BorderLayout(5, 5)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                var parchment = sprites.get("parchment.png");
                for (int y = 0; y < getHeight(); y += parchment.getHeight()) {
                    for (int x = 0; x < getWidth(); x += parchment.getWidth()) {
                        g.drawImage(parchment, x, y, null);
                    }
                }
                g.dispose();
            }
        };
        carInput.setBackground(new java.awt.Color(246, 232, 191));
        carInput.setBorder(BorderFactory.createTitledBorder("Cars: unique names up to 12 characters; speed 1-50"));
        carRows.setOpaque(false);
        carInput.add(carRows, BorderLayout.NORTH);
        JScrollPane carScroll = new JScrollPane(carInput);
        carScroll.getViewport().setBackground(new java.awt.Color(246, 232, 191));
        content.add(carScroll, BorderLayout.CENTER);

        JButton startButton = new JButton("Start race");
        JButton cancelButton = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(startButton);
        content.add(buttons, BorderLayout.SOUTH);

        startButton.addActionListener(event -> accept());
        cancelButton.addActionListener(event -> dialog.dispose());
        dialog.getRootPane().setDefaultButton(startButton);
        return content;
    }

    private void updateCarRows() {
        int count = (Integer) carsSpinner.getValue();
        while (carFields.size() < count) {
            int index = carFields.size();
            carFields.add(new CarFields(index + 1, DEFAULT_SPEEDS[index % DEFAULT_SPEEDS.length]));
        }
        while (carFields.size() > count) {
            carFields.remove(carFields.size() - 1);
        }

        carRows.removeAll();
        carRows.add(new JLabel("Car name"));
        carRows.add(new JLabel("Speed"));
        carRows.add(new JLabel("Units per step"));
        for (CarFields fields : carFields) {
            carRows.add(fields.name);
            carRows.add(fields.speed);
            carRows.add(new JLabel("per step"));
        }
        carRows.revalidate();
        carRows.repaint();
    }

    private void accept() {
        List<String> names = new ArrayList<>();
        List<Integer> speeds = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();
        for (int i = 0; i < carFields.size(); i++) {
            String name = carFields.get(i).name.getText().trim();
            if (name.isEmpty()) {
                name = freeDefaultName(usedNames, i + 1);
            }
            if (name.length() > 12) {
                showError("Car names must be no longer than 12 characters.");
                return;
            }
            if (!usedNames.add(name.toLowerCase(Locale.ROOT))) {
                showError("Each car needs a unique name. Duplicate: " + name);
                return;
            }
            names.add(name);
            speeds.add((Integer) carFields.get(i).speed.getValue());
        }

        result = new RaceConfig(names, speeds, (Integer) finishSpinner.getValue(),
                (Integer) quantumSpinner.getValue(), STEP_MILLIS, weatherCheck.isSelected(), eventsCheck.isSelected());
        dialog.dispose();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(dialog, message, "Invalid race setup", JOptionPane.ERROR_MESSAGE);
    }

    private static String freeDefaultName(Set<String> usedNames, int start) {
        int number = start;
        while (usedNames.contains(("car" + number).toLowerCase(Locale.ROOT))) {
            number++;
        }
        return "Car" + number;
    }

    private static final class CarFields {
        private final JTextField name;
        private final JSpinner speed;

        private CarFields(int number, int defaultSpeed) {
            name = new JTextField("Car" + number, 12);
            speed = new JSpinner(new SpinnerNumberModel(defaultSpeed, 1, 50, 1));
        }
    }
}