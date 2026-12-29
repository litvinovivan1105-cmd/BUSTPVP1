package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WaypointManager {
    private record Waypoint(String name, String dimension, int x, int y, int z) {}
    private static final List<Waypoint> POINTS = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-waypoints.txt");

    private WaypointManager() {}

    public static void register() {
        load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.trim().toLowerCase(Locale.ROOT).startsWith(".wp")) return true;
            return !handleChat(message, MinecraftClient.getInstance());
        });
        WorldRenderEvents.AFTER_ENTITIES.register(WaypointManager::render);
    }

    private static boolean handleChat(String message, MinecraftClient client) {
        String[] args = message.trim().split("\\s+");
        if (args.length < 2 || args[1].equalsIgnoreCase("help")) {
            reply(client, "Команды: .wp add <имя>, .wp list, .wp remove <имя>");
            return true;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> {
                if (client.player == null || client.world == null || args.length < 3) {
                    reply(client, "Использование: .wp add <имя> (нужно находиться в мире)");
                    return true;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                BlockPos pos = client.player.getBlockPos();
                POINTS.removeIf(point -> point.name().equalsIgnoreCase(name));
                POINTS.add(new Waypoint(name, client.world.getRegistryKey().getValue().toString(),
                    pos.getX(), pos.getY(), pos.getZ()));
                save();
                reply(client, "Точка сохранена: " + name + " (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")");
            }
            case "list" -> {
                if (POINTS.isEmpty()) reply(client, "Сохранённых точек пока нет.");
                else POINTS.forEach(point -> reply(client, point.name() + ": " + point.x() + " " + point.y() + " " + point.z()));
            }
            case "remove" -> {
                if (args.length < 3) {
                    reply(client, "Использование: .wp remove <имя>");
                    return true;
                }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
                boolean removed = POINTS.removeIf(point -> point.name().equalsIgnoreCase(name));
                if (removed) {
                    save();
                    reply(client, "Точка удалена: " + name);
                } else reply(client, "Точка не найдена: " + name);
            }
            default -> reply(client, "Неизвестная команда. Напиши .wp help");
        }
        return true;
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ModuleManager.ClientModule module = ModuleManager.getModule("Waypoints");
        if (module == null || !module.enabled() || client.player == null || client.world == null || POINTS.isEmpty()) return;
        String dimension = client.world.getRegistryKey().getValue().toString();
        try (var scope = context.worldRenderer().startDrawingGizmos()) {
            for (Waypoint point : POINTS) {
                if (!point.dimension().equals(dimension)) continue;
                double distance = client.player.squaredDistanceTo(point.x() + 0.5, point.y(), point.z() + 0.5);
                if (distance > 256.0 * 256.0) continue;
                Box marker = new Box(point.x() + 0.2, point.y(), point.z() + 0.2,
                    point.x() + 0.8, point.y() + 2.0, point.z() + 0.8);
                GizmoDrawing.box(marker, DrawStyle.stroked(0xFFB58CFF, 2.0F));
                GizmoDrawing.box(new Box(point.x(), point.y(), point.z(),
                    point.x() + 1.0, point.y() + 0.08, point.z() + 1.0),
                    DrawStyle.stroked(0xFF8FE388, 1.5F));
            }
        }
    }

    private static void load() {
        POINTS.clear();
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE)) {
                String[] p = line.split("\\t", 5);
                if (p.length != 5) continue;
                try {
                    POINTS.add(new Waypoint(p[0], p[1], Integer.parseInt(p[2]),
                        Integer.parseInt(p[3]), Integer.parseInt(p[4])));
                } catch (NumberFormatException ignored) {}
            }
        } catch (IOException ignored) {}
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            List<String> lines = POINTS.stream().map(p -> p.name().replace("\\t", " ")
                + "\\t" + p.dimension() + "\\t" + p.x() + "\\t" + p.y() + "\\t" + p.z()).toList();
            Files.write(FILE, lines);
        } catch (IOException ignored) {}
    }

    private static void reply(MinecraftClient client, String message) {
        if (client.player != null) client.player.sendMessage(Text.literal("§b[BUSTPVP] §f" + message), false);
    }
}
