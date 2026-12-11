package com.example.voxelrender.client;

import com.example.voxelrender.client.input.DebugKeybinds;
import com.example.voxelrender.pipeline.WorldPassCoordinator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client registration only. No shader, buffer or rendering logic lives here.
 */
public final class ClientEntrypoint implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("voxelrender");

    @Override
    public void onInitializeClient() {
        DebugKeybinds.register();

        WorldPassCoordinator coordinator = new WorldPassCoordinator();
        WorldRenderEvents.LAST.register(coordinator::onWorldRenderLast);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> coordinator.close());

        LOGGER.info("Voxel Render client entrypoint initialized (Stage 1, debug pass off by default, F8 toggles).");
    }
}
