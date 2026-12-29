package com.bustpvp.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.MinecraftClient;

public final class ModuleManager {
    public enum Category {
        COMBAT("Combat"),
        VISUALS("Visuals"),
        MOVEMENT("Movement"),
        PLAYER("Player"),
        HUD("HUD"),
        OPTIMIZATION("Optimization"),
        WORLD("World"),
        MISC("Misc"),
        SETTINGS("Settings");

        private final String title;

        Category(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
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
            if (implemented) {
                enabled = !enabled;
            }
        }
    }

    private static final List<ClientModule> MODULES = new ArrayList<>();
    private static double previousGamma = 1.0;
    private static boolean fullbrightApplied;

    private ModuleManager() {}

    public static void registerDefaults() {
        if (!MODULES.isEmpty()) return;

        MODULES.add(new ClientModule(
            "Fullbright", "Maximum world brightness", Category.VISUALS, true
        ));
        MODULES.add(new ClientModule(
            "ToggleSprint", "Automatically sprint while moving forward", Category.MOVEMENT, true
        ));

        MODULES.add(new ClientModule("KillAura", "Automatic target attacks", Category.COMBAT, false));
        MODULES.add(new ClientModule("AimAssist", "Aiming assistance", Category.COMBAT, false));
        MODULES.add(new ClientModule("AutoClicker", "Automatic clicking", Category.COMBAT, false));
        MODULES.add(new ClientModule("ESP", "Entity highlighting", Category.VISUALS, false));
        MODULES.add(new ClientModule("ChinaHat", "Player cosmetic", Category.VISUALS, false));
        MODULES.add(new ClientModule("Speed", "Movement speed module", Category.MOVEMENT, false));
        MODULES.add(new ClientModule("Fly", "Flight module", Category.MOVEMENT, false));
        MODULES.add(new ClientModule("AutoTotem", "Automatic totem handling", Category.PLAYER, false));
        MODULES.add(new ClientModule("InvMove", "Move while inventory is open", Category.PLAYER, false));
        MODULES.add(new ClientModule("Watermark", "Client name overlay", Category.HUD, false));
        MODULES.add(new ClientModule("ArrayList", "Enabled modules overlay", Category.HUD, false));
        MODULES.add(new ClientModule("FPSBoost", "Performance options", Category.OPTIMIZATION, false));
        MODULES.add(new ClientModule("NoRender", "Hide selected world effects", Category.WORLD, false));
        MODULES.add(new ClientModule("DiscordRPC", "Discord status integration", Category.MISC, false));
    }

    public static List<ClientModule> all() {
        return Collections.unmodifiableList(MODULES);
    }

    public static List<ClientModule> inCategory(Category category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static void onClientTick(MinecraftClient client) {
        ClientModule fullbright = find("Fullbright");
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

        ClientModule toggleSprint = find("ToggleSprint");
        if (client.options != null && client.player != null) {
            boolean sprint = toggleSprint != null
                && toggleSprint.enabled()
                && client.player.forwardSpeed > 0.0F
                && !client.player.isSneaking();
            client.options.sprintKey.setPressed(sprint);
        } else if (client.options != null && (toggleSprint == null || !toggleSprint.enabled())) {
            client.options.sprintKey.setPressed(false);
        }
    }

    private static ClientModule find(String name) {
        return MODULES.stream().filter(module -> module.name().equals(name)).findFirst().orElse(null);
    }
}
