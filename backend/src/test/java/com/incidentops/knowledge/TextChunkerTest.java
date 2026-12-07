package com.incidentops.knowledge;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TextChunkerTest {
    @Test void splitsOnHeadingsAndKeepsHeadingMetadata() {
        String text = "# Alpha\nfirst body\n\n## Beta\nsecond body\n";
        List<TextChunker.Chunk> chunks = TextChunker.split(text, 200, 20);
        assertEquals(2, chunks.size());
        assertEquals("Alpha", chunks.get(0).heading());
        assertEquals("Beta", chunks.get(1).heading());
    }
    @Test void offsetsMapBackToTheOriginalText() {
        String text = "# T\n" + "word ".repeat(200);
        for (TextChunker.Chunk c : TextChunker.split(text, 120, 30)) assertEquals(c.text(), text.substring(c.start(), c.end()));
    }
    @Test void everyChunkRespectsTheMaximumAndProgresses() {
        String text = "x".repeat(1000);
        List<TextChunker.Chunk> chunks = TextChunker.split(text, 100, 20);
        assertTrue(chunks.size() > 9);
        int previousStart = -1;
        for (TextChunker.Chunk c : chunks) { assertTrue(c.text().length() <= 100); assertTrue(c.start() > previousStart); previousStart = c.start(); }
        assertEquals(1000, chunks.get(chunks.size() - 1).end());
    }
    @Test void consecutiveChunksOverlap() {
        List<TextChunker.Chunk> chunks = TextChunker.split("a".repeat(500), 100, 25);
        assertTrue(chunks.get(1).start() < chunks.get(0).end());
    }
    @Test void longSectionsKeepTheirHeading() {
        String text = "# Long\n" + "sentence here. ".repeat(60);
        for (TextChunker.Chunk c : TextChunker.split(text, 100, 10)) assertEquals("Long", c.heading());
    }
    @Test void blankInputProducesNoChunks() { assertTrue(TextChunker.split("  \n\n ", 100, 10).isEmpty()); }
    @Test void rejectsBadLimits() {
        assertThrows(IllegalArgumentException.class, () -> TextChunker.split("x", 10, 0));
        assertThrows(IllegalArgumentException.class, () -> TextChunker.split("x", 100, 60));
        assertThrows(IllegalArgumentException.class, () -> TextChunker.split(null, 100, 10));
    }
    @Test void sameInputGivesSameChunks() {
        String text = "# H\n" + "lorem ipsum ".repeat(100);
        assertEquals(TextChunker.split(text, 150, 30), TextChunker.split(text, 150, 30));
    }
}
