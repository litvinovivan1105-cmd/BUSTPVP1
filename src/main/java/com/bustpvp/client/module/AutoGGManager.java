package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;

public final class AutoGGManager {
    private static long lastSentTick = Long.MIN_VALUE;
    private static final String[] VICTORY_WORDS = {
        "won", "winner", "victory", "побед", "выиграл", "выиграли", "победил", "победили"
    };

    private AutoGGManager() {}

    public static void register() {
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) ->
            check(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
            check(message.getString()));
    }

    private static void check(String message) {
        var module = ModuleManager.getModule("AutoGG");
        MinecraftClient client = MinecraftClient.getInstance();
        if (module == null || !module.enabled() || client.player == null
            || client.getNetworkHandler() == null || client.world == null) return;

        String normalized = message.toLowerCase(Locale.ROOT);
        boolean victory = false;
        for (String word : VICTORY_WORDS) {
            if (normalized.contains(word)) {
                victory = true;
                break;
            }
        }
        if (!victory) return;

        long tick = client.world.getTime();
        long delay = (long) ModuleSettings.number("AutoGG", "delayTicks", 0);
        if (lastSentTick != Long.MIN_VALUE && tick - lastSentTick < delay) return;
        if (tick == lastSentTick) return;

        String outgoing = switch (ModuleSettings.mode("AutoGG", "message", "GG")) {
            case "EZ" -> "EZ";
            case "WP" -> "WP";
            case "Good game" -> "Good game";
            default -> "GG";
        };
        lastSentTick = tick;
        client.getNetworkHandler().sendChatMessage(outgoing);
    }
}
