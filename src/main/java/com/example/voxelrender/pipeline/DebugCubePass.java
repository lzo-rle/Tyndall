package com.example.voxelrender.pipeline;

import com.example.voxelrender.client.ClientConfig;
import com.example.voxelrender.client.ClientEntrypoint;
import com.example.voxelrender.gl.GLCapabilitiesProfile;
import com.example.voxelrender.gl.GLResourceTracker;
import com.example.voxelrender.gl.ScopedGLState;
import com.example.voxelrender.gl.buffer.StreamingBuffer;
import com.example.voxelrender.gl.shader.ShaderLoader;
import com.example.voxelrender.gl.shader.ShaderProgram;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * Stage 1 debug pass: 1,000 camera-relative cubes in one instanced draw call at {@link
 * net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents#LAST}.
 *
 * <p>Instance lookup uses a texture buffer indexed by {@code gl_InstanceID}. This is the OpenGL
 * 3.2-compatible baseline; no compute, SSBO, base-instance or persistent-mapping capability is required.</p>
 *
 * <p>GL state contract: program, VAO, array-buffer binding, texture unit 0 texture-buffer binding, blend,
 * depth test/mask/function and cull are changed and restored by {@link ScopedGLState}. The pass never
 * changes the framebuffer binding, viewport or scissor.</p>
 */
public final class DebugCubePass implements AutoCloseable {
    private static final String SHADER_VERTEX = "debug/instance_cube.vert";
    private static final String SHADER_FRAGMENT = "debug/instance_cube.frag";
    private static final int POSITION_ATTRIBUTE = 0;
    private static final int NORMAL_ATTRIBUTE = 1;

    private static final int CUBE_VERTEX_COUNT = 24;
    private static final int CUBE_INDEX_COUNT = 36;
    private static final int CUBE_VERTEX_FLOATS = 6; // vec3 position + vec3 normal
    private static final float CUBE_HALF_EXTENT = 0.5f;
    private static final float GRID_SPACING = 4.0f;
    private static final float INSTANCE_SCALE = 0.9f;

    private final GLResourceTracker resources = new GLResourceTracker();
    private final float[] palette = new float[4];

    private ByteBuffer instanceData;
    private ShaderProgram shader;
    private StreamingBuffer instanceBuffer;
    private int instanceTexture;
    private int vao;
    private int submittedInstances;
    private boolean initialized;
    private boolean failed;
    private boolean drawReported;
    private boolean closed;

    public void render(WorldRenderContext context) {
        if (closed || failed || !ClientConfig.debugCubesEnabled()) {
            return;
        }
        if (context.world() == null || context.camera() == null || context.matrixStack() == null) {
            return;
        }
        if (!hasCompleteDrawTarget()) {
            return;
        }
        if (!initialized) {
            initialize();
            if (failed) {
                return;
            }
        }

        // Instance positions are fixed relative to the camera, so the CPU buffer is filled once.
        instanceData.position(0);

        // The matrix stack at LAST is Minecraft's world model-view matrix (rotation + camera translation).
        // Dropping its translation leaves the rotation that maps camera-relative positions to view space.
        Matrix4f viewRotation = new Matrix4f(context.matrixStack().peek().getPositionMatrix());
        viewRotation.setTranslation(0.0f, 0.0f, 0.0f);
        Matrix4f viewProjection = new Matrix4f(context.projectionMatrix()).mul(viewRotation);

        try (ScopedGLState ignored = ScopedGLState.capture()) {
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(true);
            RenderSystem.disableCull();

            GL30.glBindVertexArray(vao);
            shader.use();
            shader.setMatrix4f("uViewProj", viewProjection);
            shader.setInt("uInstanceTexels", 0);

            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, instanceTexture);
            instanceBuffer.upload(instanceData);
            // Re-attach after the orphaned upload so the texture always sees the current data store.
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, instanceBuffer.id());

            GL31.glDrawElementsInstanced(GL11.GL_TRIANGLES, CUBE_INDEX_COUNT, GL11.GL_UNSIGNED_INT, 0L,
                    submittedInstances);
            reportFirstDraw();
        }
    }

    /** Viewport and draw-framebuffer check. Changes no GL state. */
    private boolean hasCompleteDrawTarget() {
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        if (viewport[2] <= 0 || viewport[3] <= 0) {
            return false;
        }
        if (GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            disable("draw framebuffer is incomplete");
            return false;
        }
        return true;
    }

    private void initialize() {
        GLCapabilitiesProfile profile = GLCapabilitiesProfile.probeOnce();
        if (profile == null) {
            disable("GL capability probe failed");
            return;
        }
        if (!profile.supportsTextureBufferTexelFetch()) {
            disable("texture-buffer texel fetch is unavailable on this context");
            return;
        }

        try (ScopedGLState ignored = ScopedGLState.capture()) {
            shader = ShaderProgram.compile("debug/instance_cube",
                    ShaderLoader.read(SHADER_VERTEX), ShaderLoader.read(SHADER_FRAGMENT),
                    "aPosition", "aNormal");
            resources.add("shader", shader::close);

            int instances = ClientConfig.DEBUG_CUBE_COUNT;
            int instanceBytes = (int) InstancePacker.byteSize(instances);
            instanceData = ByteBuffer.allocateDirect(instanceBytes).order(ByteOrder.nativeOrder());
            instanceBuffer = new StreamingBuffer(GL15.GL_ARRAY_BUFFER, instanceBytes);
            resources.add("instance buffer", instanceBuffer::close);

            submittedInstances = writeInstances(instances);
            instanceData.limit(submittedInstances * InstancePacker.STRIDE_BYTES);
            createInstanceTexture();
            createCubeMesh();
        } catch (Exception e) {
            disable("resource creation failed: " + e.getMessage());
            ClientEntrypoint.LOGGER.error("DebugCubePass: initialization failed.", e);
            resources.close();
            return;
        }
        if (failed) {
            return;
        }
        initialized = true;
        ClientEntrypoint.LOGGER.info("DebugCubePass initialized: {}, {} instances.",
                profile.selectedInstancePath(), submittedInstances);
    }

    private void createInstanceTexture() {
        instanceTexture = GL11.glGenTextures();
        resources.add("instance texture", () -> GL11.glDeleteTextures(instanceTexture));
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, instanceTexture);
        GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, instanceBuffer.id());
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, 0);
    }

    private void createCubeMesh() {
        FloatBuffer vertexData = MemoryUtil.memAllocFloat(CUBE_VERTEX_FLOATS * CUBE_VERTEX_COUNT);
        IntBuffer indexData = MemoryUtil.memAllocInt(CUBE_INDEX_COUNT);
        try {
            vertexData.put(buildCubeVertices()).flip();
            indexData.put(buildCubeIndices()).flip();

            vao = GL30.glGenVertexArrays();
            resources.add("cube vao", () -> GL30.glDeleteVertexArrays(vao));
            GL30.glBindVertexArray(vao);

            int vertexBuffer = GL15.glGenBuffers();
            resources.add("cube vertex buffer", () -> GL15.glDeleteBuffers(vertexBuffer));
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertexData, GL15.GL_STATIC_DRAW);

            int indexBuffer = GL15.glGenBuffers();
            resources.add("cube index buffer", () -> GL15.glDeleteBuffers(indexBuffer));
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffer);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indexData, GL15.GL_STATIC_DRAW);

            int stride = CUBE_VERTEX_FLOATS * Float.BYTES;
            GL20.glEnableVertexAttribArray(POSITION_ATTRIBUTE);
            GL20.glVertexAttribPointer(POSITION_ATTRIBUTE, 3, GL11.GL_FLOAT, false, stride, 0L);
            GL20.glEnableVertexAttribArray(NORMAL_ATTRIBUTE);
            GL20.glVertexAttribPointer(NORMAL_ATTRIBUTE, 3, GL11.GL_FLOAT, false, stride, 3L * Float.BYTES);
        } finally {
            MemoryUtil.memFree(vertexData);
            MemoryUtil.memFree(indexData);
        }
    }

    /** Fills the instance buffer and returns how many instances have valid data. */
    private int writeInstances(int requested) {
        int side = Math.max(1, (int) Math.round(Math.cbrt(requested)));
        int count = Math.min(requested, side * side * side);
        int index = 0;
        outer:
        for (int x = 0; x < side; x++) {
            for (int y = 0; y < side; y++) {
                for (int z = 0; z < side; z++) {
                    if (index >= count) {
                        break outer;
                    }
                    InstancePacker.writePosition(instanceData, index,
                            (x - (side - 1) * 0.5f) * GRID_SPACING,
                            (y - (side - 1) * 0.5f) * GRID_SPACING,
                            (z - (side - 1) * 0.5f) * GRID_SPACING,
                            INSTANCE_SCALE);
                    InstancePacker.paletteColor(index, palette);
                    InstancePacker.writeColor(instanceData, index, palette[0], palette[1], palette[2], palette[3]);
                    index++;
                }
            }
        }
        return count;
    }

    private void reportFirstDraw() {
        if (drawReported) {
            return;
        }
        drawReported = true;
        int error = GLResourceTracker.drainGlError();
        if (error != GL11.GL_NO_ERROR) {
            ClientEntrypoint.LOGGER.warn("DebugCubePass: GL error 0x{} after the first instanced draw.",
                    Integer.toHexString(error));
        }
        ClientEntrypoint.LOGGER.info("DebugCubePass: submitted {} cubes in 1 glDrawElementsInstanced call ({} indices each).",
                submittedInstances, CUBE_INDEX_COUNT);
    }

    private void disable(String reason) {
        if (failed) {
            return;
        }
        failed = true;
        ClientEntrypoint.LOGGER.warn("DebugCubePass disabled: {}", reason);
    }

    private static float[] buildCubeVertices() {
        float h = CUBE_HALF_EXTENT;
        // Six faces, four vertices each: position (x,y,z) then normal (x,y,z).
        return new float[]{
                // +Z
                -h, -h, h, 0, 0, 1, h, -h, h, 0, 0, 1, h, h, h, 0, 0, 1, -h, h, h, 0, 0, 1,
                // -Z
                h, -h, -h, 0, 0, -1, -h, -h, -h, 0, 0, -1, -h, h, -h, 0, 0, -1, h, h, -h, 0, 0, -1,
                // +X
                h, -h, h, 1, 0, 0, h, -h, -h, 1, 0, 0, h, h, -h, 1, 0, 0, h, h, h, 1, 0, 0,
                // -X
                -h, -h, -h, -1, 0, 0, -h, -h, h, -1, 0, 0, -h, h, h, -1, 0, 0, -h, h, -h, -1, 0, 0,
                // +Y
                -h, h, h, 0, 1, 0, h, h, h, 0, 1, 0, h, h, -h, 0, 1, 0, -h, h, -h, 0, 1, 0,
                // -Y
                -h, -h, -h, 0, -1, 0, h, -h, -h, 0, -1, 0, h, -h, h, 0, -1, 0, -h, -h, h, 0, -1, 0
        };
    }

    private static int[] buildCubeIndices() {
        int[] indices = new int[CUBE_INDEX_COUNT];
        for (int face = 0; face < 6; face++) {
            int base = face * 4;
            int out = face * 6;
            indices[out] = base;
            indices[out + 1] = base + 1;
            indices[out + 2] = base + 2;
            indices[out + 3] = base;
            indices[out + 4] = base + 2;
            indices[out + 5] = base + 3;
        }
        return indices;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        resources.close();
        instanceData = null;
        shader = null;
        instanceBuffer = null;
    }
}
