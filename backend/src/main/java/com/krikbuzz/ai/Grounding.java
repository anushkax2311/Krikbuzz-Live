package com.krikbuzz.ai;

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

    private static Set<String> numbers(String text) {
        Set<String> found = new HashSet<>();
        NUMBER.matcher(text).results().forEach(m -> found.add(m.group()));
        return found;
    }
}
