package com.todosastext.app;

/** The first two pending task lines, in text order, excluding closed subtrees. */
public final class TopItems {
    private TopItems() {}

    public static String from(String note) {
        StringBuilder result = new StringBuilder();
        int count = 0;
        for (String line : Cleanup.clean(note).split("\n", -1)) {
            String content = line.trim();
            if (!content.startsWith("-") ||
                    (content.length() > 1 && !Character.isWhitespace(content.charAt(1)))) continue;
            if (result.length() > 0) result.append('\n');
            result.append(line);
            if (++count == 2) break;
        }
        return result.toString();
    }
}
