package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class TaskLineTest {
    private static String applyMove(String text, TaskLine.Move move) {
        assertNotNull(move);
        return text.substring(0, move.start) + move.replacement + text.substring(move.end);
    }

    @Test public void swapsWholeBranchesAndKeepsCursorThroughRoundTrip() {
        String first = "-[p0] First\r\n\t- child\r\n\r\n\t  detail";
        String second = "x Second\r\n  o closed";
        String gap = "\r\n  \r\n";
        String original = first + gap + second;
        int cursor = first.indexOf("First") + 2;
        TaskLine.Move down = TaskLine.move(original, cursor, false);
        String swapped = applyMove(original, down);
        assertEquals(second + gap + first, swapped);
        assertEquals(swapped.indexOf("First") + 2, down.cursor);
        TaskLine.Move up = TaskLine.move(swapped, down.cursor, true);
        assertEquals(original, applyMove(swapped, up));
        assertEquals(cursor, up.cursor);
    }

    @Test public void movesChildWithinParentAndKeepsItsIndentation() {
        String parent = "- parent\n";
        String a = "\t- child A\n      - grandchild";
        String b = "    o child B\n        notes";
        String tail = "\n- next parent\n";
        String text = parent + a + "\n" + b + tail;
        TaskLine.Move move = TaskLine.move(text, text.indexOf("child B"), true);
        assertEquals(parent + b + "\n" + a + tail, applyMove(text, move));
        assertNull(TaskLine.move(text, text.indexOf("child A"), true));
        assertNull(TaskLine.move(text, text.indexOf("child B"), false));
    }

    @Test public void stopsAtHeadingsProseAndNoteBoundaries() {
        String text = "# heading\n- first\nnotes\n- last\n\n";
        assertNull(TaskLine.move(text, 0, false));
        assertNull(TaskLine.move(text, text.indexOf("first"), true));
        assertNull(TaskLine.move(text, text.indexOf("first"), false));
        assertNull(TaskLine.move(text, text.indexOf("last"), true));
        assertNull(TaskLine.move(text, text.indexOf("last"), false));
        assertNull(TaskLine.move(text, text.length(), true));
    }
    @Test public void copiesCursorTaskAndDescendantsUntilNextPeer() {
        String text = "- parent\n  -[p0] call\n\t- child\n\n      detail\n    o closed\n  - sibling\n- end";
        assertEquals("-[p0] call\n  - child\n\n    detail\n  o closed", TaskLine.blockAt(text, text.indexOf("call")));
        assertEquals("- end", TaskLine.blockAt(text, text.length()));
        assertEquals("", TaskLine.blockAt(text, text.indexOf("detail")));
        assertEquals("o closed", TaskLine.blockAt(text, text.indexOf("closed")));
    }
    @Test public void cursorTargetsIndentedLineIncludingItsEnd() {
        String note = "heading\n\t  -[p0] call\n- next";
        for (int pos = 8; pos <= note.indexOf("\n- next"); pos++) {
            assertEquals(note.indexOf('-'), TaskLine.pendingDash(note, pos));
        }
        assertEquals(note.lastIndexOf('-'), TaskLine.pendingDash(note, note.length()));
    }

    @Test public void skipsBlankProseClosedAndTrailingLines() {
        for (String line : new String[]{"", " ", "a - task", "-word", "x done", "o canceled", "- valid\n"}) {
            assertEquals(-1, TaskLine.pendingDash(line, line.length()));
        }
        assertEquals(-1, TaskLine.pendingDash("   \n- next", 1));
    }

    @Test public void closingCompactDirectiveAlsoClosesItsSubtree() {
        for (String marker : new String[]{"x","o"}) {
            String note = marker + "[p0] task\n  -[critical] child\n- keep";
            assertEquals("- keep", Cleanup.clean(note));
            assertEquals("", TopItems.summarize(note, 5).critical);
        }
    }
}
