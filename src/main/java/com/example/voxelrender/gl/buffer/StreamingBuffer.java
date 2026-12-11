package com.example.voxelrender.gl.buffer;

import org.lwjgl.opengl.GL15;

import java.nio.ByteBuffer;

/**
 * Baseline streaming buffer with a fixed size: orphan the old storage, then upload the used range.
 * No persistent mapping and no fences. Render thread only.
 */
public final class StreamingBuffer implements AutoCloseable {
    private final int target;
    private final int capacity;
    private final int bufferId;
    private boolean closed;

    public StreamingBuffer(int target, int capacityBytes) {
        this.target = target;
        this.capacity = capacityBytes;
        this.bufferId = GL15.glGenBuffers();
        GL15.glBindBuffer(target, bufferId);
        GL15.glBufferData(target, capacity, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(target, 0);
    }

    public int id() {
        return bufferId;
    }

    /** Uploads {@code data} from its position to its limit. {@code capacity} bytes is the hard limit. */
    public void upload(ByteBuffer data) {
        if (data.remaining() > capacity) {
            throw new IllegalArgumentException(
                    "Upload of " + data.remaining() + " bytes exceeds buffer capacity " + capacity);
        }
        GL15.glBindBuffer(target, bufferId);
        GL15.glBufferData(target, capacity, GL15.GL_STREAM_DRAW);
        GL15.glBufferSubData(target, 0L, data);
        GL15.glBindBuffer(target, 0);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        GL15.glDeleteBuffers(bufferId);
    }
}
