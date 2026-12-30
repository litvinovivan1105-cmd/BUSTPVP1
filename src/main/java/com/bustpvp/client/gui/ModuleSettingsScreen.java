package com.bustpvp.client.gui;

import com.bustpvp.client.module.ModuleManager.ClientModule;
import com.bustpvp.client.module.ModuleSettings;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Per-module settings panel. Left click toggles/cycles values; sliders follow the pointer. */
public final class ModuleSettingsScreen extends Screen {
    private final ClientModule module;
    private static final int WIDTH = 360;
    private static final int ROW_HEIGHT = 38;
    private static final int ACCENT = 0xFF9B6CFF;
    private static final int PANEL = 0xF0181721;
    private static final int ROW = 0xFF292635;
    private static final int TEXT = 0xFFF1EFF8;
    private static final int MUTED = 0xFF9995A8;

    public ModuleSettingsScreen(ClientModule module) {
        super(Text.literal("BUSTPVP - " + module.russianName()));
        this.module = module;
    }

    private int left() { return (width - WIDTH) / 2; }
    private int top() { return (height - 300) / 2; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = left(), y = top();
        var settings = ModuleSettings.forModule(module.name());
        int height = Math.min(390, 78 + settings.size() * ROW_HEIGHT);
        context.fill(x, y, x + WIDTH, y + height, PANEL);
        context.fill(x, y, x + WIDTH, y + 3, ACCENT);
        context.drawText(textRenderer, module.russianName(), x + 14, y + 13, TEXT, false);
        context.drawText(textRenderer, "НАСТРОЙКИ МОДУЛЯ", x + 14, y + 31, MUTED, false);
        if (settings.isEmpty()) {
            context.drawText(textRenderer, "Для этого модуля настройки не заданы.", x + 14, y + 60, MUTED, false);
        }
        int rowY = y + 55;
        for (ModuleSettings.Setting setting : settings) {
            context.fill(x + 10, rowY, x + WIDTH - 10, rowY + 32, ROW);
            context.drawText(textRenderer, setting.label(), x + 18, rowY + 5, TEXT, false);
            String value = switch (setting.kind()) {
                case TOGGLE -> setting.booleanValue() ? "ВКЛ" : "ВЫКЛ";
                case MODE -> setting.modeValue();
                case SLIDER -> String.format(java.util.Locale.ROOT, "%.1f", setting.numberValue());
            };
            context.drawText(textRenderer, value, x + WIDTH - 105, rowY + 5, ACCENT, false);
            if (setting.kind() == ModuleSettings.Kind.SLIDER) {
                int bx = x + 18, ex = x + WIDTH - 18, by = rowY + 23;
                context.fill(bx, by, ex, by + 3, 0xFF454252);
                double ratio = (setting.numberValue() - setting.min()) / Math.max(0.0001, setting.max() - setting.min());
                context.fill(bx, by, bx + (int)((ex - bx) * ratio), by + 3, ACCENT);
            }
            rowY += ROW_HEIGHT;
        }
        context.drawText(textRenderer, "ЛКМ: изменить  •  ESC: назад", x + 14, y + height - 17, MUTED, false);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int x = left(), y = top();
        int rowY = y + 55;
        for (ModuleSettings.Setting setting : ModuleSettings.forModule(module.name())) {
            if (click.x() >= x + 10 && click.x() <= x + WIDTH - 10
                && click.y() >= rowY && click.y() <= rowY + 32) {
                switch (setting.kind()) {
                    case TOGGLE -> ModuleSettings.toggle(setting);
                    case MODE -> ModuleSettings.cycle(setting);
                    case SLIDER -> {
                        double ratio = (click.x() - (x + 18.0)) / (WIDTH - 36.0);
                        ModuleSettings.setFromRatio(setting, ratio);
                    }
                }
                return true;
            }
            rowY += ROW_HEIGHT;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (client != null) client.setScreen(new ClickGui());
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
