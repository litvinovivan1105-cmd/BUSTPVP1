package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;

public final class AutoAcceptManager {
    private static long lastAcceptedTick = Long.MIN_VALUE;

    private AutoAcceptManager() {}

    public static void register() {
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, timestamp) ->
            check(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
            check(message.getString()));
    }

    private static void check(String rawMessage) {
        MinecraftClient client = MinecraftClient.getInstance();
        var module = ModuleManager.getModule("AutoAccept");
        if (module == null || !module.enabled() || client.player == null
            || client.getNetworkHandler() == null || client.world == null) return;

        String message = rawMessage.toLowerCase(Locale.ROOT);
        boolean request = message.contains("wants to teleport to you")
            || message.contains("has requested to teleport to you")
            || message.contains("requested to teleport to you")
            || message.contains("просит телепортироваться к вам")
            || message.contains("хочет телепортироваться к вам")
            || message.contains("хочет к вам телепортироваться")
            || message.contains("просит вас телепортироваться")
            || message.contains("запрос на телепортацию");

        if (!request) return;
        long tick = client.world.getTime();
        if (tick - lastAcceptedTick < 40) return;
        lastAcceptedTick = tick;
        client.getNetworkHandler().sendChatCommand("tpaccept");
    }
}
