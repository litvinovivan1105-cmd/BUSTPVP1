package com.bustpvp.client.gui;

import com.bustpvp.client.module.ModuleManager;
import com.bustpvp.client.module.ModuleManager.Category;
import com.bustpvp.client.module.ModuleManager.ClientModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final int PANEL_WIDTH = 470;
    private static final int PANEL_HEIGHT = 420;
    private static final int SIDEBAR_WIDTH = 126;

    private Category selectedCategory = Category.COMBAT;
    private int moduleScroll;
    private String searchQuery = "";
    private boolean searchFocused;
    private float animationProgress;
    private static int ACCENT = 0xFF9B6CFF;
    private static final int[] ACCENT_PALETTE = {0xFF9B6CFF, 0xFF54C7B5, 0xFFFFA45B, 0xFF63A7FF, 0xFFFF6F91};
    private static int accentIndex;
    private static final int TEXT = 0xFFF1EFF8;
    private static final int MUTED = 0xFF9995A8;
    private static final int PANEL = 0xF0181721;
    private static final int SIDEBAR = 0xF0201E2B;
    private static final int ROW = 0xFF292635;
    private static final int ENABLED = 0xFF7652C8;

    public ClickGui() {
        super(Text.literal("BUSTPVP"));
    }

    private int left() { return (width - PANEL_WIDTH) / 2; }
    private int top() { return (height - PANEL_HEIGHT) / 2; }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int x = left();
        boolean animate = ModuleManager.getModule("MenuAnimations") != null
            && ModuleManager.getModule("MenuAnimations").enabled();
        animationProgress = animate ? Math.min(1.0F, animationProgress + 0.12F) : 1.0F;
        int y = top() + (animate ? Math.round((1.0F - animationProgress) * 14.0F) : 0);

        context.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, PANEL);
        context.fill(x, y, x + SIDEBAR_WIDTH, y + PANEL_HEIGHT, SIDEBAR);
        context.fill(x, y, x + PANEL_WIDTH, y + 3, ACCENT);

        context.drawText(textRenderer, "BUSTPVP", x + 15, y + 14, ACCENT, false);
        context.drawText(textRenderer, "CLIENT  0.1.0", x + 93, y + 15, MUTED, false);

        int categoryY = y + 43;
        for (Category category : Category.values()) {
            boolean active = category == selectedCategory;
            int itemY = categoryY;
            if (active) {
                context.fill(x + 9, itemY - 4, x + SIDEBAR_WIDTH - 9, itemY + 14, 0xFF393047);
                context.fill(x + 9, itemY - 4, x + 12, itemY + 14, ACCENT);
            }
            context.drawText(textRenderer, category.russianTitle(), x + 19, itemY, active ? TEXT : MUTED, false);
            categoryY += 21;
        }

        int contentX = x + SIDEBAR_WIDTH + 17;
        context.drawText(textRenderer, selectedCategory.title(), contentX, y + 43, TEXT, false);
        int searchX = x + PANEL_WIDTH - 150;
        context.fill(searchX, y + 38, x + PANEL_WIDTH - 16, y + 57, searchFocused ? 0xFF40364F : ROW);
        context.drawText(textRenderer, searchQuery.isEmpty() ? "Поиск модулей..." : searchQuery,
            searchX + 6, y + 44, searchQuery.isEmpty() ? MUTED : TEXT, false);
        context.drawText(textRenderer, "RIGHT SHIFT  •  OPEN / CLOSE", x + PANEL_WIDTH - 184, y + 15, MUTED, false);

        int moduleY = y + 69 - moduleScroll;
        var modules = ModuleManager.inCategory(selectedCategory).stream()
            .filter(module -> searchQuery.isEmpty()
                || module.name().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT))
                || module.russianName().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT)))
            .toList();
        context.enableScissor(contentX, y + 64, x + PANEL_WIDTH - 16, y + PANEL_HEIGHT - 25);
        if (modules.isEmpty()) {
            context.drawText(textRenderer, "No modules in this category yet.", contentX, moduleY + 7, MUTED, false);
        } else {
            for (ClientModule module : modules) {
                int rowTop = moduleY - 5;
                context.fill(contentX, rowTop, x + PANEL_WIDTH - 16, rowTop + 34, ROW);
                context.drawText(textRenderer, module.russianName(), contentX + 9, rowTop + 6, TEXT, false);
                context.drawText(textRenderer, module.implemented() ? module.russianDescription() : "Скоро", contentX + 9, rowTop + 19, MUTED, false);

                int toggleX = x + PANEL_WIDTH - 49;
                int toggleColor = module.enabled() ? ENABLED : 0xFF454252;
                context.fill(toggleX, rowTop + 10, toggleX + 25, rowTop + 23, toggleColor);
                int knobX = module.enabled() ? toggleX + 14 : toggleX + 2;
                context.fill(knobX, rowTop + 12, knobX + 9, rowTop + 21, 0xFFFFFFFF);
                moduleY += 40;
            }
        }
        context.disableScissor();

        context.drawText(textRenderer, "BUSTPVP CLIENT", x + 13, y + PANEL_HEIGHT - 17, MUTED, false);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int x = left();
        int y = top();

        // Right-click a module to open its individual Dimasik-style settings.
        if (click.button() == 1) {
            int contentX = x + SIDEBAR_WIDTH + 17;
            int moduleY = y + 69 - moduleScroll;
            for (ClientModule module : ModuleManager.inCategory(selectedCategory).stream()
                .filter(item -> searchQuery.isEmpty()
                    || item.name().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT))
                    || item.russianName().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT)))
                .toList()) {
                int rowTop = moduleY - 5;
                if (mouseX >= contentX && mouseX <= x + PANEL_WIDTH - 16
                    && mouseY >= rowTop && mouseY <= rowTop + 34) {
                    if (client != null) client.setScreen(new ModuleSettingsScreen(module));
                    return true;
                }
                moduleY += 40;
            }
            return super.mouseClicked(click, doubled);
        }
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mouseY = click.y();
        int x = left();
        int y = top();

        ClientModule colorSettings = ModuleManager.getModule("ColorSettings");
        if (colorSettings != null && colorSettings.enabled()
            && mouseY >= y && mouseY <= y + 4 && mouseX >= x && mouseX <= x + PANEL_WIDTH) {
            accentIndex = (accentIndex + 1) % ACCENT_PALETTE.length;
            ACCENT = ACCENT_PALETTE[accentIndex];
            return true;
        }

        if (mouseX >= x && mouseX <= x + SIDEBAR_WIDTH && mouseY >= y + 39 && mouseY <= y + 39 + Category.values().length * 21) {
            int index = (int) ((mouseY - (y + 39)) / 21);
            if (index >= 0 && index < Category.values().length) {
                selectedCategory = Category.values()[index];
                moduleScroll = 0;
                return true;
            }
        }

        int searchX = x + PANEL_WIDTH - 150;
        if (mouseX >= searchX && mouseX <= x + PANEL_WIDTH - 16
            && mouseY >= y + 38 && mouseY <= y + 57) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        int contentX = x + SIDEBAR_WIDTH + 17;
        int moduleY = y + 69 - moduleScroll;
        for (ClientModule module : ModuleManager.inCategory(selectedCategory).stream()
            .filter(module -> searchQuery.isEmpty()
                || module.name().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT))
                || module.russianName().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT)))
            .toList()) {
            int rowTop = moduleY - 5;
            if (mouseX >= contentX && mouseX <= x + PANEL_WIDTH - 16
                && mouseY >= rowTop && mouseY <= rowTop + 34) {
                module.toggle();
                return true;
            }
            moduleY += 40;
        }

        return super.mouseClicked(click, doubled);
    }


    @Override
    public boolean charTyped(CharInput input) {
        if (searchFocused && input.isValidChar() && searchQuery.length() < 40) {
            searchQuery += input.asString();
            moduleScroll = 0;
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                moduleScroll = 0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (!searchQuery.isEmpty()) searchQuery = "";
                else searchFocused = false;
                moduleScroll = 0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int x = left();
        int y = top();
        int contentX = x + SIDEBAR_WIDTH + 17;
        if (mouseX >= contentX && mouseX <= x + PANEL_WIDTH - 16
            && mouseY >= y + 64 && mouseY <= y + PANEL_HEIGHT - 25) {
            int visibleHeight = PANEL_HEIGHT - 64 - 25;
            int contentHeight = (int) ModuleManager.inCategory(selectedCategory).stream()
                .filter(module -> searchQuery.isEmpty()
                    || module.name().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT))
                    || module.russianName().toLowerCase(java.util.Locale.ROOT).contains(searchQuery.toLowerCase(java.util.Locale.ROOT)))
                .count() * 40;
            int maxScroll = Math.max(0, contentHeight - visibleHeight);
            moduleScroll = Math.max(0, Math.min(maxScroll, moduleScroll - (int) (verticalAmount * 40)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
