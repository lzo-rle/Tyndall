package com.example.voxelrender.pipeline;

import com.example.voxelrender.client.ClientEntrypoint;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;

/**
 * Single place that decides which passes run for a frame. It never creates GL objects itself.
 */
public final class WorldPassCoordinator implements AutoCloseable {
    private final DebugCubePass debugCubePass = new DebugCubePass();
    private boolean disabled;
    private boolean closed;

    public void onWorldRenderLast(WorldRenderContext context) {
        if (closed || disabled) {
            return;
        }
        try {
            debugCubePass.render(context);
        } catch (Throwable t) {
            // Fail closed: one bad frame must not break the vanilla renderer for the session.
            disabled = true;
            ClientEntrypoint.LOGGER.error("Custom world passes disabled after an unexpected failure.", t);
            debugCubePass.close();
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        debugCubePass.close();
    }
}
