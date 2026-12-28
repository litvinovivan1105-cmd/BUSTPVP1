
package com.bustpvp.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ClickGui extends Screen {

    public ClickGui() {
        super(Text.literal("BUSTPVP"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int background = 0xEE101018;
        int panel = 0xFF191923;
        int accent = 0xFF8B5CFF;
        int white = 0xFFFFFFFF;

        context.fill(
            centerX - 180, centerY - 120,
            centerX + 180, centerY + 120,
            background
        );

        context.fill(
            centerX - 180, centerY - 120,
            centerX - 65, centerY + 120,
            panel
        );

        context.drawText(
            this.textRenderer,
            "BUSTPVP",
            centerX - 165,
            centerY - 100,
            accent,
            false
        );

        String[] categories = {
            "Combat",
            "Visuals",
            "Movement",
            "Player",
            "HUD",
            "Optimization",
            "World",
            "Misc",
            "Settings"
        };

        for (int i = 0; i < categories.length; i++) {
            context.drawText(
                this.textRenderer,
                categories[i],
                centerX - 155,
                centerY - 65 + i * 20,
                white,
                false
            );
        }

        context.drawText(
            this.textRenderer,
            "Welcome to BUSTPVP",
            centerX - 45,
            centerY - 90,
            accent,
            false
        );

        context.drawText(
            this.textRenderer,
            "Minecraft 1.21.11",
            centerX - 45,
            centerY - 70,
            white,
            false
        );

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
