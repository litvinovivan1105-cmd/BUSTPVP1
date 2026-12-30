package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight entity ESP for BUSTPVP.
 * Draws category-colored bounding boxes without changing entity models.
 */
public final class EntityEspRenderer {
    private static double maxDistance = 64.0;
    private static ClientWorld cachedOreWorld;
    private static BlockPos cachedOreCenter;
    private static List<BlockPos> cachedOres = List.of();
    private static int oreScanCooldown;
    private static ClientWorld cachedStorageWorld;
    private static BlockPos cachedStorageCenter;
    private static List<BlockPos> cachedStorages = List.of();
    private static int storageScanCooldown;

    private EntityEspRenderer() {}

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(EntityEspRenderer::render);
    }

    public static void setMaxDistance(double distance) {
        maxDistance = Math.max(8.0, Math.min(256.0, distance));
    }

    public static double getMaxDistance() {
        return maxDistance;
    }

    private static void render(WorldRenderContext context) {
        ModuleManager.ClientModule module = ModuleManager.getModule("ESPEntity");
        MinecraftClient client = MinecraftClient.getInstance();
        ModuleManager.ClientModule chunkModule = ModuleManager.getModule("ChunkBorders");
        ModuleManager.ClientModule oreModule = ModuleManager.getModule("OreESP");
        ModuleManager.ClientModule storageModule = ModuleManager.getModule("StorageESP");
        ModuleManager.ClientModule itemModule = ModuleManager.getModule("ItemESP");
        ModuleManager.ClientModule hitboxModule = ModuleManager.getModule("Hitbox");
        boolean renderEntities = module != null && module.enabled();
        boolean renderItems = itemModule != null && itemModule.enabled();
        boolean renderHitboxes = hitboxModule != null && hitboxModule.enabled();
        boolean renderChunks = chunkModule != null && chunkModule.enabled();
        boolean renderOres = oreModule != null && oreModule.enabled();
        ModuleManager.ClientModule chestModule = ModuleManager.getModule("ChestESP");
        boolean renderStorage = (storageModule != null && storageModule.enabled())
            || (chestModule != null && chestModule.enabled());
        double entityRange = ModuleSettings.number("ESPEntity", "range", maxDistance);
        double itemRange = ModuleSettings.number("ItemESP", "range", 64);
        double storageRange = Math.max(
            storageModule != null && storageModule.enabled()
                ? ModuleSettings.number("StorageESP", "range", 64) : 0,
            chestModule != null && chestModule.enabled()
                ? ModuleSettings.number("ChestESP", "range", 64) : 0);
        if ((!renderEntities && !renderItems && !renderHitboxes && !renderChunks && !renderOres && !renderStorage) || client.world == null || client.player == null) return;

        try (var scope = context.worldRenderer().startDrawingGizmos()) {

        if (renderChunks) {
            int chunkX = client.player.getBlockX() >> 4;
            int chunkZ = client.player.getBlockZ() >> 4;
            double minX = chunkX * 16.0;
            double minZ = chunkZ * 16.0;
            Box chunkBox = new Box(minX, client.world.getBottomY(), minZ,
                minX + 16.0, client.world.getBottomY() + client.world.getHeight(), minZ + 16.0);
            GizmoDrawing.box(chunkBox, DrawStyle.stroked(0xFFB58CFF, 1.2F));
        }

        if (renderOres) {
            BlockPos center = client.player.getBlockPos();
            if (client.world != cachedOreWorld || cachedOreCenter == null
                || cachedOreCenter.getSquaredDistance(center) > 16 || oreScanCooldown-- <= 0) {
                List<BlockPos> found = new ArrayList<>();
                BlockPos.Mutable pos = new BlockPos.Mutable();
                for (int dx = -8; dx <= 8; dx++) for (int dy = -8; dy <= 8; dy++) for (int dz = -8; dz <= 8; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    var state = client.world.getBlockState(pos);
                    if (state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
                        || state.isOf(Blocks.ANCIENT_DEBRIS)
                        || state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE)
                        || state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)
                        || state.isOf(Blocks.NETHER_GOLD_ORE)
                        || state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)) {
                        found.add(pos.toImmutable());
                    }
                }
                cachedOres = List.copyOf(found);
                cachedOreWorld = client.world;
                cachedOreCenter = center.toImmutable();
                oreScanCooldown = 20;
            }
            for (BlockPos ore : cachedOres) {
                var state = client.world.getBlockState(ore);
                int oreColor = state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE) ? 0xFF55EFFF
                    : state.isOf(Blocks.ANCIENT_DEBRIS) ? 0xFFFF8A45
                    : state.isOf(Blocks.EMERALD_ORE) || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE) ? 0xFF55FF88
                    : state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE) || state.isOf(Blocks.NETHER_GOLD_ORE) ? 0xFFFFD34D
                    : state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE) ? 0xFFC7C7D2 : 0;
                if (oreColor != 0) GizmoDrawing.box(new Box(ore), DrawStyle.stroked(oreColor, 1.6F));
            }
        }

        if (renderStorage) {
            BlockPos center = client.player.getBlockPos();
            if (client.world != cachedStorageWorld || cachedStorageCenter == null
                || cachedStorageCenter.getSquaredDistance(center) > 16 || storageScanCooldown-- <= 0) {
                List<BlockPos> found = new ArrayList<>();
                BlockPos.Mutable pos = new BlockPos.Mutable();
                int radius = Math.max(4, Math.min(32, (int) Math.ceil(storageRange)));
                for (int dx = -radius; dx <= radius; dx++)
                    for (int dy = -Math.min(6, radius); dy <= Math.min(6, radius); dy++)
                        for (int dz = -radius; dz <= radius; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    var block = client.world.getBlockState(pos).getBlock();
                    if (client.player.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos))
                    > storageRange * storageRange) continue;
                boolean chestBlock = block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST;
                    boolean enderChestBlock = block == Blocks.ENDER_CHEST;
                    boolean barrelBlock = block == Blocks.BARREL;
                    double blockDistanceSquared = client.player.squaredDistanceTo(Vec3d.ofCenter(pos));
                    double storageModuleRange = ModuleSettings.number("StorageESP", "range", 32);
                    double chestModuleRange = ModuleSettings.number("ChestESP", "range", 32);
                    boolean withinStorageRange = blockDistanceSquared <= storageModuleRange * storageModuleRange;
                    boolean withinChestRange = blockDistanceSquared <= chestModuleRange * chestModuleRange;
                    boolean allowedByStorage = storageModule != null && storageModule.enabled() && withinStorageRange
                        && ((chestBlock && ModuleSettings.bool("StorageESP", "showChests", true))
                        || (enderChestBlock && ModuleSettings.bool("StorageESP", "showEnderChests", true))
                        || (barrelBlock && ModuleSettings.bool("StorageESP", "showBarrels", true)));
                    boolean allowedByChest = chestModule != null && chestModule.enabled() && withinChestRange && chestBlock;
                    if (allowedByStorage || allowedByChest) found.add(pos.toImmutable());
                }
                cachedStorages = List.copyOf(found);
                cachedStorageWorld = client.world;
                cachedStorageCenter = center.toImmutable();
                storageScanCooldown = 20;
            }
            for (BlockPos storage : cachedStorages) {
                var block = client.world.getBlockState(storage).getBlock();
                int color = block == Blocks.ENDER_CHEST ? 0xFFB06CFF
                    : block == Blocks.BARREL ? 0xFFFFB65C : 0xFFFFD65C;
                GizmoDrawing.box(new Box(storage), DrawStyle.stroked(color, 1.7F));
            }
        }

        if (renderEntities || renderItems || renderHitboxes) for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity.isRemoved() || !entity.isAlive()) continue;
            if (!renderEntities && !(renderItems && entity instanceof ItemEntity)
                && !(renderHitboxes && entity instanceof LivingEntity)) continue;

            double distanceSquared = client.player.squaredDistanceTo(entity);
            double allowedRange = entity instanceof ItemEntity && renderItems
                ? itemRange : entityRange;
            if (distanceSquared > allowedRange * allowedRange) continue;
            if (entity instanceof PlayerEntity
                && !ModuleSettings.bool("ESPEntity", "showPlayers", true)) continue;
            if (!(entity instanceof PlayerEntity) && entity instanceof LivingEntity
                && !ModuleSettings.bool("ESPEntity", "showMobs", true)) continue;

            int color;

            if (entity instanceof PlayerEntity player) {
                String playerName = player.getName().getString();
                if (PlayerLists.isFriend(playerName)) {
                    color = 0xFF45E879;
                } else if (PlayerLists.isEnemy(playerName)) {
                    color = 0xFFFF3D5A;
                } else {
                    color = 0xFFFFA34D;
                }
            } else if (entity instanceof ItemEntity) {
                color = 0xFFFFC832;
            } else if (entity instanceof ProjectileEntity) {
                color = 0xFF33E6FF;
            } else if (entity instanceof LivingEntity) {
                color = 0xFF4DFF70;
            } else {
                continue;
            }

            Box box = entity.getBoundingBox().expand(0.025);
            if (renderHitboxes && entity instanceof LivingEntity && !renderEntities) {
                GizmoDrawing.box(box, DrawStyle.stroked(0xFFFFA34D, 2.0F));
            } else {
                GizmoDrawing.box(box, DrawStyle.stroked(color, 1.5F));
            }
        }
        }
    }
}
