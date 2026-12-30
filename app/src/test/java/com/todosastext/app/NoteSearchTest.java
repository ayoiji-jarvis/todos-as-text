package com.todosastext.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class NoteSearchTest {
    @Test public void wordsAreCaseInsensitiveAndMustAllMatchAsWords() {
        String body = "# Résumé\nCall tomorrow";
        assertEquals(body, new NoteSearch("CALL résumé").preview(body));
        assertNull(new NoteSearch("call now").preview(body));
        assertNull(new NoteSearch("sum").preview(body));
        assertNull(new NoteSearch("call").preview("recall called"));
    }

    @Test public void phrasesAreLiteralSubstringsAndCombineWithWords() {
        String body = "weekly plan for [A.B]";
        assertEquals(body, new NoteSearch("FOR \"kly pl\" \"[a.b]\"").preview(body));
        assertNull(new NoteSearch("\"plan weekly\"").preview(body));
        assertNull(new NoteSearch("\"[a*b]\"").preview(body));
        assertNull(new NoteSearch("  \"\" ").preview(body));
    }

    @Test public void contextUsesThirtyUnicodeCharactersOnEachSide() {
        String side = "😀".repeat(45);
        assertEquals("…" + "😀".repeat(30) + "x" + "😀".repeat(30) + "…",
                new NoteSearch("x").preview(side + "x" + side));
        String gap = ".".repeat(90);
        assertEquals("end" + ".".repeat(30) + "…" + ".".repeat(30) + "start",
                new NoteSearch("start end").preview("end" + gap + "start"));
    }
}
