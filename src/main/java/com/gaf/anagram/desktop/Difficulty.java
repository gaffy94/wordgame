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

    static Map<Difficulty, List<String>> parse(Properties data) {
        Map<Difficulty, List<String>> pools = new EnumMap<>(Difficulty.class);
        int previous = 0;
        for (Difficulty level : values()) {
            String raw = data.getProperty(level.name());
            if (raw == null) throw new IllegalArgumentException("Missing " + level);
            List<String> words = new ArrayList<>();
            // Empty levels are unavailable. Keep the remaining playable levels ordered.
            if (!raw.trim().isEmpty()) {
                for (String token : raw.split(",", -1)) {
                    String word = token.trim();
                    if (!word.matches("[A-Z]{2,}") || words.contains(word)
                            || word.chars().distinct().count() < 2) {
                        throw new IllegalArgumentException("Invalid word in " + level);
                    }
                    words.add(word);
                }
                if (words.size() <= previous) throw new IllegalArgumentException("Unordered pools");
                previous = words.size();
            }
            pools.put(level, Collections.unmodifiableList(words));
        }
        return Collections.unmodifiableMap(pools);
    }
}
