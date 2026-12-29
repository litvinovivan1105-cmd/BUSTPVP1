package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class ConfigManager {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-configs");

    private ConfigManager() {}

    public static void register() {
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String trimmed = message.trim();
            if (!trimmed.toLowerCase(Locale.ROOT).startsWith(".config")) return true;
            return !handle(trimmed, MinecraftClient.getInstance());
        });
    }

    private static boolean handle(String message, MinecraftClient client) {
        String[] args = message.split("\\s+", 3);
        if (args.length < 2 || args[1].equalsIgnoreCase("help")) {
            reply(client, "Команды: .config save <имя>, .config load <имя>, .config list");
            return true;
        }
        try {
            Files.createDirectories(DIRECTORY);
            switch (args[1].toLowerCase(Locale.ROOT)) {
                case "save" -> {
                    if (args.length < 3) { reply(client, "Использование: .config save <имя>"); return true; }
                    String name = safeName(args[2]);
                    Properties properties = new Properties();
                    for (ModuleManager.ClientModule module : ModuleManager.all()) {
                        properties.setProperty(module.name(), Boolean.toString(module.enabled()));
                    }
                    try (var writer = Files.newBufferedWriter(DIRECTORY.resolve(name + ".properties"))) {
                        properties.store(writer, "BUSTPVP configuration");
                    }
                    reply(client, "Конфиг сохранён: " + name);
                }
                case "load" -> {
                    if (args.length < 3) { reply(client, "Использование: .config load <имя>"); return true; }
                    String name = safeName(args[2]);
                    Path file = DIRECTORY.resolve(name + ".properties");
                    if (!Files.exists(file)) { reply(client, "Конфиг не найден: " + name); return true; }
                    Properties properties = new Properties();
                    try (var reader = Files.newBufferedReader(file)) { properties.load(reader); }
                    for (ModuleManager.ClientModule module : ModuleManager.all()) {
                        String value = properties.getProperty(module.name());
                        if (value != null) module.setEnabled(Boolean.parseBoolean(value));
                    }
                    ModuleManager.saveStates();
                    reply(client, "Конфиг загружен: " + name);
                }
                case "list" -> {
                    try (var files = Files.list(DIRECTORY)) {
                        var names = files.filter(path -> path.getFileName().toString().endsWith(".properties"))
                            .map(path -> path.getFileName().toString().replaceFirst("\\.properties$", ""))
                            .sorted().toList();
                        reply(client, names.isEmpty() ? "Сохранённых конфигов нет." : "Конфиги: " + String.join(", ", names));
                    }
                }
                default -> reply(client, "Неизвестная команда. Напиши .config help");
            }
        } catch (IOException exception) {
            reply(client, "Не удалось обработать конфиг: " + exception.getMessage());
        } catch (IllegalArgumentException exception) {
            reply(client, "Недопустимое имя конфига.");
        }
        return true;
    }

    private static String safeName(String value) {
        String name = value.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
        if (name.isEmpty() || name.length() > 40) throw new IllegalArgumentException();
        return name;
    }

    private static void reply(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal("§b[BUSTPVP] §f" + message), false);
    }
}
