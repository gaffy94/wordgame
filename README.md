# wordgame
Fun Word Game with References to Popular Terms You need to know about during this Corona Virus Epidemic

## Desktop anagrams

Run the offline Swing game from the repository root with a JDK (Java 8 or later).

```sh
mkdir -p target/desktop
javac -d target/desktop src/main/java/com/gaf/anagram/desktop/*.java
java -cp target/desktop:src/main/resources com.gaf.anagram.desktop.WordGame
```

On Windows use `;` between classpath entries. The desktop game runs independently of the Spring service and does not update server scores.

Choose Easy (3 words), Medium (5), or Hard (7) and press Start. Use Tab to move between controls, arrow keys to change difficulty, and Space to activate a button. Type the unscrambled word and press Enter. New game clears progress and returns to the selector. Java Preferences remembers the last selection on this device. The initial default is Easy.

Edit `src/main/resources/difficulties.properties` to change the pools. Each entry lists distinct uppercase words separated by commas. A complete configuration requires 0 < Easy < Medium < Hard by distinct word count. An empty entry makes the configuration incomplete. The client can still offer the other levels if their counts leave room for the missing level.
