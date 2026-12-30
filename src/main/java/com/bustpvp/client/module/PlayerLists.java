package com.bustpvp.client.module;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/** Persistent friend/enemy name lists managed with simple chat commands. */
public final class PlayerLists {
    private static final Set<String> FRIENDS = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private static final Set<String> ENEMIES = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    private static final Path FRIEND_FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-friends.txt");
    private static final Path ENEMY_FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-enemies.txt");

    private PlayerLists() { }

    public static void load() {
        read(FRIEND_FILE, FRIENDS);
        read(ENEMY_FILE, ENEMIES);
    }

    private static void read(Path file, Set<String> target) {
        target.clear();
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file)) {
                String name = line.trim();
                if (!name.isEmpty() && name.length() <= 16) target.add(name);
            }
        } catch (IOException ignored) { }
    }

    private static void save(Path file, Set<String> source) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, source);
        } catch (IOException ignored) { }
    }

    public static boolean isFriend(String name) { return FRIENDS.contains(name); }
    public static boolean isEnemy(String name) { return ENEMIES.contains(name); }

    /** Returns true when a local list command was handled and should not be sent to the server. */
    public static boolean handleChat(String message) {
        String[] args = message.trim().split("\\s+", 3);
        if (args.length == 0) return false;
        boolean friend = args[0].equalsIgnoreCase(".friend");
        boolean enemy = args[0].equalsIgnoreCase(".enemy");
        if (!friend && !enemy) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        ModuleManager.ClientModule module = ModuleManager.getModule(friend ? "FriendList" : "EnemyList");
        if (module == null || !module.enabled()) {
            tell(client, "§cМодуль " + (friend ? "FriendList" : "EnemyList") + " выключен.");
            return true;
        }
        Set<String> list = friend ? FRIENDS : ENEMIES;
        Path file = friend ? FRIEND_FILE : ENEMY_FILE;
        String kind = friend ? "друзей" : "противников";
        if (args.length == 1 || args[1].equalsIgnoreCase("help")) {
            tell(client, "§f." + (friend ? "friend" : "enemy") + " add <ник> | remove <ник> | list");
            return true;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> {
                if (args.length < 3 || !validName(args[2])) {
                    tell(client, "§cУкажи корректный ник (1–16 символов).");
                } else {
                    String name = args[2].trim();
                    list.add(name);
                    save(file, list);
                    tell(client, "§a" + name + " добавлен(а) в список " + kind + ".");
                }
            }
            case "remove", "del", "delete" -> {
                if (args.length < 3) {
                    tell(client, "§cУкажи ник для удаления.");
                } else if (list.remove(args[2].trim())) {
                    save(file, list);
                    tell(client, "§aЗапись удалена.");
                } else tell(client, "§eТакого ника нет в списке.");
            }
            case "list" -> tell(client, list.isEmpty() ? "§eСписок пуст." : "§f" + kind + ": §b" + String.join("§7, §b", list));
            default -> tell(client, "§fИспользуй add, remove или list.");
        }
        return true;
    }

    private static boolean validName(String name) {
        return name.matches("[A-Za-z0-9_]{1,16}");
    }

    private static void tell(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal("§b[BUSTPVP] §f" + message), false);
    }
}
