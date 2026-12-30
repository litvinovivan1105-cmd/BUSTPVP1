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
            // SkyShader: lightweight night-sky star overlay. The actual world sky
            // renderer is not replaced; stars are drawn in the upper screen region.
            ModuleManager.ClientModule skyShader = ModuleManager.getModule("SkyShader");
            if (skyShader != null && skyShader.enabled() && client.world != null
                && ModuleSettings.bool("SkyShader", "stars", true)) {
                long dayTime = Math.floorMod(client.world.getTimeOfDay(), 24000L);
                boolean night = dayTime >= 13000L && dayTime <= 23000L;
                if (night) {
                    int width = client.getWindow().getScaledWidth();
                    int height = client.getWindow().getScaledHeight();
                    double brightness = ModuleSettings.number("SkyShader", "brightness", 1.0);
                    String preset = ModuleSettings.mode("SkyShader", "preset", "Реалистичное");
                    int starColor = switch (preset) {
                        case "Фантазия" -> 0xFFBFA8FF;
                        case "Закат" -> 0xFFFFD0A0;
                        case "Космос" -> 0xFF8FDFFF;
                        default -> 0xFFE8E8FF;
                    };
                    int alpha = Math.max(35, Math.min(255, (int)(180 * brightness)));
                    starColor = (alpha << 24) | (starColor & 0x00FFFFFF);
                    int count = Math.max(24, Math.min(110, width * height / 9500));
                    for (int i = 0; i < count; i++) {
                        int hash = i * 1103515245 + 12345;
                        int x = Math.floorMod(hash, Math.max(1, width));
                        int y = Math.floorMod(hash >>> 8, Math.max(1, height * 3 / 5));
                        int size = (i % 11 == 0) ? 2 : 1;
                        draw.fill(x, y, x + size, y + size, starColor);
                    }
                }
            }


            // Crosshair: configurable reticle drawn over the vanilla crosshair.
            ModuleManager.ClientModule crosshair = ModuleManager.getModule("Crosshair");
            if (crosshair != null && crosshair.enabled()) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                int length = (int) ModuleSettings.number("Crosshair", "length", 6);
                int thickness = (int) ModuleSettings.number("Crosshair", "thickness", 2);
                int gap = (int) ModuleSettings.number("Crosshair", "gap", 3);
                String style = ModuleSettings.mode("Crosshair", "style", "Крест");
                String colorMode = ModuleSettings.mode("Crosshair", "color", "Белый");
                int color = switch (colorMode) {
                    case "Фиолетовый" -> 0xFFB58CFF;
                    case "Красный" -> 0xFFFF6262;
                    case "Зелёный" -> 0xFF78E08F;
                    case "Голубой" -> 0xFF69D8FF;
                    default -> 0xFFFFFFFF;
                };
                if (style.equals("Точка")) {
                    int dotSize = Math.max(2, thickness);
                    drawCrosshairPart(draw, centerX - dotSize / 2, centerY - dotSize / 2,
                        dotSize, dotSize, color, ModuleSettings.bool("Crosshair", "outline", true));
                } else {
                    drawCrosshairPart(draw, centerX - length - gap, centerY - thickness / 2,
                        length, thickness, color, ModuleSettings.bool("Crosshair", "outline", true));
                    drawCrosshairPart(draw, centerX + gap, centerY - thickness / 2,
                        length, thickness, color, ModuleSettings.bool("Crosshair", "outline", true));
                    drawCrosshairPart(draw, centerX - thickness / 2, centerY - length - gap,
                        thickness, length, color, ModuleSettings.bool("Crosshair", "outline", true));
                    drawCrosshairPart(draw, centerX - thickness / 2, centerY + gap,
                        thickness, length, color, ModuleSettings.bool("Crosshair", "outline", true));
                    if (style.equals("Крест с точкой")) {
                        int dotSize = Math.max(2, thickness);
                        drawCrosshairPart(draw, centerX - dotSize / 2, centerY - dotSize / 2,
                            dotSize, dotSize, color, ModuleSettings.bool("Crosshair", "outline", true));
                    }
                }
            }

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
                double scale = ModuleSettings.number("Keystrokes", "scale", 1.0);
                int unit = Math.max(1, (int)Math.round(20 * scale));
                int gap = Math.max(1, (int)Math.round(2 * scale));
                int x = 8;
                int y = client.getWindow().getScaledHeight() - (int)Math.round(67 * scale);
                drawKey(draw, client, "W", x + unit + gap, y, client.options.forwardKey.isPressed(), unit, unit);
                drawKey(draw, client, "A", x, y + unit + gap, client.options.leftKey.isPressed(), unit, unit);
                drawKey(draw, client, "S", x + unit + gap, y + unit + gap, client.options.backKey.isPressed(), unit, unit);
                drawKey(draw, client, "D", x + (unit + gap) * 2, y + unit + gap, client.options.rightKey.isPressed(), unit, unit);
                drawKey(draw, client, "JUMP", x, y + (unit + gap) * 2,
                    client.options.jumpKey.isPressed(), unit * 3 + gap * 2, unit);
                if (ModuleSettings.bool("Keystrokes", "showMouse", true)) {
                    int mouseY = y + (unit + gap) * 3;
                    int mouseWidth = (unit * 3 + gap * 2 - gap) / 2;
                    drawKey(draw, client, "LMB", x, mouseY, client.options.attackKey.isPressed(), mouseWidth, unit);
                    drawKey(draw, client, "RMB", x + mouseWidth + gap, mouseY,
                        client.options.useKey.isPressed(), mouseWidth, unit);
                }
            }

            ModuleManager.ClientModule targetHud = ModuleManager.getModule("TargetHUD");
            if (targetHud != null && targetHud.enabled()
                && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity target && target.isAlive()) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int y = client.getWindow().getScaledHeight() - 52;
                String label = target.getName().getString();
                if (ModuleSettings.bool("TargetHUD", "showHealth", true)) {
                    label += String.format(java.util.Locale.ROOT, "  %.1f / %.1f HP",
                        target.getHealth(), target.getMaxHealth());
                }
                if (ModuleSettings.bool("TargetHUD", "showDistance", true)) {
                    label += String.format(java.util.Locale.ROOT, "  %.1fm", client.player.distanceTo(target));
                }
                int width = client.textRenderer.getWidth(label);
                boolean showBar = ModuleSettings.bool("TargetHUD", "showBar", true);
                int panelBottom = showBar ? y + 17 : y + 11;
                draw.fill(centerX - width / 2 - 8, y - 5, centerX + width / 2 + 8, panelBottom, 0xC8201E2B);
                draw.drawCenteredTextWithShadow(client.textRenderer, label, centerX, y, 0xFFFFFFFF);
                if (showBar) {
                    int barWidth = Math.min(140, width);
                    int barLeft = centerX - barWidth / 2;
                    draw.fill(barLeft, y + 12, barLeft + barWidth, y + 15, 0xFF3A303F);
                    int healthWidth = (int)(barWidth * Math.max(0.0F,
                        Math.min(1.0F, target.getHealth() / target.getMaxHealth())));
                    draw.fill(barLeft, y + 12, barLeft + healthWidth, y + 15, 0xFF8FE388);
                }
            }

            // Direction indicators for players within 128 blocks, positioned just above the crosshair.
            ModuleManager.ClientModule radar = ModuleManager.getModule("PlayerRadar");
            if (radar != null && radar.enabled() && client.world != null) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                var targets = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .filter(player -> client.player.distanceTo(player) <= ModuleSettings.number("PlayerRadar", "range", 128))
                    .sorted((a, b) -> Double.compare(
                        client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit((long) ModuleSettings.number("PlayerRadar", "maxPlayers", 16))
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

                    boolean showDistance = ModuleSettings.bool("PlayerRadar", "showDistance", true);
                    String distance = showDistance ? String.format(java.util.Locale.ROOT, "%.0fm",
                        client.player.distanceTo(player)) : "";
                    int arrowWidth = client.textRenderer.getWidth(arrow);
                    int distanceWidth = showDistance ? client.textRenderer.getWidth(distance) : 0;
                    int panelBottom = showDistance ? markerY + 23 : markerY + 12;
                    draw.fill(markerX - Math.max(arrowWidth, distanceWidth) / 2 - 4, markerY - 3,
                        markerX + Math.max(arrowWidth, distanceWidth) / 2 + 4, panelBottom, 0xB8201E2B);
                    draw.drawCenteredTextWithShadow(client.textRenderer, arrow, markerX, markerY, 0xFFFF6B6B);
                    if (showDistance) draw.drawCenteredTextWithShadow(client.textRenderer, distance, markerX, markerY + 11, 0xFFFFFFFF);
                }
            }


            // Standalone player direction arrows, independent from PlayerRadar.
            ModuleManager.ClientModule playerArrows = ModuleManager.getModule("PlayerArrows");
            if (playerArrows != null && playerArrows.enabled() && client.world != null) {
                int centerX = client.getWindow().getScaledWidth() / 2;
                int centerY = client.getWindow().getScaledHeight() / 2;
                var targets = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .filter(player -> client.player.distanceTo(player) <= ModuleSettings.number("PlayerArrows", "range", 128))
                    .sorted((a, b) -> Double.compare(client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit((long) ModuleSettings.number("PlayerArrows", "maxPlayers", 16)).toList();
                for (var player : targets) {
                    var delta = new net.minecraft.util.math.Vec3d(player.getX() - client.player.getX(), player.getY() - client.player.getY(), player.getZ() - client.player.getZ());
                    double yaw = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                        (float)(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0 - client.player.getYaw())));
                    int x = centerX + (int)(Math.sin(yaw) * 118.0);
                    String arrow = Math.sin(yaw) < -0.25 ? "←" : Math.sin(yaw) > 0.25 ? "→" : "▲";
                    draw.drawCenteredTextWithShadow(client.textRenderer, arrow, x, centerY - 42, 0xFFFF7777);
                    if (ModuleSettings.bool("PlayerArrows", "showDistance", true)) {
                        String distance = String.format(java.util.Locale.ROOT, "%.0fm", client.player.distanceTo(player));
                        draw.drawCenteredTextWithShadow(client.textRenderer, distance, x, centerY - 30, 0xFFFFFFFF);
                    }
                }
            }

            // 2D tracers: lines from the lower screen edge toward nearby targets.
            ModuleManager.ClientModule tracers = ModuleManager.getModule("Tracers");
            if (tracers != null && tracers.enabled() && client.world != null) {
                int width = client.getWindow().getScaledWidth();
                int height = client.getWindow().getScaledHeight();
                int originX = width / 2;
                int originY = height - 4;
                double range = ModuleSettings.number("Tracers", "range", 128);
                int playerTracerColor = switch (ModuleSettings.mode("Tracers", "color", "Фиолетовый")) {
                    case "Красный" -> 0xFFFF5555;
                    case "Зелёный" -> 0xFF55FF77;
                    case "Голубой" -> 0xFF55CCFF;
                    case "Белый" -> 0xFFFFFFFF;
                    default -> 0xFFB58CFF;
                };
                if (ModuleSettings.bool("Tracers", "players", true)) {
                    for (var player : client.world.getPlayers()) {
                        if (player == client.player || !player.isAlive()
                            || client.player.distanceTo(player) > range) continue;
                        double yaw = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                            (float)(Math.toDegrees(Math.atan2(player.getZ() - client.player.getZ(),
                                player.getX() - client.player.getX())) - 90.0 - client.player.getYaw())));
                        int targetX = originX + (int)(Math.sin(yaw) * Math.min(width * 0.42,
                            Math.max(24, client.player.distanceTo(player) * 2.0)));
                        int targetY = height / 2 + (int)Math.max(-height * 0.30,
                            Math.min(height * 0.30, (client.player.getEyeY() - player.getEyeY()) * 5.0));
                        drawHudLine(draw, originX, originY, targetX, targetY, playerTracerColor);
                    }
                }
                if (ModuleSettings.bool("Tracers", "items", false)) {
                    for (var entity : client.world.getEntities()) {
                        if (!(entity instanceof net.minecraft.entity.ItemEntity) || entity.isRemoved()
                            || client.player.distanceTo(entity) > range) continue;
                        double yaw = Math.toRadians(net.minecraft.util.math.MathHelper.wrapDegrees(
                            (float)(Math.toDegrees(Math.atan2(entity.getZ() - client.player.getZ(),
                                entity.getX() - client.player.getX())) - 90.0 - client.player.getYaw())));
                        int targetX = originX + (int)(Math.sin(yaw) * Math.min(width * 0.42,
                            Math.max(24, client.player.distanceTo(entity) * 2.0)));
                        drawHudLine(draw, originX, originY, targetX, height / 2, 0xFFFFD45C);
                    }
                }
            }

            // NameTags HUD list: readable player tags with health and distance.
            ModuleManager.ClientModule nameTags = ModuleManager.getModule("NameTags");
            if (nameTags != null && nameTags.enabled() && client.world != null) {
                int y = 34;
                double scale = ModuleSettings.number("NameTags", "scale", 1.0);
                var nearbyPlayers = client.world.getPlayers().stream()
                    .filter(player -> player != client.player && player.isAlive())
                    .sorted((a, b) -> Double.compare(client.player.distanceTo(a), client.player.distanceTo(b)))
                    .limit(12).toList();
                for (var player : nearbyPlayers) {
                    String label = player.getName().getString();
                    if (ModuleSettings.bool("NameTags", "showHealth", true)) {
                        label += String.format(java.util.Locale.ROOT, "  %.1f❤", player.getHealth());
                    }
                    if (ModuleSettings.bool("NameTags", "showDistance", true)) {
                        label += String.format(java.util.Locale.ROOT, "  %.0fm", client.player.distanceTo(player));
                    }
                    int textWidth = (int)(client.textRenderer.getWidth(label) * scale);
                    int right = client.getWindow().getScaledWidth() - 8;
                    int rowHeight = Math.max(12, (int)(12 * scale));
                    draw.fill(right - textWidth - 8, y - 2, right + 2, y + rowHeight, 0xB8201E2B);
                    draw.fill(right - textWidth - 8, y - 2, right - textWidth - 6, y + rowHeight, 0xFFB58CFF);
                    draw.drawText(client.textRenderer, label, right - textWidth - 4, y,
                        0xFFFFFFFF, true);
                    y += rowHeight + 3;
                }
            }

            ModuleManager.ClientModule coords = ModuleManager.getModule("CoordinatesHUD");
            if (coords != null && coords.enabled()) {
                boolean rounded = ModuleSettings.mode("CoordinatesHUD", "format", "XYZ").equals("Округлённые блоки");
                StringBuilder value = new StringBuilder();
                appendCoordinate(value, "X", client.player.getX(), rounded, ModuleSettings.bool("CoordinatesHUD", "showX", true));
                appendCoordinate(value, "Y", client.player.getY(), rounded, ModuleSettings.bool("CoordinatesHUD", "showY", true));
                appendCoordinate(value, "Z", client.player.getZ(), rounded, ModuleSettings.bool("CoordinatesHUD", "showZ", true));
                if (ModuleSettings.bool("CoordinatesHUD", "showDirection", true)) {
                    if (!value.isEmpty()) value.append("  ");
                    value.append(switch (client.player.getHorizontalFacing()) { case NORTH -> "С"; case SOUTH -> "Ю"; case EAST -> "В"; case WEST -> "З"; default -> "?"; });
                }
                if (!value.isEmpty()) draw.drawText(client.textRenderer, value.toString(), 8, 8, 0xFFFFFFFF, true);
            }
            ModuleManager.ClientModule fps = ModuleManager.getModule("FPSHUD");
            if (fps != null && fps.enabled())
                draw.drawText(client.textRenderer, (ModuleSettings.bool("FPSHUD", "showLabel", true) ? "FPS: " : "")
                    + client.getCurrentFps(), 8, 21, hudColor("FPSHUD"), true);

            ModuleManager.ClientModule ping = ModuleManager.getModule("PingHUD");
            if (ping != null && ping.enabled() && client.getNetworkHandler() != null) {
                var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
                if (entry != null) draw.drawText(client.textRenderer,
                    (ModuleSettings.bool("PingHUD", "showLabel", true) ? "Ping: " : "") + entry.getLatency() + " ms",
                    8, 34, hudColor("PingHUD"), true);
            }

            ModuleManager.ClientModule compass = ModuleManager.getModule("CompassHUD");
            if (compass != null && compass.enabled()) {
                String[] directions = ModuleSettings.mode("CompassHUD", "style", "Русский").equals("Английский")
                    ? new String[] {"S", "W", "N", "E"}
                    : ModuleSettings.mode("CompassHUD", "style", "Русский").equals("Краткий")
                        ? new String[] {"↓", "←", "↑", "→"} : new String[] {"Ю", "З", "С", "В"};
                float yaw = client.player.getYaw();
                int index = Math.floorMod((int)Math.floor((yaw + 45.0F) / 90.0F), 4);
                String compassText = (ModuleSettings.bool("CompassHUD", "showLabel", true) ? "Направление: " : "") + directions[index];
                if (ModuleSettings.bool("CompassHUD", "showDegrees", true)) {
                    int degrees = Math.floorMod(Math.round(yaw), 360);
                    compassText += " (" + degrees + "°)";
                }
                draw.drawText(client.textRenderer, compassText, 8, 47, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule clock = ModuleManager.getModule("ClockHUD");
            if (clock != null && clock.enabled()) {
                boolean showSeconds = ModuleSettings.bool("ClockHUD", "showSeconds", true);
                boolean showLabel = ModuleSettings.bool("ClockHUD", "showLabel", true);
                boolean twelveHour = ModuleSettings.mode("ClockHUD", "timeFormat", "24 часа").equals("12 часов");
                int hour;
                int minute;
                int second;
                String label;
                if (ModuleSettings.mode("ClockHUD", "clockType", "Игровое").equals("Реальное")) {
                    var now = java.time.LocalTime.now();
                    hour = now.getHour();
                    minute = now.getMinute();
                    second = now.getSecond();
                    label = "Время: ";
                } else {
                    long dayTicks = Math.floorMod(client.world == null ? 0L : client.world.getTimeOfDay(), 24000L);
                    long minutes = (dayTicks * 60L / 1000L) % 1440L;
                    hour = (int)(minutes / 60L);
                    minute = (int)(minutes % 60L);
                    second = (int)(dayTicks * 3L / 1000L % 60L);
                    label = "Время мира: ";
                }
                String suffix = "";
                if (twelveHour) {
                    suffix = hour < 12 ? " AM" : " PM";
                    hour = hour % 12;
                    if (hour == 0) hour = 12;
                }
                String time = showSeconds
                    ? String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", hour, minute, second)
                    : String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute);
                draw.drawText(client.textRenderer, (showLabel ? label : "") + time + suffix,
                    8, 60, 0xFFFFFFFF, true);
            }

            ModuleManager.ClientModule speedometer = ModuleManager.getModule("Speedometer");
            if (speedometer != null && speedometer.enabled()) {
                var velocity = client.player.getVelocity();
                double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
                boolean kmh = ModuleSettings.mode("Speedometer", "unit", "Блок/с").equals("Км/ч");
                double displayedSpeed = speed * (kmh ? 3.6 : 1.0);
                String format = ModuleSettings.mode("Speedometer", "precision", "Два знака").equals("Целые")
                    ? "%.0f %s" : "%.2f %s";
                String unit = kmh ? "км/ч" : "блок/с";
                String speedText = String.format(java.util.Locale.ROOT, format, displayedSpeed, unit);
                if (ModuleSettings.bool("Speedometer", "showLabel", true)) speedText = "Скорость: " + speedText;
                draw.drawText(client.textRenderer, speedText, 8, 73, 0xFFFFFFFF, true);
                if (ModuleSettings.bool("Speedometer", "showVerticalSpeed", false)) {
                    double verticalSpeed = velocity.y * 20.0 * (kmh ? 3.6 : 1.0);
                    String verticalText = String.format(java.util.Locale.ROOT, format, verticalSpeed, unit);
                    if (ModuleSettings.bool("Speedometer", "showLabel", true)) verticalText = "По вертикали: " + verticalText;
                    draw.drawText(client.textRenderer, verticalText, 8, 86, 0xFFFFFFFF, true);
                }
            }

                        ModuleManager.ClientModule potionHud = ModuleManager.getModule("PotionHUD");
            if (potionHud != null && potionHud.enabled() && !client.player.getStatusEffects().isEmpty()) {
                int x = 8;
                int y = client.getWindow().getScaledHeight() - 92;
                for (var effect : client.player.getStatusEffects()) {
                    String label = effect.getEffectType().value().getName().getString();
                    if (ModuleSettings.bool("PotionHUD", "showAmplifier", true) && effect.getAmplifier() > 0) {
                        label += " " + (effect.getAmplifier() + 1);
                    }
                    if (ModuleSettings.bool("PotionHUD", "showDuration", true)) {
                        int totalSeconds = Math.max(0, effect.getDuration()) / 20;
                        String duration = String.format(java.util.Locale.ROOT, "%d:%02d",
                            totalSeconds / 60, totalSeconds % 60);
                        label += "  " + duration;
                    }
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
                        String armorLabel = "";
                        if (ModuleSettings.bool("ArmorHUD", "showName", true)) armorLabel = stack.getName().getString();
                        if (ModuleSettings.bool("ArmorHUD", "showDurability", true)) {
                            if (!armorLabel.isEmpty()) armorLabel += " ";
                            armorLabel += stack.getMaxDamage() == 0 ? "∞" : remaining + "%";
                        }
                        if (!armorLabel.isEmpty()) draw.drawText(client.textRenderer, armorLabel, 8, y, 0xFFFFFFFF, true);
                        y -= 12;
                    } else if (ModuleSettings.bool("ArmorHUD", "showEmptySlots", false)) {
                        String slotName = switch (slot) {
                            case HEAD -> "Голова";
                            case CHEST -> "Нагрудник";
                            case LEGS -> "Поножи";
                            case FEET -> "Ботинки";
                            default -> "Слот";
                        };
                        draw.drawText(client.textRenderer, slotName + ": пусто", 8, y, 0xFF888888, true);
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
                String totemLabel = (ModuleSettings.bool("TotemHUD", "showLabel", true) ? "Totems: " : "") + count;
                int totemColor = switch (ModuleSettings.mode("TotemHUD", "color", "Золотой")) {
                    case "Фиолетовый" -> 0xFFB58CFF;
                    case "Белый" -> 0xFFFFFFFF;
                    case "Зелёный" -> 0xFF78E08F;
                    default -> 0xFFFFD56A;
                };
                draw.drawText(client.textRenderer, totemLabel, 8,
                    client.getWindow().getScaledHeight() - 18, totemColor, true);
            }

            ModuleManager.ClientModule toolTip = ModuleManager.getModule("AutoToolTip");
            ItemStack heldStack = client.player.getMainHandStack();
            if (toolTip != null && toolTip.enabled() && !heldStack.isEmpty()) {
                String details = heldStack.getName().getString() + " x" + heldStack.getCount();
                if (heldStack.getMaxDamage() > 0) {
                    int durability = (heldStack.getMaxDamage() - heldStack.getDamage()) * 100
                        / heldStack.getMaxDamage();
                    details += "  Прочность: " + durability + "%";
                }
                int width = client.textRenderer.getWidth(details);
                int x = (client.getWindow().getScaledWidth() - width) / 2;
                int y = client.getWindow().getScaledHeight() - 42;
                draw.fill(x - 5, y - 3, x + width + 5, y + 11, 0xA8201E2B);
                draw.drawText(client.textRenderer, details, x, y, 0xFFFFFFFF, true);
            }
        });
    }

    private static void appendCoordinate(StringBuilder value, String axis, double coordinate,
                                         boolean rounded, boolean visible) {
        if (!visible) return;
        if (!value.isEmpty()) value.append("  ");
        value.append(axis).append(": ");
        value.append(rounded ? (int)Math.floor(coordinate)
            : String.format(java.util.Locale.ROOT, "%.1f", coordinate));
    }

    private static int hudColor(String moduleName) {
        return switch (ModuleSettings.mode(moduleName, "color", "Белый")) {
            case "Фиолетовый" -> 0xFFB58CFF;
            case "Зелёный" -> 0xFF78E08F;
            case "Голубой" -> 0xFF69D8FF;
            case "Красный" -> 0xFFFF6262;
            default -> 0xFFFFFFFF;
        };
    }

    private static void drawCrosshairPart(net.minecraft.client.gui.DrawContext draw,
                                              int x, int y, int width, int height,
                                              int color, boolean outline) {
        if (outline) {
            draw.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xD9000000);
        }
        draw.fill(x, y, x + width, y + height, color);
    }

    private static void drawHudLine(net.minecraft.client.gui.DrawContext draw,
                                    int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps <= 0) {
            draw.fill(x1, y1, x1 + 2, y1 + 2, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int x = (int)Math.round(x1 + (x2 - x1) * t);
            int y = (int)Math.round(y1 + (y2 - y1) * t);
            draw.fill(x, y, x + 2, y + 2, color);
        }
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext draw, MinecraftClient client,
                                String label, int x, int y, boolean pressed) {
        drawKey(draw, client, label, x, y, pressed, 20);
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext draw, MinecraftClient client,
                                String label, int x, int y, boolean pressed, int width) {
        drawKey(draw, client, label, x, y, pressed, width, 19);
    }

    private static void drawKey(net.minecraft.client.gui.DrawContext draw, MinecraftClient client,
                                String label, int x, int y, boolean pressed, int width, int height) {
        draw.fill(x, y, x + width, y + height, pressed ? 0xFF7652C8 : 0xA8201E2B);
        draw.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2,
            y + Math.max(0, (height - 9) / 2), 0xFFFFFFFF);
    }
}
