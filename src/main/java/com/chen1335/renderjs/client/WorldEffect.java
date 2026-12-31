package com.chen1335.renderjs.client;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class WorldEffect {
    private static final CopyOnWriteArrayList<WorldEffect> active = new CopyOnWriteArrayList<>();
    private final String key;
    private final Entity owner;
    private final int start;
    private final int duration;
    private final RenderType layer;
    private final Consumer<WorldEffect> draw;
    private RenderJSWorldRender.RenderContext context;
    private boolean submitted;
    private volatile boolean stopped;

    private WorldEffect(String key, Entity owner, int duration, ResourceLocation texture, Consumer<WorldEffect> draw) {
        this.key = key;
        this.owner = owner;
        this.start = owner.tickCount;
        this.duration = duration;
        this.layer = RenderType.entityTranslucent(texture);
        this.draw = draw;
    }

    static void play(String key, Entity owner, int duration, ResourceLocation texture, Consumer<WorldEffect> draw) {
        if (duration <= 0 || owner == null || owner.isRemoved() || owner.level() != Minecraft.getInstance().level) return;
        stop(key);
        active.add(new WorldEffect(key, owner, duration, texture, draw));
    }

    static void stop(String key) {
        for (WorldEffect effect : active) {
            if (effect.key.equals(key)) {
                effect.stopped = true;
                active.remove(effect);
                return;
            }
        }
    }

    static boolean isEmpty() {
        return active.isEmpty();
    }

    static void clear() {
        for (WorldEffect effect : active) effect.stopped = true;
        active.clear();
    }

    private boolean expired() {
        return stopped || owner.isRemoved() || owner.level() != Minecraft.getInstance().level || owner.tickCount - start >= duration;
    }

    static void tick() {
        if (!active.isEmpty()) active.removeIf(WorldEffect::expired);
    }

    static void renderAll(RenderJSWorldRender.RenderContext ctx) {
        for (WorldEffect effect : active) {
            if (effect.expired()) continue;
            effect.context = ctx;
            try {
                effect.draw.accept(effect);
            } catch (RuntimeException ex) {
                active.remove(effect);
                Renderjs.LOGGER.error("Stopped failing world effect {}", effect.key, ex);
            } finally {
                effect.context = null;
                if (effect.submitted) {
                    effect.submitted = false;
                    ctx.bufferSource.endBatch(effect.layer);
                }
            }
        }
    }

    public float getAge() {
        return owner.tickCount - start + context.partialTick;
    }

    public void drawGround(double x, double y, double z, double size, double angle, float alpha) {
        quad(x, y, z, size, size, angle, false, alpha, 0, 0, 1, 1);
    }

    public void quad(double x, double y, double z, double width, double height, double angle, boolean vertical,
                     float opacity, float u0, float v0, float u1, float v1) {
        double sin = Math.sin(angle), cos = Math.cos(angle);
        double bx = vertical ? 0 : -sin * height / 2;
        double by = vertical ? height / 2 : 0;
        double bz = vertical ? 0 : cos * height / 2;
        strip(x + bx, y + by, z + bz, x - bx, y - by, z - bz, cos * width / 2, 0, sin * width / 2,
                opacity, u0, v0, u1, v1);
    }

    public void strip(double x0, double y0, double z0, double x1, double y1, double z1,
                      double ax, double ay, double az, float opacity, float u0, float v0, float u1, float v1) {
        int alpha = (int) (Math.min(1, opacity) * 255);
        if (alpha <= 0) return;
        int color = (alpha << 24) | 0xffffff;
        Vec3 cam = context.camera.getPosition();
        Matrix4f pose = context.poseStack.last().pose();
        VertexConsumer buffer = context.bufferSource.getBuffer(layer);
        submitted = true;
        vertex(buffer, pose, cam, x0 - ax, y0 - ay, z0 - az, u0, v0, color);
        vertex(buffer, pose, cam, x0 + ax, y0 + ay, z0 + az, u1, v0, color);
        vertex(buffer, pose, cam, x1 + ax, y1 + ay, z1 + az, u1, v1, color);
        vertex(buffer, pose, cam, x1 - ax, y1 - ay, z1 - az, u0, v1, color);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, Vec3 cam, double x, double y, double z,
                               float u, float v, int color) {
        buffer.vertex(pose, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z))
                .color(color).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(0, 1, 0).endVertex();
    }
}