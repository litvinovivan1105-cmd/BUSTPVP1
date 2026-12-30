package com.bustpvp.client;

import com.bustpvp.client.gui.ClickGui;
import com.bustpvp.client.module.ModuleManager;
import com.bustpvp.client.module.ModuleSettings;
import com.bustpvp.client.module.EntityEspRenderer;
import com.bustpvp.client.module.HudOverlayRenderer;
import com.bustpvp.client.module.WaypointManager;
import com.bustpvp.client.module.ConfigManager;
import com.bustpvp.client.module.AutoGGManager;
import com.bustpvp.client.module.AutoFishManager;
import com.bustpvp.client.module.AutoAcceptManager;
import com.bustpvp.client.module.PlayerLists;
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
        ModuleSettings.load();
        EntityEspRenderer.register();
        HudOverlayRenderer.register();
        WaypointManager.register();
        ConfigManager.register();
        AutoGGManager.register();
        AutoFishManager.register();
        AutoAcceptManager.register();
        PlayerLists.load();
        loadCommands();
        BindManager.load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String trimmed = message.trim().toLowerCase(Locale.ROOT);
            if (trimmed.equals(".friend") || trimmed.startsWith(".friend ") || trimmed.equals(".enemy") || trimmed.startsWith(".enemy ")) {\n                return !PlayerLists.handleChat(message);\n            }\n            if (trimmed.equals(".bind") || trimmed.startsWith(".bind ")) {
                return !BindManager.handleChat(message, net.minecraft.client.MinecraftClient.getInstance());
            }
            if (trimmed.equals(".ac") || trimmed.startsWith(".ac ")) {
                return !handleAutoCommand(message);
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

            var commandSlots = ModuleManager.getModule("CommandSlots");
            if (commandSlots != null && commandSlots.enabled()
                && client.player != null && client.getNetworkHandler() != null && client.currentScreen == null) {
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


    private boolean handleAutoCommand(String message) {
        var module = ModuleManager.getModule("AutoCommand");
        var client = net.minecraft.client.MinecraftClient.getInstance();
        if (module == null || !module.enabled()) {
            if (client.player != null) client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §cAutoCommand выключен."), false);
            return true;
        }
        String[] args = message.trim().split("\\s+", 3);
        if (args.length < 2 || args[1].equalsIgnoreCase("help")) {
            sendAutoCommandHelp();
            return true;
        }
        if (args[1].equalsIgnoreCase("list")) {
            if (client.player != null) {
                for (int i = 0; i < commands.size(); i++) {
                    client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §f" + (i + 1) + ". " + (commands.get(i).isBlank() ? "—" : commands.get(i))), false);
                }
            }
            return true;
        }
        if (args[1].equalsIgnoreCase("clear") && args.length >= 3) {
            try {
                int index = Integer.parseInt(args[2].trim());
                if (index < 1 || index > 10) throw new NumberFormatException();
                commands.set(index - 1, "");
                saveCommands();
                if (client.player != null) client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §aСлот очищен."), false);
            } catch (NumberFormatException ignored) {
                sendAutoCommandHelp();
            }
            return true;
        }
        try {
            int slot = Integer.parseInt(args[1]);
            if (slot < 1 || slot > 10 || args.length < 3) throw new NumberFormatException();
            commands.set(slot - 1, args[2].trim());
            saveCommands();
            if (client.player != null) client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §aСлот F" + (slot + 5) + " сохранён."), false);
        } catch (NumberFormatException exception) {
            sendAutoCommandHelp();
        }
        return true;
    }

    private void sendAutoCommandHelp() {
        var client = net.minecraft.client.MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §f.ac <1-10> <команда> | .ac list | .ac clear <1-10>"), false);
        }
    }

    private void saveCommands() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-commands.txt");
        try {
            Files.write(file, commands);
        } catch (IOException ignored) { }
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
