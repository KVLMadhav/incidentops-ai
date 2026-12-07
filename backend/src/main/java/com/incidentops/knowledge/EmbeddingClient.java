package com.incidentops.knowledge;

/** Turns text into a fixed-size vector. Implementations must always return exactly {@link #dimension()} values. */
public interface EmbeddingClient {
    int dimension();
    String modelName();
    float[] embed(String text);

    class EmbeddingException extends RuntimeException {
        public EmbeddingException(String message) { super(message); }
    }

    /** Rejects a vector of the wrong size instead of letting it be stored or compared. */
    static float[] requireDimension(float[] vector, int expected) {
        if (vector == null || vector.length != expected) {
            throw new EmbeddingException("Embedding has " + (vector == null ? 0 : vector.length) + " dimensions, expected " + expected);
        }
        for (float v : vector) if (Float.isNaN(v) || Float.isInfinite(v)) throw new EmbeddingException("Embedding contains an invalid number");
        return vector;
    }

    /** pgvector text form, for example [0.1,0.2]. */
    static String toLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(Float.toString(vector[i]));
        }
        return sb.append(']').toString();
    }
}
