package com.gaf.anagram.desktop;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import java.util.prefs.Preferences;

public final class WordGame extends JPanel {
    private static final String LOAD_ERROR = "Unable to load difficulty levels. Check your connection and try again.";

    interface Loader {
        Map<Difficulty, List<String>> load() throws IOException;
    }

    private final Loader loader;
    private final IntUnaryOperator chooseIndex;
    private final Consumer<String> save;
    private final ButtonGroup options = new ButtonGroup();
    private final JPanel selector = new JPanel(new GridLayout(1, 3));
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final JLabel message = new JLabel("", SwingConstants.CENTER);
    private final JLabel clue = new JLabel("", SwingConstants.CENTER);
    private final JTextField input = new JTextField();
    private final JButton start = new JButton("Start");
    private final JButton submit = new JButton("Check word");
    private final JButton retry = new JButton("Retry");
    private final JButton reset = new JButton("New game");
    private final DefaultListModel<String> history = new DefaultListModel<>();
    private final JScrollPane results = new JScrollPane(new JList<>(history));
    private Map<Difficulty, List<String>> pools;
    private Game game;

    WordGame(String saved, Consumer<String> save, Loader loader, IntUnaryOperator chooseIndex) {
        this.loader = loader;
        this.chooseIndex = chooseIndex;
        this.save = save;
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        setLayout(new BorderLayout(0, 10));
        JPanel controls = new JPanel(new GridBagLayout());
        GridBagConstraints row = new GridBagConstraints();
        row.gridwidth = GridBagConstraints.REMAINDER;
        row.weightx = 1;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.insets = new Insets(4, 0, 4, 0);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        clue.setFont(clue.getFont().deriveFont(Font.BOLD, 22f));
        input.getAccessibleContext().setAccessibleName("Your word");
        input.setHorizontalAlignment(JTextField.CENTER);
        for (Difficulty level : Difficulty.values()) {
            JRadioButton option = new JRadioButton(level.name(), level == Difficulty.normalize(saved));
            option.setActionCommand(level.name());
            option.addActionListener(event -> {
                message.setText("");
                save.accept(level.name());
            });
            options.add(option);
            selector.add(option);
        }
        start.addActionListener(event -> startGame());
        submit.addActionListener(event -> check());
        input.addActionListener(event -> check());
        reset.addActionListener(event -> setup());
        retry.addActionListener(event -> {
            if (game == null) setup();
            else generate();
        });
        for (Component component : new Component[]{title, selector, start, clue, input, submit, message, retry, reset}) {
            controls.add(component, row);
        }
        add(controls, BorderLayout.CENTER);
        results.setPreferredSize(new Dimension(300, 150));
        add(results, BorderLayout.SOUTH);
        setup();
    }

    private void setup() {
        game = null;
        pools = null;
        history.clear();
        title.setText("Choose difficulty");
        message.setText("");
        clue.setText("");
        input.setText("");
        selector.setVisible(true);
        start.setVisible(true);
        start.setEnabled(false);
        retry.setVisible(false);
        reset.setVisible(false);
        results.setVisible(false);
        showPuzzle(false);
        try {
            pools = loader.load();
        } catch (Difficulty.EmptyPoolException error) {
            pools = error.available;
        } catch (IOException | RuntimeException error) {
            message.setText(LOAD_ERROR);
            selector.setVisible(false);
            retry.setVisible(true);
            retry.requestFocusInWindow();
            return;
        }
        start.setEnabled(true);
        start.requestFocusInWindow();
    }

    private void startGame() {
        if (game != null || pools == null) return;
        Difficulty level = Difficulty.normalize(options.getSelection().getActionCommand());
        List<String> pool = pools.get(level);
        if (pool == null || pool.isEmpty()) {
            message.setText("This difficulty is currently unavailable. Choose another level.");
            return;
        }
        game = new Game(level, pool);
        selector.setVisible(false);
        start.setVisible(false);
        reset.setVisible(true);
        results.setVisible(true);
        title.setText(level + " · Unscramble the letters");
        generate();
    }

    private void showPuzzle(boolean visible) {
        clue.setVisible(visible);
        input.setVisible(visible);
        submit.setVisible(visible);
    }

    private void generate() {
        try {
            clue.setText(game.next(chooseIndex));
        } catch (RuntimeException error) {
            showPuzzle(false);
            message.setText("We couldn't generate the next word. Try again.");
            retry.setVisible(true);
            retry.requestFocusInWindow();
            return;
        }
        retry.setVisible(false);
        message.setText("");
        showPuzzle(true);
        input.requestFocusInWindow();
    }

    private void check() {
        if (!input.isVisible()) return;
        if (!game.guess(input.getText())) {
            message.setText("Try another word.");
            input.selectAll();
            input.requestFocusInWindow();
            return;
        }
        history.addElement(game.solved().get(history.size()));
        input.setText("");
        if (game.complete()) {
            showPuzzle(false);
            message.setText("All words solved!");
            reset.requestFocusInWindow();
        } else {
            generate();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Preferences settings = Preferences.userNodeForPackage(WordGame.class);
            JFrame frame = new JFrame("Anagrams");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new WordGame(settings.get("difficulty", null),
                    value -> settings.put("difficulty", value), Difficulty::load, new Random()::nextInt));
            JLabel longestMessage = new JLabel(LOAD_ERROR);
            frame.setMinimumSize(new Dimension(Math.max(540, longestMessage.getPreferredSize().width + 60), 480));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
