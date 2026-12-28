package com.gaf.anagram.desktop;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

enum Difficulty {
    Easy, Medium, Hard;

    static final Difficulty DEFAULT = Easy;

    static Difficulty normalize(String value) {
        for (Difficulty level : values()) {
            if (level.name().equals(value)) return level;
        }
        return DEFAULT;
    }

    static Map<Difficulty, List<String>> load() throws IOException {
        Properties data = new Properties();
        try (InputStream stream = Difficulty.class.getResourceAsStream("/difficulties.properties")) {
            if (stream == null) throw new IOException("Missing difficulty configuration");
            data.load(stream);
        }
        return parse(data);
    }

    // A partial catalog can support recovery, but is never a valid three-level configuration.
    static final class EmptyPoolException extends IllegalArgumentException {
        final Map<Difficulty, List<String>> available;

        EmptyPoolException(Map<Difficulty, List<String>> available) {
            super("Empty difficulty pool");
            this.available = Collections.unmodifiableMap(available);
        }
    }

    static Map<Difficulty, List<String>> parse(Properties data) {
        Map<Difficulty, List<String>> pools = new EnumMap<>(Difficulty.class);
        int minimum = 1;
        for (Difficulty level : values()) {
            String raw = data.getProperty(level.name());
            if (raw == null) throw new IllegalArgumentException("Missing " + level);
            List<String> words = new ArrayList<>();
            if (raw.trim().isEmpty()) {
                // Reserve a count for the missing level so a replacement can fit.
                minimum++;
                continue;
            }
            for (String token : raw.split(",", -1)) {
                String word = token.trim();
                if (!word.matches("[A-Z]{2,}") || words.contains(word)
                        || word.chars().distinct().count() < 2) {
                    throw new IllegalArgumentException("Invalid word in " + level);
                }
                words.add(word);
            }
            if (words.size() < minimum) throw new IllegalArgumentException("Unordered pools");
            minimum = words.size() + 1;
            pools.put(level, Collections.unmodifiableList(words));
        }
        if (pools.size() != values().length) throw new EmptyPoolException(pools);
        return Collections.unmodifiableMap(pools);
    }
}
