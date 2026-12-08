package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class TaskLineTest {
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
