package com.example.voxelrender.client.input;

import com.example.voxelrender.client.ClientConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Registers the F8 debug toggle. The binding is the only input this mod owns.
 */
public final class DebugKeybinds {
    private static final String KEY_CATEGORY = "category.voxelrender.debug";

    private static KeyBinding toggleDebugCubes;

    private DebugKeybinds() {
    }

    public static void register() {
        toggleDebugCubes = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.voxelrender.toggle_debug_cubes",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                KEY_CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleDebugCubes.wasPressed()) {
                ClientConfig.toggleDebugCubes();
            }
        });
    }
}
