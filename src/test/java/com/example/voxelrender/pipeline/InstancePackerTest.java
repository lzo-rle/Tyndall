package com.example.voxelrender.pipeline;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstancePackerTest {
    @Test
    void recordIsThirtyTwoBytesAndTwoTexels() {
        assertEquals(32, InstancePacker.STRIDE_BYTES);
        assertEquals(2, InstancePacker.TEXELS_PER_INSTANCE);
        assertEquals(32L * 1000L, InstancePacker.byteSize(1000));
    }

    @Test
    void writesDocumentedOffsetsForOneRecord() {
        ByteBuffer buffer = ByteBuffer.allocateDirect(InstancePacker.STRIDE_BYTES).order(ByteOrder.nativeOrder());
        InstancePacker.writePosition(buffer, 0, 1.5f, -2.5f, 3.5f, 0.75f);
        InstancePacker.writeColor(buffer, 0, 0.1f, 0.2f, 0.3f, 1.0f);

        assertEquals(1.5f, buffer.getFloat(0));
        assertEquals(-2.5f, buffer.getFloat(4));
        assertEquals(3.5f, buffer.getFloat(8));
        assertEquals(0.75f, buffer.getFloat(12));
        assertEquals(0.1f, buffer.getFloat(16));
        assertEquals(0.2f, buffer.getFloat(20));
        assertEquals(0.3f, buffer.getFloat(24));
        assertEquals(1.0f, buffer.getFloat(28));
    }

    @Test
    void secondRecordStartsAtStrideOffset() {
        ByteBuffer buffer = ByteBuffer.allocateDirect(InstancePacker.STRIDE_BYTES * 2).order(ByteOrder.nativeOrder());
        InstancePacker.writePosition(buffer, 1, 4.0f, 5.0f, 6.0f, 2.0f);
        InstancePacker.writeColor(buffer, 1, 0.5f, 0.6f, 0.7f, 0.8f);

        int base = InstancePacker.STRIDE_BYTES;
        assertEquals(4.0f, buffer.getFloat(base));
        assertEquals(5.0f, buffer.getFloat(base + 4));
        assertEquals(6.0f, buffer.getFloat(base + 8));
        assertEquals(2.0f, buffer.getFloat(base + 12));
        assertEquals(0.5f, buffer.getFloat(base + 16));
        assertEquals(0.8f, buffer.getFloat(base + 28));
    }

    @Test
    void paletteColorsAreStableAndInRange() {
        float[] first = new float[4];
        float[] second = new float[4];
        InstancePacker.paletteColor(123, first);
        InstancePacker.paletteColor(123, second);
        for (int i = 0; i < 4; i++) {
            assertEquals(first[i], second[i], 1.0e-6f);
            assertTrue(first[i] >= 0.0f && first[i] <= 1.0f, "channel " + i + " out of range: " + first[i]);
        }
    }
}
