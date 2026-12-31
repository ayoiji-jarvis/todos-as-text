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

    static final class Move {
        final int start, end, cursor;
        final String replacement;

        Move(int start, int end, String replacement, int cursor) {
            this.start = start;
            this.end = end;
            this.replacement = replacement;
            this.cursor = cursor;
        }
    }

    static Move move(String text, int cursor, boolean up) {
        int marker = markerAt(text, cursor);
        if (marker < 0) return null;
        String[] lines = text.split("\n", -1);
        int[] starts = new int[lines.length];
        int selected = 0;
        for (int i = 1; i < lines.length; i++) {
            starts[i] = starts[i - 1] + lines[i - 1].length() + 1;
            if (starts[i] <= marker) selected = i;
        }
        int indent = Cleanup.indentation(lines[selected]);
        int step = up ? -1 : 1;
        int peer = selected + step;
        while (peer >= 0 && peer < lines.length) {
            String line = lines[peer];
            if (!line.trim().isEmpty() && Cleanup.indentation(line) <= indent) break;
            peer += step;
        }
        if (peer < 0 || peer >= lines.length || Cleanup.indentation(lines[peer]) != indent
                || markerAt(lines[peer], 0) < 0) return null;

        int first = Math.min(selected, peer);
        int second = Math.max(selected, peer);
        int firstEnd = branchEnd(lines, starts, first, indent);
        int secondEnd = branchEnd(lines, starts, second, indent);
        String before = text.substring(starts[first], firstEnd);
        String between = text.substring(firstEnd, starts[second]);
        String after = text.substring(starts[second], secondEnd);
        int newStart = up ? starts[first] : starts[first] + after.length() + between.length();
        int withinLine = Math.min(cursor - starts[selected], contentLength(lines, selected));
        return new Move(starts[first], secondEnd, after + between + before, newStart + withinLine);
    }

    private static int branchEnd(String[] lines, int[] starts, int root, int indent) {
        int last = root;
        for (int i = root + 1; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) continue;
            if (Cleanup.indentation(lines[i]) <= indent) break;
            last = i;
        }
        return starts[last] + contentLength(lines, last);
    }

    private static int contentLength(String[] lines, int i) {
        // Keep the separator between sibling blocks intact for CRLF notes as well as LF.
        return lines[i].length() - (i < lines.length - 1 && lines[i].endsWith("\r") ? 1 : 0);
    }
}
