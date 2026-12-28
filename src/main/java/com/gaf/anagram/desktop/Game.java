package com.gaf.anagram.desktop;

import java.util.*;
import java.util.function.IntUnaryOperator;

final class Game {
    final Difficulty level;
    private final List<String> remaining;
    private final List<String> solved = new ArrayList<>();
    private String answer;

    Game(Difficulty level, List<String> pool) {
        if (pool.isEmpty()) throw new IllegalArgumentException("Empty pool");
        this.level = level;
        remaining = new ArrayList<>(pool);
    }

    String next(IntUnaryOperator chooseIndex) {
        String word = remaining.get(chooseIndex.applyAsInt(remaining.size()));
        List<String> letters = Arrays.asList(word.split(""));
        Collections.shuffle(letters);
        String clue = String.join("", letters);
        if (clue.equals(word)) clue = word.substring(1) + word.charAt(0);
        answer = word;
        return clue;
    }

    boolean guess(String input) {
        if (answer == null || !answer.equalsIgnoreCase(input.trim())) return false;
        remaining.remove(answer);
        solved.add(answer);
        answer = null;
        return true;
    }

    boolean complete() {
        return remaining.isEmpty();
    }

    List<String> solved() {
        return Collections.unmodifiableList(solved);
    }
}
