package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class CleanupTest {
    @Test public void removesIndentedNotesUntilTheNextPeerLine() {
        for (String marker : new String[]{"x", "o"}) {
            String notes = "  # Heading\n\n\tIndented note\n  \nGeneral notes\n  -word";
            String input = marker + " parent\n" + notes + "\n  - child\n- next\n";
            assertEquals("\n  \nGeneral notes\n  -word\n  - child\n- next\n", Cleanup.clean(input));
        }
    }
    @Test public void removesClosedTasksAndTheirDescendants() {
        assertEquals("- keep\n  - pending\n- next",Cleanup.clean("- keep\n  x done\n    - nested\n  - pending\no cancel\n  - child\n- next"));
    }
    @Test public void preservesProseFormattingAndBlankLines() {
        String text="Shopping\n\n- milk\n\t- oat\nxylophone\nordinary words\n  notes\n";
        assertEquals(text,Cleanup.clean(text));
    }
    @Test public void blankDoesNotEndRemovedSubtree() {
        assertEquals("\n- next",Cleanup.clean("x parent\n\n  - child\n- next"));
    }
    @Test public void tabStopsMatchSpaces() {
        assertEquals("- parent\n    - keep",Cleanup.clean("- parent\n\tx done\n        - child\n    - keep"));
    }
    @Test public void emptyAndMarkerOnlyLines() {
        assertEquals("",Cleanup.clean(""));
        assertEquals("",Cleanup.clean("x\no"));
        assertEquals("- pending",Cleanup.clean("o\n  - child\n- pending"));
    }
    @Test public void onlyStandaloneLowercaseMarkersAreReserved() {
        assertEquals("X finished\nO canceled\nx-ray\none\n- x literal",Cleanup.clean("X finished\nO canceled\nx-ray\none\n- x literal"));
    }
    @Test public void removesClosedSubtaskWithoutRemovingParent() {
        assertEquals("- parent\n  - sibling",Cleanup.clean("- parent\n  x child\n    o descendant\n  - sibling"));
    }
    @Test public void idempotent() {
        String input="List\n- one\nx two\n  - child\n\n- three\n";
        assertEquals(Cleanup.clean(input),Cleanup.clean(Cleanup.clean(input)));
    }
}
