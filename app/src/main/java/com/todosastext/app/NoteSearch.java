package com.todosastext.app;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Literal search terms are ANDed within a single version of a note. */
final class NoteSearch {
    private static final String WORD = "[\\p{L}\\p{M}\\p{N}_]";
    private static final Pattern TOKEN = Pattern.compile("\"([^\"]*)(?:\"|$)|(" + WORD + "+)");
    private static final int CONTEXT = 30;
    private final List<Pattern> terms = new ArrayList<>();

    NoteSearch(String query) {
        Matcher tokens = TOKEN.matcher(query);
        while (tokens.find()) {
            String phrase = tokens.group(1);
            if (phrase != null && phrase.trim().isEmpty()) continue;
            String literal = phrase == null
                    ? "(?<!" + WORD + ")" + Pattern.quote(tokens.group(2)) + "(?!" + WORD + ")"
                    : Pattern.quote(phrase);
            terms.add(Pattern.compile(literal, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
        }
    }

    boolean isEmpty() { return terms.isEmpty(); }

    // Show the first occurrence of each term. Merge overlapping context windows.
    String preview(String body) {
        if (isEmpty()) return null;
        List<int[]> windows = new ArrayList<>();
        for (Pattern term : terms) {
            Matcher match = term.matcher(body);
            if (!match.find()) return null;
            int start = match.start(), end = match.end();
            for (int i = 0; i < CONTEXT && start > 0; i++) start = body.offsetByCodePoints(start, -1);
            for (int i = 0; i < CONTEXT && end < body.length(); i++) end = body.offsetByCodePoints(end, 1);
            windows.add(new int[]{start, end});
        }
        windows.sort(Comparator.comparingInt(window -> window[0]));
        StringBuilder result = new StringBuilder();
        int previousEnd = -1;
        for (int[] window : windows) {
            if (window[1] <= previousEnd) continue;
            if (window[0] > Math.max(0, previousEnd)) result.append("…");
            result.append(body, Math.max(window[0], previousEnd), window[1]);
            previousEnd = window[1];
        }
        if (previousEnd < body.length()) result.append("…");
        return result.toString();
    }
}
