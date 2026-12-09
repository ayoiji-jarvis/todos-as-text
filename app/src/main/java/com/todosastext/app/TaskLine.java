package com.todosastext.app;

final class TaskLine {
    private TaskLine() {}

    static boolean hasMarkerBoundary(CharSequence text, int afterMarker) {
        if (afterMarker == text.length()) return true;
        char next = text.charAt(afterMarker);
        return next == '[' || Character.isWhitespace(next);
    }

    static boolean isPendingAt(CharSequence text, int index) {
        return index < text.length() && text.charAt(index) == '-' && hasMarkerBoundary(text, index + 1);
    }

    /** Returns the pending-task dash on this logical line, or -1. */
    static int pendingDash(CharSequence text, int cursor) {
        if (cursor < 0 || cursor > text.length()) return -1;
        int index = cursor;
        while (index > 0 && text.charAt(index - 1) != '\n') index--;
        while (index < text.length() && text.charAt(index) != '\n'
                && text.charAt(index) <= ' ') index++;
        return isPendingAt(text, index) ? index : -1;
    }
}
