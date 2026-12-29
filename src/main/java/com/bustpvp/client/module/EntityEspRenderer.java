package com.bustpvp.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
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

        var consumers = context.consumers();
        var matrices = context.matrices();
        if (consumers == null || matrices == null) return;

        Vec3d camera = context.worldState().cameraRenderState().pos;
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());

        for (Entity entity : client.world.getEntities()) {
            if (entity == client.player || entity.isRemoved() || !entity.isAlive()) continue;

            double distanceSquared = client.player.squaredDistanceTo(entity);
            if (distanceSquared > maxDistance * maxDistance) continue;

            float red;
            float green;
            float blue;

            if (entity instanceof PlayerEntity) {
                red = 1.0F; green = 0.25F; blue = 0.30F;
            } else if (entity instanceof ItemEntity) {
                red = 1.0F; green = 0.78F; blue = 0.18F;
            } else if (entity instanceof ProjectileEntity) {
                red = 0.20F; green = 0.90F; blue = 1.0F;
            } else if (entity instanceof LivingEntity) {
                red = 0.30F; green = 1.0F; blue = 0.42F;
            } else {
                continue;
            }

            Box box = entity.getBoundingBox().offset(-camera.x, -camera.y, -camera.z).expand(0.025);
            WorldRenderer.drawBox(matrices, lines, box, red, green, blue, 0.95F);
        }
    }
}
