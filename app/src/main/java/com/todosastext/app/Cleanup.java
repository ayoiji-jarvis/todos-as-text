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
            boolean closed = isClosed(content);
            // Only task lines participate in the indentation hierarchy.
            if (closed || TaskLine.isPendingAt(content, 0)) {
                int indent = indentation(line);
                if (removedIndent >= 0 && indent > removedIndent) continue;
                removedIndent = -1;
                if (closed) {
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
                TaskLine.hasMarkerBoundary(line, 1);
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
