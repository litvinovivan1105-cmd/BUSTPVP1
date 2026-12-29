package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.Identifier;

/** Small configurable HUD overlays for BUSTPVP. */
public final class HudOverlayRenderer {
    private HudOverlayRenderer() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.of("bustpvp", "module_hud"), (draw, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options == null) return;
            var modules = ModuleManager.all();

            ModuleManager.ClientModule watermark = ModuleManager.getModule("Watermark");
            if (watermark != null && watermark.enabled()) {
                draw.fill(8, 8, 112, 27, 0xA8201E2B);
                draw.fill(8, 8, 11, 27, 0xFF9B6CFF);
                draw.drawText(client.textRenderer, "BUSTPVP", 17, 14, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule arrayList = ModuleManager.getModule("ArrayList");
            if (arrayList != null && arrayList.enabled()) {
                int y = 8;
                var active = modules.stream()
                    .filter(ModuleManager.ClientModule::enabled)
                    .filter(m -> !m.name().equals("ArrayList"))
                    .sorted((a, b) -> Integer.compare(
                        client.textRenderer.getWidth(b.russianName()), client.textRenderer.getWidth(a.russianName())))
                    .toList();
                for (var module : active) {
                    int width = client.textRenderer.getWidth(module.russianName());
                    draw.fill(client.getWindow().getScaledWidth() - width - 16, y - 2,
                        client.getWindow().getScaledWidth() - 7, y + 11, 0xA8201E2B);
                    draw.drawText(client.textRenderer, module.russianName(),
                        client.getWindow().getScaledWidth() - width - 12, y, 0xFFBFA0FF, true);
                    y += 13;
                }
            }

            ModuleManager.ClientModule keys = ModuleManager.getModule("Keystrokes");
            if (keys != null && keys.enabled()) {
                int x = 8;
                int y = client.getWindow().getScaledHeight() - 67;
                drawKey(draw, client, "W", x + 22, y, client.options.forwardKey.isPressed());
                drawKey(draw, client, "A", x, y + 22, client.options.leftKey.isPressed());
                drawKey(draw, client, "S", x + 22, y + 22, client.options.backKey.isPressed());
                drawKey(draw, client, "D", x + 44, y + 22, client.options.rightKey.isPressed());
                drawKey(draw, client, "JUMP", x, y + 44, client.options.jumpKey.isPressed(), 66);
            }

            ModuleManager.ClientModule targetHud = ModuleManager.getModule("TargetHUD");
            if (targetHud != null && targetHud.enabled()
                && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target && target.isAlive()) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int y = client.getWindow().getScaledHeight() - 52;
                String label = target.getName().getString() + "  "
                    + String.format(java.util.Locale.ROOT, "%.1f / %.1f HP", target.getHealth(), target.getMaxHealth());
                int width = client.textRenderer.getWidth(label);
                draw.fill(centerX - width / 2 - 8, y - 5, centerX + width / 2 + 8, y + 17, 0xC8201E2B);
                draw.drawCenteredTextWithShadow(client.textRenderer, label, centerX, y, 0xFFFFFFFF);
                int barWidth = Math.min(140, width);
                int barLeft = centerX - barWidth / 2;
                draw.fill(barLeft, y + 12, barLeft + barWidth, y + 15, 0xFF3A303F);
                int healthWidth = (int)(barWidth * Math.max(0.0F, Math.min(1.0F, target.getHealth() / target.getMaxHealth())));
                draw.fill(barLeft, y + 12, barLeft + healthWidth, y + 15, 0xFF8FE388);
            }

            // Direction indicators for players within 128 blocks, positioned just above the crosshair.
            ModuleManager.ClientModule radar = ModuleManager.getModule("PlayerRadar");
            if (radar != null && radar.enabled() && client.world != null) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                var targets = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .filter(player -> client.player.distanceTo(player) <= 128.0F)
                    .sorted((a, b) -> Double.compare(
                        client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit(16)
                    .toList();

                for (var player : targets) {
                    var delta = new net.minecraft.util.math.Vec3d(player.getX() - client.player.getX(), player.getY() - client.player.getY(), player.getZ() - client.player.getZ());
                    double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                    double targetYaw = Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0;
                    double yawDifference = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                        (float) (targetYaw - client.player.getYaw())));
                    double targetPitch = -Math.toDegrees(Math.atan2(
                        player.getEyeY() - client.player.getEyeY(), Math.max(0.001, horizontal)));
                    double pitchDifference = targetPitch - client.player.getPitch();

                    int markerX = centerX + (int) (Math.sin(yawDifference) * 118.0);
                    int markerY = centerY - 38 + (int) Math.max(-24.0, Math.min(24.0, pitchDifference * 1.2));
                    String arrow;
                    if (Math.abs(Math.sin(yawDifference)) < 0.25) {
                        arrow = pitchDifference > 12.0 ? "↓" : pitchDifference < -12.0 ? "↑" : "▲";
                    } else if (Math.sin(yawDifference) < 0.0) {
                        arrow = pitchDifference > 18.0 ? "↙" : pitchDifference < -18.0 ? "↖" : "←";
                    } else {
                        arrow = pitchDifference > 18.0 ? "↘" : pitchDifference < -18.0 ? "↗" : "→";
                    }

                    String distance = String.format(java.util.Locale.ROOT, "%.0fm",
                        client.player.distanceTo(player));
                    int arrowWidth = client.textRenderer.getWidth(arrow);
                    int distanceWidth = client.textRenderer.getWidth(distance);
                    draw.fill(markerX - Math.max(arrowWidth, distanceWidth) / 2 - 4, markerY - 3,
                        markerX + Math.max(arrowWidth, distanceWidth) / 2 + 4, markerY + 23, 0xB8201E2B);
                    draw.drawCenteredTextWithShadow(client.textRenderer, arrow, markerX, markerY, 0xFFFF6B6B);
                    draw.drawCenteredTextWithShadow(client.textRenderer, distance, markerX, markerY + 11, 0xFFFFFFFF);
                }
            }


