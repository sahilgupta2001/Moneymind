package com.moneymind.rag.search;

/**
 * Serialises embedding vectors to/from the comma-separated text stored in
 * {@code chunk_embeddings.vector}. Kept tiny and dependency-free.
 */
public final class VectorCodec {

    private VectorCodec() {
    }

    public static String encode(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 8);
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);
        }
        return sb.toString();
    }

    public static float[] decode(String csv) {
        if (csv == null || csv.isBlank()) {
            return new float[0];
        }
        String[] parts = csv.split(",");
        float[] vec = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vec[i] = Float.parseFloat(parts[i]);
        }
        return vec;
    }
}
