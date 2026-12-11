package com.example.voxelrender.gl.shader;

import com.example.voxelrender.client.ClientEntrypoint;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * One compiled and linked program. Owns its GL object; call {@link #close()} on the render thread.
 * Attribute names are bound to fixed indices before linking so the vertex layout is deterministic.
 */
public final class ShaderProgram implements AutoCloseable {
    private final int programId;
    private final String debugName;
    private final Map<String, Integer> uniformLocations = new HashMap<>();
    private boolean closed;

    private ShaderProgram(int programId, String debugName) {
        this.programId = programId;
        this.debugName = debugName;
    }

    public static ShaderProgram compile(String debugName, String vertexSource, String fragmentSource,
                                        String... attributeNames) {
        int vertex = compileStage(GL20.GL_VERTEX_SHADER, debugName + ".vert", vertexSource);
        int fragment;
        try {
            fragment = compileStage(GL20.GL_FRAGMENT_SHADER, debugName + ".frag", fragmentSource);
        } catch (RuntimeException e) {
            GL20.glDeleteShader(vertex);
            throw e;
        }

        int program = GL20.glCreateProgram();
        for (int i = 0; i < attributeNames.length; i++) {
            GL20.glBindAttribLocation(program, i, attributeNames[i]);
        }
        GL20.glAttachShader(program, vertex);
        GL20.glAttachShader(program, fragment);
        GL20.glLinkProgram(program);
        int status = GL20.glGetProgrami(program, GL20.GL_LINK_STATUS);
        String log = GL20.glGetProgramInfoLog(program);
        GL20.glDetachShader(program, vertex);
        GL20.glDetachShader(program, fragment);
        GL20.glDeleteShader(vertex);
        GL20.glDeleteShader(fragment);

        if (status == GL11.GL_FALSE) {
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("Shader link failed for '" + debugName + "': " + log);
        }
        if (!log.isBlank()) {
            ClientEntrypoint.LOGGER.warn("Shader link log for '{}': {}", debugName, log.trim());
        }
        return new ShaderProgram(program, debugName);
    }

    private static int compileStage(int type, String label, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        int status = GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS);
        String log = GL20.glGetShaderInfoLog(shader);
        if (status == GL11.GL_FALSE) {
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Shader compile failed for '" + label + "': " + log);
        }
        if (!log.isBlank()) {
            ClientEntrypoint.LOGGER.warn("Shader compile log for '{}': {}", label, log.trim());
        }
        return shader;
    }

    public void use() {
        GL20.glUseProgram(programId);
    }

    public void setInt(String name, int value) {
        int location = location(name);
        if (location >= 0) {
            GL20.glUniform1i(location, value);
        }
    }

    public void setMatrix4f(String name, Matrix4f matrix) {
        int location = location(name);
        if (location < 0) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buffer = stack.mallocFloat(16);
            matrix.get(buffer);
            GL20.glUniformMatrix4fv(location, false, buffer);
        }
    }

    private int location(String name) {
        return uniformLocations.computeIfAbsent(name, key -> {
            int location = GL20.glGetUniformLocation(programId, key);
            if (location < 0) {
                ClientEntrypoint.LOGGER.warn("Uniform '{}' not found in program '{}'.", key, debugName);
            }
            return location;
        });
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        GL20.glDeleteProgram(programId);
    }
}
