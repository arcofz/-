package com.xunwu.leida.util;

import java.nio.ByteBuffer;

public final class ImageEmbedding {

    public static final int DIMENSIONS = 576;

    private ImageEmbedding() {
    }

    public static byte[] encode(float[] vector) {
        if (vector == null || vector.length != DIMENSIONS) {
            throw new IllegalArgumentException("Invalid image embedding length");
        }
        double norm = 0;
        for (float value : vector) {
            norm += (double) value * value;
        }
        if (!Double.isFinite(norm) || norm == 0) {
            throw new IllegalArgumentException("Invalid image embedding norm");
        }
        ByteBuffer buffer = ByteBuffer.allocate(DIMENSIONS * Float.BYTES);
        buffer.asFloatBuffer().put(vector);
        return buffer.array();
    }

    public static float[] decode(byte[] bytes) {
        float[] vector = new float[DIMENSIONS];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(vector);
        return vector;
    }

    public static double cosine(float[] left, float[] right) {
        double dot = 0;
        double leftNorm = 0;
        double rightNorm = 0;
        for (int i = 0; i < DIMENSIONS; i++) {
            double a = left[i];
            double b = right[i];
            dot += a * b;
            leftNorm += a * a;
            rightNorm += b * b;
        }
        return Math.clamp(dot / Math.sqrt(leftNorm * rightNorm), -1.0, 1.0);
    }
}
