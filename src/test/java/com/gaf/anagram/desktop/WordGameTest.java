package com.gaf.anagram.desktop;

import org.junit.jupiter.api.Test;

import javax.accessibility.AccessibleState;
import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class WordGameTest {
    private WordGame panel;
    private final AtomicReference<String> saved = new AtomicReference<>();

    private Stream<Component> visible(Container parent) {
        return Arrays.stream(parent.getComponents()).filter(Component::isVisible)
                .flatMap(child -> child instanceof Container
                        ? Stream.concat(Stream.of(child), visible((Container) child)) : Stream.of(child));
    }

    private <T> T find(Class<T> type) {
        return visible(panel).filter(type::isInstance).map(type::cast).findFirst().get();
    }

    private AbstractButton button(String name) {
        return visible(panel).filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                .filter(b -> name.equals(b.getText())).findFirst().get();
    }

    private void click(String name) {
        button(name).doClick(0);
    }

    private void expect(String message) {
        assertTrue(visible(panel).filter(JLabel.class::isInstance).map(JLabel.class::cast)
                .anyMatch(label -> message.equals(label.getText())), message);
    }

    private void guess(String word) {
        JTextField field = find(JTextField.class);
        field.setText(word);
        field.postActionEvent();
    }

    @Test
    void configuredPoolsAndValidation() throws IOException {
        Map<Difficulty, List<String>> pools = Difficulty.load();
        assertEquals(Arrays.asList(3, 5, 7), Arrays.stream(Difficulty.values())
                .map(level -> pools.get(level).size()).collect(Collectors.toList()));
        for (Difficulty level : Difficulty.values()) {
            Game game = new Game(level, pools.get(level));
            for (String word : pools.get(level)) {
                String clue = game.next(size -> 0);
                assertNotEquals(word, clue);
                assertArrayEquals(word.chars().sorted().toArray(), clue.chars().sorted().toArray());
                assertTrue(game.guess(word));
            }
            assertTrue(game.complete());
            assertEquals(pools.get(level), game.solved());
        }
        Properties data = new Properties();
        data.setProperty("Easy", "MASK");
        data.setProperty("Hard", "SOAP,CARE,CLEAN");
        assertThrows(IllegalArgumentException.class, () -> Difficulty.parse(data));
        for (String bad : Arrays.asList("SOAP", "SOAP,SOAP", "SOAP,", "SOAP,123", "SOAP,CARE,MASK")) {
            data.setProperty("Medium", bad);
            assertThrows(IllegalArgumentException.class, () -> Difficulty.parse(data));
        }
    }

    @Test
    void invalidPreferencesAndAccessibleSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String invalid : Arrays.asList(null, "", "easy", "Other", " Hard ")) {
                panel = new WordGame(invalid, saved::set, Difficulty::load, size -> 0);
                assertTrue(button("Easy").isSelected());
                click("Start");
                expect("Easy · Unscramble the letters");
            }
            panel = new WordGame(null, saved::set, Difficulty::load, size -> 0);
            assertEquals(3, visible(panel).filter(JRadioButton.class::isInstance).count());
            for (String name : Arrays.asList("Easy", "Medium", "Hard")) {
                AbstractButton option = button(name);
                assertTrue(option.isFocusable());
                assertEquals(name, option.getAccessibleContext().getAccessibleName());
                assertNotNull(option.getInputMap().get(KeyStroke.getKeyStroke("SPACE")));
                click(name);
                assertTrue(option.getAccessibleContext().getAccessibleStateSet().contains(AccessibleState.CHECKED));
                assertEquals(name, saved.get());
            }
            panel = new WordGame(saved.get(), saved::set, Difficulty::load, size -> 0);
            assertTrue(button("Hard").isSelected());
        });
    }

    @Test
    void finalChoiceStartsOnceAndNewGamesClearProgress() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger calls = new AtomicInteger();
            panel = new WordGame(null, saved::set, Difficulty::load, size -> {
                calls.incrementAndGet();
                return 0;
            });
            AbstractButton start = button("Start");
            click("Hard");
            click("Medium");
            start.doClick(0);
            start.doClick(0);
            assertEquals(1, calls.get());
            expect("Medium · Unscramble the letters");
            guess("HEALTH");
            assertEquals(1, find(JList.class).getModel().getSize());
            click("New game");
            click("Easy");
            click("Start");
            assertEquals(0, find(JList.class).getModel().getSize());
            guess("HEALTH");
            expect("Try another word.");
            for (String word : Arrays.asList("MASK", "SOAP", "CARE")) guess(word);
            expect("All words solved!");
            click("New game");
            click("Hard");
            click("Start");
            assertEquals(0, find(JList.class).getModel().getSize());
            guess("VACCINE");
            assertEquals("VACCINE", find(JList.class).getModel().getElementAt(0));
        });
    }

    @Test
    void emptyPoolsCannotPassOrderingValidation() {
        Properties data = new Properties();
        data.setProperty("Easy", "SOAP");
        data.setProperty("Medium", "");
        data.setProperty("Hard", "CARE,CLEAN");
        assertThrows(IllegalArgumentException.class, () -> Difficulty.parse(data));

        for (Difficulty missing : Difficulty.values()) {
            data.setProperty("Easy", "SOAP");
            data.setProperty("Medium", "MASK,CARE");
            data.setProperty("Hard", "FEVER,CLEAN,VIRUS");
            data.setProperty(missing.name(), " ");
            Difficulty.EmptyPoolException error = assertThrows(Difficulty.EmptyPoolException.class,
                    () -> Difficulty.parse(data));
            assertFalse(error.available.containsKey(missing));
            assertEquals(2, error.available.size());
        }
    }

    @Test
    void loadRetryAndUnavailablePool() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger loads = new AtomicInteger();
            panel = new WordGame("Medium", saved::set, () -> {
                if (loads.incrementAndGet() == 1) throw new IOException();
                Properties data = new Properties();
                data.setProperty("Easy", "SOAP");
                data.setProperty("Medium", "");
                data.setProperty("Hard", "CARE,CLEAN,VIRUS");
                return Difficulty.parse(data);
            }, size -> 0);
            expect("Unable to load difficulty levels. Check your connection and try again.");
            assertFalse(button("Start").isEnabled());
            click("Retry");
            assertEquals(2, loads.get());
            click("Start");
            expect("This difficulty is currently unavailable. Choose another level.");
            click("Easy");
            click("Start");
            guess("SOAP");
            expect("All words solved!");
        });
    }

    @Test
    void generationRetryPreservesGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger calls = new AtomicInteger();
            panel = new WordGame("Hard", saved::set, Difficulty::load,
                    size -> calls.incrementAndGet() == 2 ? -1 : 0);
            click("Start");
            guess("VACCINE");
            expect("We couldn't generate the next word. Try again.");
            assertFalse(visible(panel).anyMatch(JTextField.class::isInstance));
            click("Retry");
            expect("Hard · Unscramble the letters");
            guess("IMMUNITY");
            assertEquals(2, find(JList.class).getModel().getSize());
        });
    }
}