            // Standalone player direction arrows, independent from PlayerRadar.
            ModuleManager.ClientModule playerArrows = ModuleManager.getModule("PlayerArrows");
            if (playerArrows != null && playerArrows.enabled() && client.world != null) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                var targets = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .filter(player -> client.player.distanceTo(player) <= 128.0F)
                    .sorted((a, b) -> Double.compare(client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit(16).toList();
                for (var player : targets) {
                    var delta = player.getPos().subtract(client.player.getPos());
                    double yaw = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                        (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0 - client.player.getYaw())));
                    int x = centerX + (int)(Math.sin(yaw) * 118.0);
                    String arrow = Math.sin(yaw) < -0.25 ? "←" : Math.sin(yaw) > 0.25 ? "→" : "▲";
                    String distance = String.format(java.util.Locale.ROOT, "%.0fm", client.player.distanceTo(player));
                    draw.drawCenteredTextWithShadow(client.textRenderer, arrow, x, centerY - 42, 0xFFFF7777);
                    draw.drawCenteredTextWithShadow(client.textRenderer, distance, x, centerY - 30, 0xFFFFFFFF);
                }
            }

            ModuleManager.ClientModule coords = ModuleManager.getModule("CoordinatesHUD");
            if (coords != null && coords.enabled()) {
                String value = String.format(java.util.Locale.ROOT, "XYZ: %.1f %.1f %.1f",
                    client.player.getX(), client.player.getY(), client.player.getZ());
                draw.drawText(client.textRenderer, value, 8, 8, 0xFFFFFFFF, true);
            }
            ModuleManager.ClientModule fps = ModuleManager.getModule("FPSHUD");
            if (fps != null && fps.enabled())
                draw.drawText(client.textRenderer, "FPS: " + client.getCurrentFps(), 8, 21, 0xFFFFFFFF, true);

            ModuleManager.ClientModule ping = ModuleManager.getModule("PingHUD");
            if (ping != null && ping.enabled() && client.getNetworkHandler() != null) {
                var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
                if (entry != null) draw.drawText(client.textRenderer, "Ping: " + entry.getLatency() + " ms", 8, 34, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule compass = ModuleManager.getModule("CompassHUD");
            if (compass != null && compass.enabled()) {
                String[] directions = {"Ю", "З", "С", "В"};
                int index = Math.floorMod((int)Math.floor((client.player.getYaw() + 45.0F) / 90.0F), 4);
                draw.drawText(client.textRenderer, "Направление: " + directions[index], 8, 47, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule clock = ModuleManager.getModule("ClockHUD");
            if (clock != null && clock.enabled()) {
                long dayTicks = Math.floorMod(client.world == null ? 0L : client.world.getTimeOfDay(), 24000L);
                long minutes = (dayTicks * 60L / 1000L) % 1440L;
                draw.drawText(client.textRenderer,
                    String.format(java.util.Locale.ROOT, "Время мира: %02d:%02d", minutes / 60L, minutes % 60L),
                    8, 60, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule speedometer = ModuleManager.getModule("Speedometer");
            if (speedometer != null && speedometer.enabled()) {
                var velocity = client.player.getVelocity();
                double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
                draw.drawText(client.textRenderer,
                    String.format(java.util.Locale.ROOT, "Скорость: %.2f блок/с", speed),
                    8, 73, 0xFFFFFFFF, true);
            }

            // Standalone player direction arrows, independent from PlayerRadar.
            ModuleManager.ClientModule playerArrows = ModuleManager.getModule("PlayerArrows");
            if (playerArrows != null && playerArrows.enabled() && client.world != null) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                var targets = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .filter(player -> client.player.distanceTo(player) <= 128.0F)
                    .sorted((a, b) -> Double.compare(client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit(16).toList();
                for (var player : targets) {
                    var delta = player.getPos().subtract(client.player.getPos());
                    double yaw = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                        (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0 - client.player.getYaw())));
                    int x = centerX + (int)(Math.sin(yaw) * 118.0);
                    String arrow = Math.sin(yaw) < -0.25 ? "←" : Math.sin(yaw) > 0.25 ? "→" : "▲";
                    String distance = String.format(java.util.Locale.ROOT, "%.0fm", client.player.distanceTo(player));
                    draw.drawCenteredTextWithShadow(client.textRenderer, arrow, x, centerY - 42, 0xFFFF7777);
                    draw.drawCenteredTextWithShadow(client.textRenderer, distance, x, centerY - 30, 0xFFFFFFFF);
                }
            }

            ModuleManager.ClientModule coords = ModuleManager.getModule("CoordinatesHUD");
            if (coords != null && coords.enabled()) {
                String value = String.format(java.util.Locale.ROOT, "XYZ: %.1f %.1f %.1f", client.player.getX(), client.player.getY(), client.player.getZ());
                draw.drawText(client.textRenderer, value, 8, 8, 0xFFFFFFFF, true);
            }
            ModuleManager.ClientModule fps = ModuleManager.getModule("FPSHUD");
            if (fps != null && fps.enabled()) draw.drawText(client.textRenderer, "FPS: " + client.getCurrentFps(), 8, 21, 0xFFFFFFFF, true);

            ModuleManager.ClientModule ping = ModuleManager.getModule("PingHUD");
            if (ping != null && ping.enabled() && client.getNetworkHandler() != null) {
                var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
                if (entry != null) draw.drawText(client.textRenderer, "Ping: " + entry.getLatency() + " ms", 8, 34, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule compass = ModuleManager.getModule("CompassHUD");
            if (compass != null && compass.enabled()) {
                String[] directions = {"Ю", "З", "С", "В"};
                int index = Math.floorMod((int)Math.floor((client.player.getYaw() + 45.0F) / 90.0F), 4);
                draw.drawText(client.textRenderer, "Направление: " + directions[index], 8, 47, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule clock = ModuleManager.getModule("ClockHUD");
            if (clock != null && clock.enabled()) {
                long dayTicks = Math.floorMod(client.world == null ? 0L : client.world.getTimeOfDay(), 24000L);
                long minutes = (dayTicks * 60L / 1000L) % 1440L;
                draw.drawText(client.textRenderer, String.format(java.util.Locale.ROOT, "Время мира: %02d:%02d", minutes / 60L, minutes % 60L), 8, 60, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule speedometer = ModuleManager.getModule("Speedometer");
            if (speedometer != null && speedometer.enabled()) {
                var velocity = client.player.getVelocity();
                double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
                draw.drawText(client.textRenderer, String.format(java.util.Locale.ROOT, "Скорость: %.2f блок/с", speed), 8, 73, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule potionHud = ModuleManager.getModule("PotionHUD");
            if (potionHud != null && potionHud.enabled() && !client.player.getStatusEffects().isEmpty()) {
                int x = 8;
                int y = client.getWindow().getScaledHeight() - 92;
                for (var effect : client.player.getStatusEffects()) {
                    String effectName = effect.getEffectType().value().getName().getString();
                    if (effect.getAmplifier() > 0) effectName += " " + (effect.getAmplifier() + 1);
                    int totalSeconds = Math.max(0, effect.getDuration()) / 20;
                    String duration = String.format(java.util.Locale.ROOT, "%d:%02d",
                        totalSeconds / 60, totalSeconds % 60);
                    String label = effectName + "  " + duration;
                    int width = client.textRenderer.getWidth(label);
                    draw.fill(x - 4, y - 2, x + width + 5, y + 12, 0xA8201E2B);
                    draw.drawText(client.textRenderer, label, x, y, 0xFFD9C7FF, true);
                    y -= 14;
                }
            }

            ModuleManager.ClientModule armor = ModuleManager.getModule("ArmorHUD");
            if (armor != null && armor.enabled()) {
                int y = client.getWindow().getScaledHeight() - 76;
                for (var slot : new net.minecraft.entity.EquipmentSlot[] { net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET }) {
                    ItemStack stack = client.player.getEquippedStack(slot);
                    if (!stack.isEmpty()) {
                        int remaining = stack.getMaxDamage() == 0 ? 100
                            : (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage();
                        draw.drawText(client.textRenderer, stack.getName().getString() + " " + remaining + "%",
                            8, y, 0xFFFFFFFF, true);
                        y -= 12;
                    }
                }
            }

            ModuleManager.ClientModule totems = ModuleManager.getModule("TotemHUD");
            if (totems != null && totems.enabled()) {
                int count = 0;
                for (ItemStack stack : client.player.getInventory().getMainStacks()) {
                    if (stack.isOf(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
                }
                if (client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
                    count += client.player.getOffHandStack().getCount();
                }
                draw.drawText(client.textRenderer, "Totems: " + count, 8,
                    client.getWindow().getScaledHeight() - 18, 0xFFFFD56A, true);
            }
        });
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext draw, MinecraftClient client,
                                String label, int x, int y, boolean pressed) {
        drawKey(draw, client, label, x, y, pressed, 20);
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext draw, MinecraftClient client,
                                String label, int x, int y, boolean pressed, int width) {
        draw.fill(x, y, x + width, y + 19, pressed ? 0xFF7652C8 : 0xA8201E2B);
        draw.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2, y + 6, 0xFFFFFFFF);
    }
}
