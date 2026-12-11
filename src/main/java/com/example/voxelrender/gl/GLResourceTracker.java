package com.example.voxelrender.gl;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_NO_ERROR;
import static org.lwjgl.opengl.GL11.glGetError;

/**
 * Owns GL resource cleanup for one subsystem. All calls must happen on the render thread.
 * Deleters run in reverse registration order.
 */
public final class GLResourceTracker implements AutoCloseable {
    private final List<Runnable> deleters = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private boolean closed;

    public void add(String name, Runnable deleter) {
        if (closed) {
            throw new IllegalStateException("GL resource '" + name + "' added after the tracker was closed");
        }
        deleters.add(deleter);
        names.add(name);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        for (int i = deleters.size() - 1; i >= 0; i--) {
            try {
                deleters.get(i).run();
            } catch (RuntimeException e) {
                throw new IllegalStateException("Failed to release GL resource '" + names.get(i) + "'", e);
            }
        }
        deleters.clear();
        names.clear();
    }

    /** Returns the last pending GL error code and clears the error flag. Development diagnostics only. */
    public static int drainGlError() {
        int error = GL_NO_ERROR;
        int next;
        while ((next = glGetError()) != GL_NO_ERROR) {
            error = next;
        }
        return error;
    }
}
