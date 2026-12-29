package com.bustpvp.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

public final class ModuleManager {
    public enum Category {
        COMBAT("Combat"), VISUALS("Visuals"), MOVEMENT("Movement"),
        PLAYER("Player"), HUD("HUD"), OPTIMIZATION("Optimization"),
        WORLD("World"), MISC("Misc"), CONFIGS("Configs"), SETTINGS("Settings");

        private final String title;
        Category(String title) { this.title = title; }
        public String title() { return title; }
    }

    public static final class ClientModule {
        private final String name;
        private final String description;
        private final Category category;
        private final boolean implemented;
        private boolean enabled;

        private ClientModule(String name, String description, Category category, boolean implemented) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.implemented = implemented;
        }

        public String name() { return name; }
        public String description() { return description; }
        public Category category() { return category; }
        public boolean implemented() { return implemented; }
        public boolean enabled() { return enabled; }

        public void toggle() {
            if (implemented) enabled = !enabled;
        }
    }

    private static final List<ClientModule> MODULES = new ArrayList<>();
    private static double previousGamma = 1.0;
    private static boolean fullbrightApplied;
    private static int antiAfkTicks;

    private ModuleManager() {}

    public static void registerDefaults() {
        if (!MODULES.isEmpty()) return;
        MODULES.add(new ClientModule("Fullbright", "Maximum world brightness", Category.VISUALS, true));
        MODULES.add(new ClientModule("ToggleSprint", "Automatically sprint while moving forward", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("CommandSlots", "10 customizable command hotkeys", Category.MISC, true));
        MODULES.add(new ClientModule("AutoRespawn", "Automatically respawn after death", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoWalk", "Hold forward automatically", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("AutoJump", "Jump automatically while moving", Category.MOVEMENT, true));
        MODULES.add(new ClientModule("AutoEat", "Use food from the main hand when hungry", Category.PLAYER, true));
        MODULES.add(new ClientModule("AntiAFK", "Periodically jump to prevent idle timeout", Category.MISC, true));
    }

    public static List<ClientModule> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<ClientModule> inCategory(Category category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static ClientModule getModule(String name) {
        return MODULES.stream().filter(module -> module.name().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public static void onClientTick(MinecraftClient client) {
        ClientModule fullbright = getModule("Fullbright");
        boolean shouldBeBright = fullbright != null && fullbright.enabled() && client.options != null;
        if (shouldBeBright) {
            if (!fullbrightApplied) {
                previousGamma = client.options.getGamma().getValue();
                fullbrightApplied = true;
            }
            client.options.getGamma().setValue(16.0);
        } else if (fullbrightApplied && client.options != null) {
            client.options.getGamma().setValue(previousGamma);
            fullbrightApplied = false;
        }

        ClientModule toggleSprint = getModule("ToggleSprint");
        ClientModule autoWalk = getModule("AutoWalk");
        ClientModule autoJump = getModule("AutoJump");
        ClientModule autoRespawn = getModule("AutoRespawn");
        ClientModule autoEat = getModule("AutoEat");
        ClientModule antiAfk = getModule("AntiAFK");

        if (client.options != null) {
            boolean walking = autoWalk != null && autoWalk.enabled()
                && client.player != null && client.currentScreen == null;
            boolean physicalForward = InputUtil.isKeyPressed(client.getWindow().getHandle(),
                client.options.forwardKey.getDefaultKey().getCode());
            client.options.forwardKey.setPressed(walking || physicalForward);

            boolean physicalJump = InputUtil.isKeyPressed(client.getWindow().getHandle(),
                client.options.jumpKey.getDefaultKey().getCode());
            boolean jumping = autoJump != null && autoJump.enabled()
                && client.player != null && client.currentScreen == null && client.player.isOnGround();
            boolean antiAfkJump = false;
            if (antiAfk != null && antiAfk.enabled() && client.player != null
                && client.currentScreen == null) {
                antiAfkTicks++;
                if (antiAfkTicks >= 20 * 60 * 4) {
                    antiAfkTicks = 0;
                    antiAfkJump = client.player.isOnGround();
                }
            } else {
                antiAfkTicks = 0;
            }
            client.options.jumpKey.setPressed(physicalJump || jumping || antiAfkJump);

            if (client.player != null) {
                boolean sprint = toggleSprint != null && toggleSprint.enabled()
                    && client.player.forwardSpeed > 0.0F && !client.player.isSneaking();
                if (toggleSprint != null && toggleSprint.enabled()) {
                    client.options.sprintKey.setPressed(sprint);
                }
            }
        }

        if (autoEat != null && autoEat.enabled() && client.player != null
            && client.options != null && client.currentScreen == null
            && client.player.getHungerManager().getFoodLevel() <= 16
            && client.player.getMainHandStack().isFood()) {
            client.options.useKey.setPressed(true);
        } else if (client.options != null) {
            boolean physicalUse = InputUtil.isKeyPressed(client.getWindow().getHandle(),
                client.options.useKey.getDefaultKey().getCode());
            client.options.useKey.setPressed(physicalUse);
        }

        if (autoRespawn != null && autoRespawn.enabled() && client.player != null
            && client.player.isDead() && client.currentScreen == null) {
            client.player.requestRespawn();
        }
    }
}
