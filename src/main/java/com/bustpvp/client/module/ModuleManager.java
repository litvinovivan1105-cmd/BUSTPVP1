package com.bustpvp.client.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.item.ItemStack;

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
            if (implemented) { enabled = !enabled; saveStates(); }
        }

        public void setEnabled(boolean value) { if (implemented) enabled = value; }
    }

    private static final List<ClientModule> MODULES = new ArrayList<>();
    private static double previousGamma = 1.0;
    private static boolean fullbrightApplied;
    private static int previousFov = 70;
    private static boolean zoomApplied;
    private static int antiAfkTicks;
    private static final Path STATE_FILE = FabricLoader.getInstance().getConfigDir().resolve("bustpvp-modules.properties");

    public static void saveStates() {
        Properties properties = new Properties();
        for (ClientModule module : MODULES) properties.setProperty(module.name(), Boolean.toString(module.enabled()));
        try {
            Files.createDirectories(STATE_FILE.getParent());
            try (var writer = Files.newBufferedWriter(STATE_FILE)) { properties.store(writer, "BUSTPVP module states"); }
        } catch (IOException ignored) { }
    }

    public static void loadStates() {
        if (!Files.exists(STATE_FILE)) return;
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(STATE_FILE)) {
            properties.load(reader);
            for (ClientModule module : MODULES) module.setEnabled(Boolean.parseBoolean(properties.getProperty(module.name(), "false")));
        } catch (IOException ignored) { }
    }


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
        MODULES.add(new ClientModule("KillAura", "Automatically attack nearby players", Category.COMBAT, true));
        MODULES.add(new ClientModule("TriggerBot", "Attack a player under the crosshair", Category.COMBAT, true));
        // Visuals — planned modules (shown as Coming soon until their rendering is implemented)
        MODULES.add(new ClientModule("ESPEntity", "Highlight players, mobs, animals, dropped items and projectiles; separate colors and range", Category.VISUALS, true));
        MODULES.add(new ClientModule("StorageESP", "Highlight chests, barrels and shulker boxes", Category.VISUALS, false));
        MODULES.add(new ClientModule("BlockESP", "Highlight selected block types", Category.VISUALS, false));
        MODULES.add(new ClientModule("Tracers", "Draw lines to selected entities and dropped items", Category.VISUALS, false));
        MODULES.add(new ClientModule("Chams", "Colored entity model rendering", Category.VISUALS, false));
        MODULES.add(new ClientModule("SkeletonESP", "Display player skeleton overlays", Category.VISUALS, false));
        MODULES.add(new ClientModule("LogoutSpots", "Mark the last known positions of disconnected players", Category.VISUALS, false));
        MODULES.add(new ClientModule("Trajectories", "Preview projectile trajectories", Category.VISUALS, false));
        MODULES.add(new ClientModule("HitParticles", "Custom hit particle effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("Zoom", "Camera zoom", Category.VISUALS, true));
        MODULES.add(new ClientModule("FreeLook", "Look around independently of movement direction", Category.VISUALS, false));
        MODULES.add(new ClientModule("Fog", "Custom fog distance and color", Category.VISUALS, false));
        MODULES.add(new ClientModule("Aurora", "Northern lights sky effect", Category.VISUALS, false));
        MODULES.add(new ClientModule("RainEffects", "Enhanced rain visuals", Category.VISUALS, false));
        MODULES.add(new ClientModule("SnowEffects", "Enhanced snowfall visuals", Category.VISUALS, false));
        MODULES.add(new ClientModule("Sunset", "Custom sunset colors and atmosphere", Category.VISUALS, false));
        MODULES.add(new ClientModule("DynamicLighting", "Dynamic light around light-emitting items", Category.VISUALS, false));
        MODULES.add(new ClientModule("Clouds3D", "Volumetric 3D clouds with height, density and speed settings", Category.VISUALS, false));
        MODULES.add(new ClientModule("RealisticSun", "Sun glow, rays and lighting controls", Category.VISUALS, false));
        MODULES.add(new ClientModule("WetSurfaces", "Wet block sheen, reflections and puddle effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("Seasons", "Spring, summer, autumn and winter environment themes", Category.VISUALS, false));
        MODULES.add(new ClientModule("EnvironmentRain", "Environment rain atmosphere and weather effects", Category.VISUALS, false));
        MODULES.add(new ClientModule("EnvironmentSnow", "Environment snow atmosphere and accumulation visuals", Category.VISUALS, false));

        // HUD
        MODULES.add(new ClientModule("Keystrokes", "Show pressed movement keys", Category.HUD, false));
        MODULES.add(new ClientModule("ArmorHUD", "Show equipped armor and durability", Category.HUD, false));
        MODULES.add(new ClientModule("TotemHUD", "Show totem count", Category.HUD, false));
        MODULES.add(new ClientModule("PotionHUD", "Show active potion effects and timers", Category.HUD, false));
        MODULES.add(new ClientModule("TargetHUD", "Show information about the current target", Category.HUD, false));
        MODULES.add(new ClientModule("PlayerRadar", "Radar for nearby players", Category.HUD, false));
        MODULES.add(new ClientModule("ArrayList", "List enabled modules on screen", Category.HUD, false));
        MODULES.add(new ClientModule("Watermark", "BUSTPVP client logo overlay", Category.HUD, false));

        // Player
        MODULES.add(new ClientModule("AutoTool", "Automatically select a suitable tool", Category.PLAYER, true));
        MODULES.add(new ClientModule("AutoArmor", "Automatically equip better armor", Category.PLAYER, false));
        MODULES.add(new ClientModule("AutoFish", "Automate fishing actions", Category.PLAYER, false));
        MODULES.add(new ClientModule("InventoryCleaner", "Sort and clean unwanted inventory items", Category.PLAYER, false));
        MODULES.add(new ClientModule("InventoryMove", "Allow movement while inventory screens are open", Category.PLAYER, false));
        MODULES.add(new ClientModule("AutoReconnect", "Reconnect after disconnect", Category.PLAYER, false));

        // World
        MODULES.add(new ClientModule("Waypoints", "Save and display world coordinates", Category.WORLD, false));
        MODULES.add(new ClientModule("OreESP", "Highlight selected ores", Category.WORLD, false));
        MODULES.add(new ClientModule("CaveESP", "Highlight cave spaces", Category.WORLD, false));
        MODULES.add(new ClientModule("ItemESP", "Highlight dropped items", Category.WORLD, false));
        MODULES.add(new ClientModule("ShulkerPreview", "Preview shulker box contents", Category.WORLD, false));
        MODULES.add(new ClientModule("ChunkBorders", "Display chunk boundaries", Category.WORLD, false));

        // Misc
        MODULES.add(new ClientModule("AutoGG", "Send a configurable message after a match", Category.MISC, false));
        MODULES.add(new ClientModule("AutoCommand", "Run configurable commands from hotkeys", Category.MISC, false));

        // Settings / interface
        MODULES.add(new ClientModule("ModuleSearch", "Search modules by name", Category.SETTINGS, false));
        MODULES.add(new ClientModule("ColorSettings", "Customize interface and module colors", Category.SETTINGS, false));
        MODULES.add(new ClientModule("MenuAnimations", "Configure menu animations", Category.SETTINGS, false));
        MODULES.add(new ClientModule("Notifications", "Configure module notifications", Category.SETTINGS, false));
        MODULES.add(new ClientModule("ConfigManager", "Save and load client configurations", Category.CONFIGS, false));
        MODULES.add(new ClientModule("Language", "Russian and English interface translations", Category.SETTINGS, false));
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
        ClientModule killAura = getModule("KillAura");
        ClientModule triggerBot = getModule("TriggerBot");
        
        ClientModule zoom = getModule("Zoom");
        if (client.options != null) {
            if (zoom != null && zoom.enabled()) {
                if (!zoomApplied) {
                    previousFov = client.options.getFov().getValue();
                    zoomApplied = true;
                }
                client.options.getFov().setValue(30);
            } else if (zoomApplied) {
                client.options.getFov().setValue(previousFov);
                zoomApplied = false;
            }
        }

        ClientModule autoTool = getModule("AutoTool");
        if (autoTool != null && autoTool.enabled() && client.player != null
            && client.world != null && client.options != null
            && client.options.attackKey.isPressed()
            && client.crosshairTarget instanceof BlockHitResult blockHit) {
            var state = client.world.getBlockState(blockHit.getBlockPos());
            int bestSlot = client.player.getInventory().getSelectedSlot();
            float bestSpeed = client.player.getInventory().getStack(bestSlot).getMiningSpeedMultiplier(state);
            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = client.player.getInventory().getStack(slot);
                float speed = stack.getMiningSpeedMultiplier(state);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestSlot = slot;
                }
            }
            client.player.getInventory().setSelectedSlot(bestSlot);
        }

        if (client.options != null) {
            boolean walking = autoWalk != null && autoWalk.enabled()
                && client.player != null && client.currentScreen == null;
            boolean physicalForward = InputUtil.isKeyPressed(client.getWindow(),
                client.options.forwardKey.getDefaultKey().getCode());
            client.options.forwardKey.setPressed(walking || physicalForward);

            boolean physicalJump = InputUtil.isKeyPressed(client.getWindow(),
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

        if (client.player != null && client.world != null && client.interactionManager != null
            && client.currentScreen == null) {
            if (killAura != null && killAura.enabled()) {
                PlayerEntity target = null;
                double bestDistance = 4.0;
                for (PlayerEntity candidate : client.world.getPlayers()) {
                    if (candidate == client.player || candidate.isDead() || candidate.isSpectator()) continue;
                    double distance = client.player.distanceTo(candidate);
                    if (distance <= bestDistance) {
                        bestDistance = distance;
                        target = candidate;
                    }
                }
                if (target != null) {
                    Vec3d delta = target.getEyePos().subtract(client.player.getEyePos());
                    double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                    client.player.setYaw((float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0));
                    client.player.setPitch((float) -Math.toDegrees(Math.atan2(delta.y, horizontal)));
                    if (client.player.getAttackCooldownProgress(0.0F) >= 1.0F) {
                        client.interactionManager.attackEntity(client.player, target);
                        client.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }

            if (triggerBot != null && triggerBot.enabled()
                && client.crosshairTarget instanceof EntityHitResult hit) {
                Entity target = hit.getEntity();
                if (target instanceof PlayerEntity playerTarget && playerTarget != client.player
                    && !playerTarget.isDead() && !playerTarget.isSpectator()
                    && client.player.getAttackCooldownProgress(0.0F) >= 1.0F) {
                    client.interactionManager.attackEntity(client.player, playerTarget);
                    client.player.swingHand(Hand.MAIN_HAND);
                }
            }
        }

        if (autoEat != null && autoEat.enabled() && client.player != null
            && client.options != null && client.currentScreen == null
            && client.player.getHungerManager().getFoodLevel() <= 16
            && client.player.getMainHandStack().get(DataComponentTypes.FOOD) != null) {
            client.options.useKey.setPressed(true);
        } else if (client.options != null) {
            boolean physicalUse = InputUtil.isKeyPressed(client.getWindow(),
                client.options.useKey.getDefaultKey().getCode());
            client.options.useKey.setPressed(physicalUse);
        }

        if (autoRespawn != null && autoRespawn.enabled() && client.player != null
            && client.player.isDead() && client.currentScreen == null) {
            client.player.requestRespawn();
        }
    }
}
