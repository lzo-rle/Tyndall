package com.example.voxelrender.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

/**
 * Pass-level state guard for exactly the state the debug pass changes.
 *
 * <p>Minecraft caches blend, depth test, depth mask, depth function and cull state. Those are restored
 * through {@link RenderSystem} so the cache cannot go stale. Program, VAO and array-buffer bindings are
 * not cached by Minecraft, so direct GL calls restore them.</p>
 *
 * <p>Not captured, because no pass changes them: framebuffer binding, viewport, scissor, colour mask,
 * polygon mode and the 2D texture bindings.</p>
 */
public final class ScopedGLState implements AutoCloseable {
    /** {@code GL_TEXTURE_BUFFER_BINDING}; not exposed by this LWJGL constants class. */
    private static final int GL_TEXTURE_BUFFER_BINDING = 0x8C2C;

    private final int program;
    private final int vao;
    private final int arrayBuffer;
    private final int activeTexture;
    private final int textureBufferOnUnit0;
    private final boolean blend;
    private final boolean depthTest;
    private final boolean depthMask;
    private final int depthFunc;
    private final boolean cull;

    private ScopedGLState() {
        this.program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        this.vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        this.arrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);

        this.activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        this.textureBufferOnUnit0 = GL11.glGetInteger(GL_TEXTURE_BUFFER_BINDING);
        GL13.glActiveTexture(activeTexture);

        this.blend = GL11.glIsEnabled(GL11.GL_BLEND);
        this.depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        this.depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        this.depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        this.cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
    }

    /** Captures the state a pass is about to change. Render thread only. */
    public static ScopedGLState capture() {
        return new ScopedGLState();
    }

    @Override
    public void close() {
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuffer);
        GL20.glUseProgram(program);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textureBufferOnUnit0);
        GL13.glActiveTexture(activeTexture);

        if (blend) {
            RenderSystem.enableBlend();
        } else {
            RenderSystem.disableBlend();
        }
        if (depthTest) {
            RenderSystem.enableDepthTest();
        } else {
            RenderSystem.disableDepthTest();
        }
        RenderSystem.depthFunc(depthFunc);
        RenderSystem.depthMask(depthMask);
        if (cull) {
            RenderSystem.enableCull();
        } else {
            RenderSystem.disableCull();
        }
    }
}
