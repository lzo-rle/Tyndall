package com.example.voxelrender.pipeline;

import java.nio.ByteBuffer;

/**
 * Packed Stage 1 instance records: 32 bytes per cube.
 *
 * <pre>
 * offset  0: float x, y, z (camera-relative blocks), float scale
 * offset 16: float r, g, b, a
 * </pre>
 *
 * Two texels per instance at {@code GL_RGBA32F}. Keep this layout in sync with the debug cube vertex shader.
 */
public final class InstancePacker {
    public static final int STRIDE_BYTES = 32;
    public static final int TEXELS_PER_INSTANCE = 2;

    private InstancePacker() {
    }

    public static long byteSize(int instanceCount) {
        return (long) instanceCount * STRIDE_BYTES;
    }

    public static void writePosition(ByteBuffer buffer, int index, float x, float y, float z, float scale) {
        int base = index * STRIDE_BYTES;
        buffer.putFloat(base, x);
        buffer.putFloat(base + 4, y);
        buffer.putFloat(base + 8, z);
        buffer.putFloat(base + 12, scale);
    }

    public static void writeColor(ByteBuffer buffer, int index, float r, float g, float b, float a) {
        int base = index * STRIDE_BYTES + 16;
        buffer.putFloat(base, r);
        buffer.putFloat(base + 4, g);
        buffer.putFloat(base + 8, b);
        buffer.putFloat(base + 12, a);
    }

    /** Deterministic debug palette entry for an instance index. */
    public static void paletteColor(int index, float[] out) {
        float hue = (index * 0.6180339f) % 1.0f;
        float saturation = 0.55f + 0.35f * ((index % 7) / 6.0f);
        float value = 0.75f + 0.25f * ((index % 3) / 2.0f);
        hsvToRgb(hue, saturation, value, out);
    }

    private static void hsvToRgb(float h, float s, float v, float[] out) {
        float c = v * s;
        float hp = h * 6.0f;
        float x = c * (1.0f - Math.abs(hp % 2.0f - 1.0f));
        float r;
        float g;
        float b;
        if (hp < 1.0f) {
            r = c;
            g = x;
            b = 0.0f;
        } else if (hp < 2.0f) {
            r = x;
            g = c;
            b = 0.0f;
        } else if (hp < 3.0f) {
            r = 0.0f;
            g = c;
            b = x;
        } else if (hp < 4.0f) {
            r = 0.0f;
            g = x;
            b = c;
        } else if (hp < 5.0f) {
            r = x;
            g = 0.0f;
            b = c;
        } else {
            r = c;
            g = 0.0f;
            b = x;
        }
        float m = v - c;
        out[0] = r + m;
        out[1] = g + m;
        out[2] = b + m;
        out[3] = 1.0f;
    }
}
