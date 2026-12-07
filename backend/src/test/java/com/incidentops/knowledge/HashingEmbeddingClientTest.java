package com.incidentops.knowledge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HashingEmbeddingClientTest {
    private final HashingEmbeddingClient client = new HashingEmbeddingClient(64);
    @Test void hasFixedDimensionAndUnitLength() {
        float[] v = client.embed("database connection pool exhausted");
        assertEquals(64, v.length);
        assertEquals(1.0, HashingEmbeddingClient.cosine(v, v), 1e-5);
    }
    @Test void isDeterministic() { assertEquals(java.util.Arrays.toString(client.embed("same text")), java.util.Arrays.toString(client.embed("same text"))); }
    @Test void relatedTextIsCloserThanUnrelatedText() {
        float[] q = client.embed("consumer lag on kafka partition");
        double related = HashingEmbeddingClient.cosine(q, client.embed("kafka consumer group lag grows on a partition"));
        double unrelated = HashingEmbeddingClient.cosine(q, client.embed("redis cache memory eviction"));
        assertTrue(related > unrelated);
    }
    @Test void textWithoutWordsIsRejected() { assertThrows(EmbeddingClient.EmbeddingException.class, () -> client.embed("!!! ??? ...")); }
    @Test void wrongDimensionIsRejectedNotStored() {
        assertThrows(EmbeddingClient.EmbeddingException.class, () -> EmbeddingClient.requireDimension(new float[10], 64));
        assertThrows(EmbeddingClient.EmbeddingException.class, () -> EmbeddingClient.requireDimension(null, 64));
        assertThrows(EmbeddingClient.EmbeddingException.class, () -> EmbeddingClient.requireDimension(new float[] {Float.NaN, 1f}, 2));
    }
    @Test void literalMatchesPgvectorFormat() { assertEquals("[0.5,-1.0]", EmbeddingClient.toLiteral(new float[] {0.5f, -1f})); }
}
