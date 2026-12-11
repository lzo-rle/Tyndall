package com.example.voxelrender.client;

/**
 * Minimal runtime configuration for Stage 1. Settings are in-memory only; persistence is not
 * part of this stage.
 */
public final class ClientConfig {
    public static final int DEBUG_CUBE_COUNT = 1000;

    private static volatile boolean debugCubesEnabled;

    private ClientConfig() {
    }

    public static boolean debugCubesEnabled() {
        return debugCubesEnabled;
    }

    public static void toggleDebugCubes() {
        debugCubesEnabled = !debugCubesEnabled;
    }
}
