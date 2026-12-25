package com.krikbuzz.ai;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Finds which squad player a question is about: by full name, or by a first or last name only one player has. */
final class PlayerMatcher {

    private PlayerMatcher() {
    }

    static Optional<String> find(String question, Collection<String> squad) {
        String q = question.toLowerCase(Locale.ROOT);
        for (String name : squad) {
            if (hasWord(q, name)) {
                return Optional.of(name);
            }
        }
        List<String> partial = squad.stream()
                .filter(name -> List.of(name.split(" ")).stream().anyMatch(part -> hasWord(q, part)))
                .toList();
        // Two players sharing a name is ambiguous, so neither is guessed.
        return partial.size() == 1 ? Optional.of(partial.getFirst()) : Optional.empty();
    }

    private static boolean hasWord(String lowerText, String word) {
        return Pattern.compile("\\b" + Pattern.quote(word.toLowerCase(Locale.ROOT)) + "\\b")
                .matcher(lowerText).find();
    }
}
