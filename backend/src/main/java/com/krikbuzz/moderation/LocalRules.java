package com.krikbuzz.moderation;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Cheap checks that run before the AI, and alone when the AI is unavailable. */
final class LocalRules {

    private static final Pattern LINK = Pattern.compile("(?i)(https?://|www\\.|\\b[a-z0-9-]+\\.(com|net|org|io|in|xyz)\\b)");
    private static final Pattern FLOOD = Pattern.compile("(.)\\1{14,}");

    private final List<Pattern> banned;

    LocalRules(Collection<String> words) {
        this.banned = words.stream()
                .map(String::trim)
                .filter(w -> !w.isEmpty() && !w.startsWith("#"))
                // Whole words only, so "Scunthorpe" is not punished. Stretched letters still match.
                .map(w -> Pattern.compile("(?<![a-z])" + stretched(w) + "(?![a-z])"))
                .toList();
    }

    Optional<String> violation(String text) {
        if (LINK.matcher(text).find()) {
            return Optional.of("Links are not allowed");
        }
        if (FLOOD.matcher(text).find()) {
            return Optional.of("Repeated characters look like spam");
        }
        String plain = normalise(text);
        return banned.stream().anyMatch(p -> p.matcher(plain).find())
                ? Optional.of("Abusive language is not allowed")
                : Optional.empty();
    }

    /** "idiot" also matches "idiiiot". */
    private static String stretched(String word) {
        var regex = new StringBuilder();
        word.chars().forEach(c -> regex.append(c == ' ' ? "\\s+" : Pattern.quote(String.valueOf((char) c)) + "+"));
        return regex.toString();
    }

    private static String normalise(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace('0', 'o').replace('1', 'i').replace('3', 'e')
                .replace('4', 'a').replace('5', 's').replace('@', 'a').replace('$', 's');
    }
}
