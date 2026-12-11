package com.example.voxelrender.gl;

import com.example.voxelrender.client.ClientEntrypoint;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLCapabilities;

/**
 * Immutable capability profile, probed once on the render thread after Minecraft's GL context is current.
 * Higher tiers are capabilities, never requirements.
 *
 * <p>Stage 1 only needs texture-buffer texel fetch. The other tier flags are reported in the startup
 * summary and become query methods when a stage actually uses them.</p>
 */
public final class GLCapabilitiesProfile {
    private static final int GL_MAX_TEXTURE_BUFFER_SIZE = 0x8C2A;

    private static volatile GLCapabilitiesProfile instance;
    private static volatile boolean probeFailed;

    private final String versionString;
    private final String shadingLanguageVersion;
    private final boolean textureBuffer;
    private final int maxTextureBufferSize;
    private final boolean instancedArrays;
    private final boolean textureStorage;
    private final boolean imageLoadStore;
    private final boolean computeShaders;
    private final boolean shaderStorageBuffers;
    private final boolean bufferStorage;
    private final boolean debugOutput;

    private GLCapabilitiesProfile(String versionString, String shadingLanguageVersion, boolean textureBuffer,
                                  int maxTextureBufferSize, boolean instancedArrays, boolean textureStorage,
                                  boolean imageLoadStore, boolean computeShaders, boolean shaderStorageBuffers,
                                  boolean bufferStorage, boolean debugOutput) {
        this.versionString = versionString;
        this.shadingLanguageVersion = shadingLanguageVersion;
        this.textureBuffer = textureBuffer;
        this.maxTextureBufferSize = maxTextureBufferSize;
        this.instancedArrays = instancedArrays;
        this.textureStorage = textureStorage;
        this.imageLoadStore = imageLoadStore;
        this.computeShaders = computeShaders;
        this.shaderStorageBuffers = shaderStorageBuffers;
        this.bufferStorage = bufferStorage;
        this.debugOutput = debugOutput;
    }

    /** Probes once. Must run on the render thread with Minecraft's context current. Returns null on failure. */
    public static GLCapabilitiesProfile probeOnce() {
        GLCapabilitiesProfile local = instance;
        if (local != null) {
            return local;
        }
        if (probeFailed) {
            return null;
        }
        try {
            GLCapabilities caps = GL.getCapabilities();
            if (caps == null) {
                probeFailed = true;
                ClientEntrypoint.LOGGER.error("GL context has no capabilities object; custom passes stay disabled.");
                return null;
            }
            GLCapabilitiesProfile profile = new GLCapabilitiesProfile(
                    GL11.glGetString(GL11.GL_VERSION),
                    GL11.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION),
                    caps.OpenGL31 || caps.GL_ARB_texture_buffer_object,
                    GL11.glGetInteger(GL_MAX_TEXTURE_BUFFER_SIZE),
                    caps.OpenGL33 || caps.GL_ARB_instanced_arrays,
                    caps.OpenGL42 || caps.GL_ARB_texture_storage,
                    caps.OpenGL42 || caps.GL_ARB_shader_image_load_store,
                    caps.OpenGL43 || caps.GL_ARB_compute_shader,
                    caps.OpenGL43 || caps.GL_ARB_shader_storage_buffer_object,
                    caps.OpenGL44 || caps.GL_ARB_buffer_storage,
                    caps.GL_KHR_debug || caps.GL_ARB_debug_output);
            profile.logSummary(GL11.glGetString(GL11.GL_VENDOR), GL11.glGetString(GL11.GL_RENDERER));
            instance = profile;
            return profile;
        } catch (Throwable t) {
            probeFailed = true;
            ClientEntrypoint.LOGGER.error("GL capability probe failed; custom passes stay disabled.", t);
            return null;
        }
    }

    /** Stage 1 baseline: instance records read with {@code texelFetch} from a texture buffer. */
    public boolean supportsTextureBufferTexelFetch() {
        return textureBuffer && maxTextureBufferSize >= 2;
    }

    /** Name of the selected instance-data path for logs and the debug overlay. */
    public String selectedInstancePath() {
        return textureBuffer ? "texture-buffer (gl_InstanceID)" : "unavailable";
    }

    private void logSummary(String vendor, String renderer) {
        ClientEntrypoint.LOGGER.info(
                "GL capability summary: vendor='{}', renderer='{}', version='{}', glsl='{}', textureBuffer={} (max {} texels), "
                        + "instancedArrays={}, textureStorage={}, imageLoadStore={}, compute={}, ssbo={}, bufferStorage={}, debugOutput={}",
                vendor, renderer, versionString, shadingLanguageVersion,
                textureBuffer, maxTextureBufferSize,
                instancedArrays, textureStorage, imageLoadStore,
                computeShaders, shaderStorageBuffers, bufferStorage, debugOutput);
    }
}
