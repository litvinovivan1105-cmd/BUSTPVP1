package com.bustpvp.client;

import com.bustpvp.client.gui.ClickGui;
import com.bustpvp.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class BUSTPVPClient implements ClientModInitializer {
    public static final String NAME = "Pulse";
    public static final String VERSION = "0.1.0";

    private KeyBinding openMenu;

    @Override
    public void onInitializeClient() {
        ModuleManager.registerDefaults();

        openMenu = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "key.pulse.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGui());
                } else if (client.currentScreen instanceof ClickGui) {
                    client.setScreen(null);
                }
            }
            ModuleManager.onClientTick(client);
        });
    }
}
