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

/**
 * Lightweight entity ESP for BUSTPVP.
 * Draws category-colored bounding boxes without changing entity models.
 */
public final class EntityEspRenderer {
    private static double maxDistance = 64.0;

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
        if (module == null || !module.enabled() || client.world == null || client.player == null) return;

        try (var scope = context.worldRenderer().startDrawingGizmos()) {

        ModuleManager.ClientModule chunkBorders = ModuleManager.getModule("ChunkBorders");
        if (chunkBorders != null && chunkBorders.enabled()) {
            int chunkX = client.player.getBlockX() >> 4;
            int chunkZ = client.player.getBlockZ() >> 4;
            double minX = chunkX * 16.0;
            double minZ = chunkZ * 16.0;
            Box chunkBox = new Box(minX, client.world.getBottomY(), minZ,
                minX + 16.0, client.world.getTopY(), minZ + 16.0);
            GizmoDrawing.box(chunkBox, DrawStyle.stroked(0xFFB58CFF, 1.2F));
        }

        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity.isRemoved() || !entity.isAlive()) continue;

            double distanceSquared = client.player.squaredDistanceTo(entity);
            if (distanceSquared > maxDistance * maxDistance) continue;

            int color;

            if (entity instanceof PlayerEntity) {
                color = 0xFFFF4050;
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
            GizmoDrawing.box(box, DrawStyle.stroked(color, 1.5F));
        }
        }
    }
}
