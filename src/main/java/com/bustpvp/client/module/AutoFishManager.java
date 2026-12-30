package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.sound.SoundEvents;

public final class AutoFishManager {
    private static int recastDelay;
    private static boolean waitingToRecast;

    private AutoFishManager() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoFishManager::tick);
    }

    private static void tick(MinecraftClient client) {
        var module = ModuleManager.getModule("AutoFish");
        if (module == null || !module.enabled() || client.player == null
            || client.interactionManager == null || client.currentScreen != null) {
            waitingToRecast = false;
            recastDelay = 0;
            return;
        }

        if (!client.player.getMainHandStack().isOf(Items.FISHING_ROD)) {
            // Do not leave a delayed cast queued while the player changes hotbar slots.
            waitingToRecast = false;
            recastDelay = 0;
            return;
        }

        var hook = client.player.fishHook;
        if (hook != null && hook.isTouchingWater()
            && hook.getVelocity().y < -0.04 && !waitingToRecast) {
            if (ModuleSettings.bool("AutoFish", "soundAlert", false)) {
                client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.3F);
            }
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            waitingToRecast = true;
            recastDelay = (int) ModuleSettings.number("AutoFish", "recastDelay", 10);
            return;
        }

        if (hook == null && waitingToRecast) {
            if (!ModuleSettings.bool("AutoFish", "autoRecast", true)) {
                waitingToRecast = false;
                recastDelay = 0;
                return;
            }
            if (recastDelay > 0) {
                recastDelay--;
            } else {
                client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                waitingToRecast = false;
            }
        }
    }
}
