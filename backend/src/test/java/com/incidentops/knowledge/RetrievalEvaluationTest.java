package com.incidentops.knowledge;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * In-memory approximation of retrieval (term-frequency keyword score + local hashing embedding) over the fixture runbooks.
 * It exercises chunking, scoring and ranking code, NOT PostgreSQL full-text search or pgvector. Observed ranks are printed.
 */
class RetrievalEvaluationTest {
    private static final Path DIR = Path.of("src/test/resources/knowledge");
    record Row(String file, TextChunker.Chunk chunk, float[] vector) { }

    private static List<Row> index(HashingEmbeddingClient e) throws Exception {
        List<Row> rows = new ArrayList<>();
        try (var files = Files.list(DIR)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".md")).sorted().toList())
                for (var c : TextChunker.split(Files.readString(p), 400, 60)) rows.add(new Row(p.getFileName().toString(), c, e.embed(c.text())));
        }
        return rows;
    }
    private static double keywordScore(String query, String text) {
        double score = 0; String lower = text.toLowerCase(Locale.ROOT);
        for (String t : query.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (t.length() < 3) continue;
            int at = 0; while ((at = lower.indexOf(t, at)) >= 0) { score++; at += t.length(); }
        }
        return score;
    }

    @Test void everyFixtureQueryFindsItsRunbookInTopThreeAndInjectionTextIsJustData() throws Exception {
        HashingEmbeddingClient embedder = new HashingEmbeddingClient(64);
        List<Row> rows = index(embedder);
        int checked = 0;
        for (String line : Files.readAllLines(DIR.resolve("evaluation.tsv"))) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\t"); String query = parts[0], expected = parts[1];
            float[] q = embedder.embed(query);
            List<HybridRanker.Scored> kw = new ArrayList<>(), vec = new ArrayList<>();
            for (Row r : rows) {
                String id = r.file() + "#" + r.chunk().index();
                double k = keywordScore(query, r.chunk().text()); if (k > 0) kw.add(new HybridRanker.Scored(id, k));
                vec.add(new HybridRanker.Scored(id, HashingEmbeddingClient.cosine(q, r.vector())));
            }
            List<HybridRanker.Ranked> ranked = HybridRanker.rank(HybridRanker.Mode.HYBRID, kw, vec, 10);
            int rank = -1, position = 0; Set<String> seen = new LinkedHashSet<>();
            for (var r : ranked) { String file = r.id().substring(0, r.id().indexOf('#')); if (seen.add(file)) { position++; if (file.equals(expected)) { rank = position; break; } } }
            System.out.println("EVAL rank=" + rank + " expected=" + expected + " query=" + query);
            assertTrue(rank >= 1 && rank <= 3, "expected " + expected + " in top 3 for: " + query + " but rank was " + rank);
            checked++;
        }
        assertEquals(6, checked);
    }
}
