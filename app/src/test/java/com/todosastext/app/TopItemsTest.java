package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class TopItemsTest {
    @Test public void countsAllActiveTasksRegardlessOfPreviewLimit() {
        assertEquals(3, TopItems.summarize("# Header\n- one\n  - sub\no cancel\n  - skip\nx done\n-[p0] two", 1).pendingCount);
        assertEquals(0, TopItems.summarize("", 1).pendingCount);
    }
    @Test public void ignoresHeadingsBlankLinesAndNotesBetweenTasks() {
        String note = "x closed\n  # Nested heading\n\n  -[p0] closed child\n# Heading\n  - first\n  \n"
                + "Notes about -[p0] planning\n  # [critical] section\no canceled\n- [p0] second";
        TopItems.Summary summary = TopItems.summarize(note, 2);
        assertEquals("  - first\n- [p0] second", summary.top);
        assertEquals("- [p0] second", summary.critical);
    }
    @Test public void findsAllFlaggedActiveTasksEvenBeyondLimit() {
        String note="- ordinary\nx done\n  -[p0] hidden\n-[p0] one\n  - [home, critical] two\n- [later][p1] three\n- later [critical] prose\n- [p10] four";
        TopItems.Summary result=TopItems.summarize(note,1);
        assertEquals("- ordinary",result.top);
        assertEquals("-[p0] one\n  - [home, critical] two\n- [later][p1] three",result.critical);
    }
    @Test public void capsConfiguredLimitAndKeepsUnknownFlagsAsTasks() {
        assertEquals("-[{home, p0}, later] a",TopItems.summarize("-[{home, p0}, later] a",2).critical);
        String note="-[other] a\n- b\n- c\n- d\n- e\n- f";
        assertEquals("-[other] a",TopItems.summarize(note,0).top);
        assertEquals("-[other] a\n- b\n- c\n- d\n- e",TopItems.summarize(note,8).top);
    }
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
