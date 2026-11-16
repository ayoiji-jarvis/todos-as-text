package com.todosastext.app;

/** Plain text in, plain text out. No reformatting or interpretation of prose. */
public final class Cleanup {
    private Cleanup() {}

    public static String clean(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder result = new StringBuilder();
        int removedIndent = -1;
        boolean first = true;
        for (String line : lines) {
            int start = 0;
            while (start < line.length() && Character.isWhitespace(line.charAt(start))) start++;
            String content = line.substring(start);
            int indent = indentation(line);
            // Blank lines survive, without ending the removed parent's subtree.
            if (!content.isEmpty()) {
                if (removedIndent >= 0 && indent > removedIndent) continue;
                removedIndent = -1;
                if (isClosed(content)) {
                    removedIndent = indent;
                    continue;
                }
            }
            if (!first) result.append('\n');
            result.append(line);
            first = false;
        }
        return result.toString();
    }

    static boolean isClosed(String line) {
        if (line.isEmpty()) return false;
        char marker = line.charAt(0);
        return (marker == 'x' || marker == 'o') &&
                (line.length() == 1 || Character.isWhitespace(line.charAt(1)));
    }

    private static int indentation(String line) {
        int width = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == ' ') width++;
            else if (c == '\t') width += 4 - width % 4;
            else break;
        }
        return width;
    }
}
