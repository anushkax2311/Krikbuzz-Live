package com.krikbuzz.ai;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Rejects model text that states something the data does not contain. A rejected line falls back to a template. */
final class Grounding {

    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private Grounding() {
    }

    /** Every number in the text must appear somewhere in the facts. */
    static boolean numbersSupported(String text, String facts) {
        return numbers(facts).containsAll(numbers(text));
    }

    /** A commentary line must not invent a wicket or a boundary. */
    static boolean ballLineSupported(String line, int batRuns, boolean wicket, String facts) {
        String lower = line.toLowerCase(Locale.ROOT);
        boolean claimsWicket = lower.matches("(?s).*\\b(out|wicket|bowled him|caught|lbw|stumped|dismiss\\w*)\\b.*");
        boolean claimsFour = lower.matches("(?s).*\\bfour\\b.*") && batRuns != 4;
        boolean claimsSix = lower.matches("(?s).*\\bsix\\b.*") && batRuns != 6;
        return (wicket || !claimsWicket) && !claimsFour && !claimsSix && numbersSupported(line, facts);
    }

    private static final Pattern MID_SENTENCE_NAME = Pattern.compile("(?<=[\\p{Ll},;] )\\p{Lu}\\p{Ll}+");

    private static final Set<String> CRICKET_WORDS = Set.of("Four", "Six", "Out", "Wicket", "Wide", "Ball", "No",
            "Bye", "Byes", "Leg", "Free", "Hit", "Caught", "Bowled", "Run", "Runs", "Dot", "Single", "Oh", "What");

    /**
     * A line may only name the players on this ball. Rejects any other squad member, and any unknown
     * capitalised word in the middle of a sentence, which is how invented names usually look.
     */
    static boolean namesSupported(String line, Collection<String> onThisBall, Collection<String> squad) {
        Set<String> allowed = new HashSet<>();
        onThisBall.forEach(name -> allowed.addAll(Arrays.asList(name.split(" "))));
        for (String name : squad) {
            for (String part : name.split(" ")) {
                if (!allowed.contains(part) && Pattern.compile("\\b" + Pattern.quote(part) + "\\b").matcher(line).find()) {
                    return false;
                }
            }
        }
        return MID_SENTENCE_NAME.matcher(line).results()
                .allMatch(m -> allowed.contains(m.group()) || CRICKET_WORDS.contains(m.group()));
    }

    private static Set<String> numbers(String text) {
        Set<String> found = new HashSet<>();
        NUMBER.matcher(text).results().forEach(m -> found.add(m.group()));
        return found;
    }
}
