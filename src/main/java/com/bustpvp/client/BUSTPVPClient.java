package com.bustpvp.client;

import com.bustpvp.client.gui.ClickGui;
import com.bustpvp.client.module.ModuleManager;
import com.bustpvp.client.module.EntityEspRenderer;
import com.bustpvp.client.module.HudOverlayRenderer;
import com.bustpvp.client.module.WaypointManager;
import com.bustpvp.client.module.ConfigManager;
import com.bustpvp.client.module.AutoGGManager;
import com.bustpvp.client.module.AutoFishManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BUSTPVPClient implements ClientModInitializer {
    public static final String NAME = "BUSTPVP";
    public static final String VERSION = "0.1.0";

    private KeyBinding openMenu;
    private final KeyBinding[] commandKeys = new KeyBinding[10];
    private List<String> commands = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        ModuleManager.registerDefaults();
        ModuleManager.loadStates();
        EntityEspRenderer.register();
        HudOverlayRenderer.register();
        WaypointManager.register();
        ConfigManager.register();
        AutoGGManager.register();
        AutoFishManager.register();
        loadCommands();
        BindManager.load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String trimmed = message.trim().toLowerCase(Locale.ROOT);
            if (trimmed.equals(".bind") || trimmed.startsWith(".bind ")) {
                return !BindManager.handleChat(message, net.minecraft.client.MinecraftClient.getInstance());
            }
            return true;
        });

        openMenu = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "key.bustpvp.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC
            )
        );

        for (int i = 0; i < commandKeys.length; i++) {
            int key = GLFW.GLFW_KEY_F6 + i;
            commandKeys[i] = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                    "key.bustpvp.command_slot_" + (i + 1),
                    InputUtil.Type.KEYSYM,
                    key,
                    KeyBinding.Category.MISC
                )
            );
        }

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGui());
                } else if (client.currentScreen instanceof ClickGui) {
                    client.setScreen(null);
                }
            }

            if (client.player != null && client.getNetworkHandler() != null && client.currentScreen == null) {
                for (int i = 0; i < commandKeys.length; i++) {
                    while (commandKeys[i].wasPressed()) {
                        if (i < commands.size()) {
                            String command = commands.get(i).trim();
                            if (!command.isEmpty()) {
                                if (command.startsWith("/")) command = command.substring(1);
                                client.getNetworkHandler().sendChatCommand(command);
                            }
                        }
                    }
                }
            }

            BindManager.tick(client);
            ModuleManager.onClientTick(client);
        });
    }

    private void loadCommands() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-commands.txt");
        try {
            if (Files.notExists(file)) {
                List<String> defaults = List.of(
                    "/spawn", "/home", "/sethome", "/tpa", "/tpaccept",
                    "/msg", "/r", "/kit", "/warp", "/help"
                );
                Files.write(file, defaults);
            }
            commands = new ArrayList<>(Files.readAllLines(file));
            while (commands.size() < 10) commands.add("");
            if (commands.size() > 10) commands = new ArrayList<>(commands.subList(0, 10));
        } catch (IOException exception) {
            commands = new ArrayList<>(List.of("", "", "", "", "", "", "", "", "", ""));
        }
    }
}
