package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;

public final class AutoAcceptManager {
    private static long lastAcceptedTick = Long.MIN_VALUE;

    private AutoAcceptManager() {}

    public static void register() {
        ModuleSettings.load();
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
        boolean tpaHere = message.contains("wants you to teleport to them")
            || message.contains("просит телепортировать вас к нему")
            || message.contains("хочет, чтобы вы телепортировались к нему");
        boolean tpa = message.contains("wants to teleport to you")
            || message.contains("has requested to teleport to you")
            || message.contains("requested to teleport to you")
            || message.contains("просит телепортироваться к вам")
            || message.contains("хочет телепортироваться к вам")
            || message.contains("хочет к вам телепортироваться")
            || message.contains("просит вас телепортироваться")
            || message.contains("запрос на телепортацию");

        var settings = ModuleSettings.forModule("AutoAccept");
        String requestMode = settings.stream().filter(s -> s.key().equals("requestMode"))
            .map(ModuleSettings.Setting::modeValue).findFirst().orElse("Только TPA");
        boolean acceptedType = tpa || (requestMode.equals("TPA и TPAHere") && tpaHere);
        if (!acceptedType) return;

        long tick = client.world.getTime();
        // World time can restart after reconnecting or changing dimensions/worlds.
        // Reset the cooldown instead of blocking AutoAccept with an old tick value.
        if (lastAcceptedTick != Long.MIN_VALUE && tick < lastAcceptedTick) {
            lastAcceptedTick = Long.MIN_VALUE;
        }
        int delay = (int) settings.stream().filter(s -> s.key().equals("delayTicks"))
            .mapToDouble(ModuleSettings.Setting::numberValue).findFirst().orElse(40);
        if (tick == lastAcceptedTick) return;
        if (lastAcceptedTick != Long.MIN_VALUE && tick - lastAcceptedTick < delay) return;

        lastAcceptedTick = tick;
        client.getNetworkHandler().sendChatCommand("tpaccept");

        boolean notify = settings.stream().filter(s -> s.key().equals("notify"))
            .map(ModuleSettings.Setting::booleanValue).findFirst().orElse(true);
        if (notify) {
            client.player.sendMessage(net.minecraft.text.Text.literal("§b[BUSTPVP] §fЗапрос телепортации принят"), false);
        }
    }
}
