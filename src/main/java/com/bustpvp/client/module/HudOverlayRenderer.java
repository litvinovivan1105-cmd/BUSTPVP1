package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
                        client.textRenderer.getWidth(b.name()), client.textRenderer.getWidth(a.name())))
                    .toList();
                for (var module : active) {
                    int width = client.textRenderer.getWidth(module.name());
                    draw.fill(client.getWindow().getScaledWidth() - width - 16, y - 2,
                        client.getWindow().getScaledWidth() - 7, y + 11, 0xA8201E2B);
                    draw.drawText(client.textRenderer, module.name(),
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

            ModuleManager.ClientModule armor = ModuleManager.getModule("ArmorHUD");
            if (armor != null && armor.enabled()) {
                int y = client.getWindow().getScaledHeight() - 76;
                for (int slot = 3; slot >= 0; slot--) {
                    ItemStack stack = client.player.getInventory().getArmorStack(slot);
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
