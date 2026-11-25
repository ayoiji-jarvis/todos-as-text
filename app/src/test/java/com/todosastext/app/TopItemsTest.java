package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class TopItemsTest {
    @Test public void takesFirstTwoPendingLines() {
        assertEquals("- first\n- second",TopItems.from("Heading\nx finished\no canceled\n- first\n- second\n- third"));
    }
    @Test public void excludesClosedParentsChildren() {
        assertEquals("- keep\n  - subtask",TopItems.from("x parent\n  - hidden\n- keep\n  - subtask\n- later"));
    }
    @Test public void preservesIndentationAndIgnoresProse() {
        assertEquals("\t- nested\n- next",TopItems.from("-not a task\ntext\n\t- nested\n- next"));
    }
    @Test public void noTasksReturnsEmpty() { assertEquals("",TopItems.from("Heading\nx done\no canceled\n")); }
    @Test public void fewerThanTwoIsFine() { assertEquals("- only",TopItems.from("\n- only\n")); }
    @Test public void emptyNoteIsFine() { assertEquals("",TopItems.from("")); }
}
