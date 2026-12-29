package com.bustpvp.client;

import com.bustpvp.client.module.ModuleManager;
import com.bustpvp.client.module.ModuleManager.ClientModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class BindManager {
    private static final Map<String, Integer> BINDS = new HashMap<>();
    private static final Map<String, Boolean> PRESSED = new HashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-binds.txt");

    private BindManager() {}

    public static void load() {
        BINDS.clear();
        PRESSED.clear();
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE)) {
                int split = line.indexOf('=');
                if (split <= 0) continue;
                String moduleName = line.substring(0, split).trim();
                int key = parseKey(line.substring(split + 1).trim());
                if (ModuleManager.getModule(moduleName) != null && key >= 0) {
                    BINDS.put(moduleName.toLowerCase(Locale.ROOT), key);
                }
            }
        } catch (IOException ignored) {
            // Bindings remain empty if the config cannot be read.
        }
    }

    public static boolean handleChat(String message, MinecraftClient client) {
        String trimmed = message.trim();
        if (!(trimmed.equalsIgnoreCase(".bind") || trimmed.toLowerCase(Locale.ROOT).startsWith(".bind "))) return false;
        String[] args = trimmed.split("\\s+");
        if (args.length == 1) {
            reply(client, "Использование: .bind <модуль> <кнопка> | .bind list | .bind clear <модуль>");
            return true;
        }
        if (args[1].equalsIgnoreCase("list")) {
            if (BINDS.isEmpty()) {
                reply(client, "Биндов пока нет.");
            } else {
                BINDS.forEach((name, key) -> reply(client, name + " = " + keyName(key)));
            }
            return true;
        }
        if (args[1].equalsIgnoreCase("clear")) {
            if (args.length < 3) {
                reply(client, "Использование: .bind clear <модуль>");
                return true;
            }
            String name = args[2].toLowerCase(Locale.ROOT);
            if (BINDS.remove(name) == null) {
                reply(client, "Для этого модуля бинд не найден.");
            } else {
                PRESSED.remove(name);
                save();
                reply(client, "Бинд удалён: " + args[2]);
            }
            return true;
        }
        if (args.length < 3) {
            reply(client, "Укажи клавишу: .bind " + args[1] + " R");
            return true;
        }

        ClientModule module = ModuleManager.getModule(args[1]);
        if (module == null) {
            reply(client, "Модуль не найден: " + args[1] + ". Напиши .bind list");
            return true;
        }
        int key = parseKey(args[2]);
        if (key < 0) {
            reply(client, "Неизвестная клавиша: " + args[2]);
            return true;
        }
        String name = module.name().toLowerCase(Locale.ROOT);
        BINDS.put(name, key);
        PRESSED.remove(name);
        save();
        reply(client, "Бинд установлен: " + module.name() + " = " + keyName(key));
        return true;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null || !client.isWindowFocused()) {
            PRESSED.replaceAll((name, wasDown) -> false);
            return;
        }
        long window = client.getWindow().getHandle();
        BINDS.forEach((name, key) -> {
            boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
            boolean wasDown = PRESSED.getOrDefault(name, false);
            if (down && !wasDown) {
                ClientModule module = ModuleManager.getModule(name);
                if (module != null) module.toggle();
            }
            PRESSED.put(name, down);
        });
    }

    private static int parseKey(String name) {
        String key = name.trim().toUpperCase(Locale.ROOT);
        if (key.length() == 1 && key.charAt(0) >= 'A' && key.charAt(0) <= 'Z') {
            return GLFW.GLFW_KEY_A + key.charAt(0) - 'A';
        }
        if (key.length() == 1 && key.charAt(0) >= '0' && key.charAt(0) <= '9') {
            return key.charAt(0) == '0' ? GLFW.GLFW_KEY_0 : GLFW.GLFW_KEY_1 + key.charAt(0) - '1';
        }
        if (key.matches("F([1-9]|1[0-9]|2[0-5])")) {
            return GLFW.GLFW_KEY_F1 + Integer.parseInt(key.substring(1)) - 1;
        }
        return switch (key) {
            case "SPACE" -> GLFW.GLFW_KEY_SPACE;
            case "SHIFT", "LSHIFT" -> GLFW.GLFW_KEY_LEFT_SHIFT;
            case "RSHIFT" -> GLFW.GLFW_KEY_RIGHT_SHIFT;
            case "CTRL", "CONTROL", "LCTRL" -> GLFW.GLFW_KEY_LEFT_CONTROL;
            case "RCTRL" -> GLFW.GLFW_KEY_RIGHT_CONTROL;
            case "ALT", "LALT" -> GLFW.GLFW_KEY_LEFT_ALT;
            case "RALT" -> GLFW.GLFW_KEY_RIGHT_ALT;
            case "TAB" -> GLFW.GLFW_KEY_TAB;
            case "CAPSLOCK" -> GLFW.GLFW_KEY_CAPS_LOCK;
            case "INSERT" -> GLFW.GLFW_KEY_INSERT;
            case "DELETE", "DEL" -> GLFW.GLFW_KEY_DELETE;
            case "HOME" -> GLFW.GLFW_KEY_HOME;
            case "END" -> GLFW.GLFW_KEY_END;
            case "PAGEUP" -> GLFW.GLFW_KEY_PAGE_UP;
            case "PAGEDOWN" -> GLFW.GLFW_KEY_PAGE_DOWN;
            case "UP" -> GLFW.GLFW_KEY_UP;
            case "DOWN" -> GLFW.GLFW_KEY_DOWN;
            case "LEFT" -> GLFW.GLFW_KEY_LEFT;
            case "RIGHT" -> GLFW.GLFW_KEY_RIGHT;
            default -> -1;
        };
    }

    private static String keyName(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return String.valueOf((char) ('A' + key - GLFW.GLFW_KEY_A));
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return String.valueOf((char) ('0' + key - GLFW.GLFW_KEY_0));
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        return switch (key) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "SHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "CTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            default -> "KEY_" + key;
        };
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            var lines = BINDS.entrySet().stream()
                .map(entry -> ModuleManager.getModule(entry.getKey()).name() + "=" + keyName(entry.getValue()))
                .toList();
            Files.write(FILE, lines);
        } catch (IOException ignored) {
            // The current session still keeps its bindings.
        }
    }

    private static void reply(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal("§b[BUSTPVP] §f" + message), false);
    }
}
