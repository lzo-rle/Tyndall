package com.example.voxelrender.gl.shader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Loads shader sources from the mod's assets. Paths are relative to
 * {@code assets/voxelrender/shaders/}.
 */
public final class ShaderLoader {
    private static final String ROOT = "/assets/voxelrender/shaders/";

    private ShaderLoader() {
    }

    public static String read(String relativePath) throws IOException {
        String resource = ROOT + relativePath;
        try (InputStream stream = ShaderLoader.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("Shader resource not found: " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
