package com.incidentops.knowledge;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits Markdown or plain text into overlapping chunks without any framework dependency.
 * Rule: split on Markdown headings first; a section longer than maxChars is cut at the last blank line, line break or space
 * inside the window, and the next chunk starts overlap characters earlier. Offsets index into the original text.
 */
public final class TextChunker {
    public record Chunk(int index, String heading, int start, int end, String text) { }

    private TextChunker() { }

    public static List<Chunk> split(String text, int maxChars, int overlap) {
        if (text == null) throw new IllegalArgumentException("text is required");
        if (maxChars < 50) throw new IllegalArgumentException("maxChars must be at least 50");
        if (overlap < 0 || overlap >= maxChars / 2) throw new IllegalArgumentException("overlap must be >= 0 and < maxChars/2");
        List<Chunk> chunks = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        int pos = 0;
        while (pos < text.length()) {
            int lineEnd = text.indexOf('\n', pos);
            String line = text.substring(pos, lineEnd < 0 ? text.length() : lineEnd);
            if (pos > 0 && isHeading(line)) starts.add(pos);
            if (lineEnd < 0) break;
            pos = lineEnd + 1;
        }
        String heading = "";
        for (int s = 0; s < starts.size(); s++) {
            int from = starts.get(s);
            int to = s + 1 < starts.size() ? starts.get(s + 1) : text.length();
            String own = headingAt(text, from);
            if (!own.isEmpty()) heading = own;
            cutSection(text, from, to, maxChars, overlap, heading, chunks);
        }
        return chunks;
    }

    private static String headingAt(String text, int from) {
        int end = text.indexOf('\n', from);
        String line = text.substring(from, end < 0 ? text.length() : end);
        return isHeading(line) ? line.replaceFirst("^#{1,6}\\s+", "").strip() : "";
    }

    private static boolean isHeading(String line) {
        return line.matches("^#{1,6}\\s+\\S.*");
    }

    private static void cutSection(String text, int from, int to, int maxChars, int overlap, String heading, List<Chunk> out) {
        int start = from;
        while (start < to) {
            int end = Math.min(start + maxChars, to);
            if (end < to) {
                int floor = start + Math.max(1, maxChars * 6 / 10);
                int cut = lastBreak(text, floor, end);
                if (cut > start) end = cut;
            }
            String piece = text.substring(start, end);
            if (!piece.isBlank()) out.add(new Chunk(out.size(), heading, start, end, piece));
            if (end >= to) break;
            start = Math.max(end - overlap, start + 1);
        }
    }

    private static int lastBreak(String text, int floor, int end) {
        int p = text.lastIndexOf("\n\n", end - 1);
        if (p >= floor) return p + 2;
        p = text.lastIndexOf('\n', end - 1);
        if (p >= floor) return p + 1;
        p = text.lastIndexOf(' ', end - 1);
        if (p >= floor) return p + 1;
        return end;
    }
}
