package com.todosastext.app;

final class TaskLine {
    private TaskLine() {}

    static boolean hasMarkerBoundary(CharSequence text, int afterMarker) {
        if (afterMarker == text.length()) return true;
        char next = text.charAt(afterMarker);
        return next == '[' || Character.isWhitespace(next);
    }

    /** Returns the pending-task dash on this logical line, or -1. */
    static int pendingDash(CharSequence text, int cursor) {
        int index = markerAt(text, cursor);
        return index >= 0 && text.charAt(index) == '-' ? index : -1;
    }

    private static int markerAt(CharSequence text, int cursor) {
        if (cursor < 0 || cursor > text.length()) return -1;
        int index = cursor;
        while (index > 0 && text.charAt(index - 1) != '\n') index--;
        while (index < text.length() && text.charAt(index) != '\n'
                && text.charAt(index) <= ' ') index++;
        if (index >= text.length()) return -1;
        char marker = text.charAt(index);
        return (marker == '-' || marker == 'x' || marker == 'o') && hasMarkerBoundary(text, index + 1) ? index : -1;
    }

    static String blockAt(String text, int cursor) {
        int marker = markerAt(text, cursor);
        if (marker < 0) return "";
        int lineStart = text.lastIndexOf('\n', marker - 1) + 1;
        int base = Cleanup.indentation(text.substring(lineStart, marker));
        int end = text.indexOf('\n', marker);
        if (end < 0) return text.substring(marker);
        StringBuilder block = new StringBuilder(text.substring(marker, end));
        StringBuilder blanks = new StringBuilder();
        while (end < text.length()) {
            int start = end + 1;
            end = text.indexOf('\n', start);
            if (end < 0) end = text.length();
            String line = text.substring(start, end);
            if (line.trim().isEmpty()) {
                blanks.append('\n').append(line);
                continue;
            }
            int indent = Cleanup.indentation(line);
            if (indent <= base) break;
            block.append(blanks).append('\n');
            blanks.setLength(0);
            if (base == 0) block.append(line);
            else {
                int first = 0;
                while (first < line.length() && (line.charAt(first) == ' ' || line.charAt(first) == '\t')) first++;
                for (int i = base; i < indent; i++) block.append(' ');
                block.append(line, first, line.length());
            }
        }
        return block.toString();
    }
}
