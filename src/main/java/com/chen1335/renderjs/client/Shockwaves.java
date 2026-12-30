package com.chen1335.renderjs.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.chen1335.renderjs.Renderjs;
import org.joml.Matrix4f;

import java.util.ArrayList;
import net.minecraftforge.event.level.LevelEvent;
import java.util.List;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class Shockwaves {

    private static final List<ShockwaveInstance> activeShockWaves = new ArrayList<>();

    public static void addShockwave(int durationTicks, ShockwaveStyle style, Vec3 position, float yRot, float xRot) {
        if (durationTicks <= 0 || style.endTime <= style.startTime || style.speed <= 0) return;
        activeShockWaves.add(new ShockwaveInstance(durationTicks, style, position, yRot, xRot));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) activeShockWaves.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !activeShockWaves.isEmpty() && !Minecraft.getInstance().isPaused()) {
            activeShockWaves.removeIf(sw -> --sw.remainingTicks <= 0);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || activeShockWaves.isEmpty()) return;
        var matrices = new PoseStack();
        Camera camera = event.getCamera();
        matrices.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
        matrices.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180.0F));
        var shader = RenderSystem.getShader();
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            modelView.setIdentity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.disableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var tessellator = Tesselator.getInstance();
            var buffer = tessellator.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (var wave : activeShockWaves) {
                renderShockwave(wave, event.getPartialTick(), camera.getPosition(), matrices, buffer);
            }
            tessellator.end();
        } finally {
            RenderSystem.setShader(() -> shader);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void renderShockwave(ShockwaveInstance sw, float delta, Vec3 camera, PoseStack matrices, BufferBuilder buffer) {
        var style = sw.style;
        float time = (sw.durationTicks - sw.remainingTicks + delta) / sw.durationTicks;
        if (time < style.startTime || time > style.endTime) return;
        float progress = (time - style.startTime) * style.speed / (style.endTime - style.startTime);
        if (!(progress < 1)) return;
        float pixels = Mth.clamp(Mth.lerp(progress, style.pixelRadiusStart, style.pixelRadiusEnd), 1, 4096);
        float scale = Mth.lerp(progress, style.minRadius, style.maxRadius) / pixels;
        int alpha = (int) (255 * (1 - progress));
        matrices.pushPose();
        matrices.translate(sw.position.x - camera.x, sw.position.y - camera.y, sw.position.z - camera.z);
        matrices.mulPose(Axis.YP.rotationDegrees(-sw.yRot));
        matrices.mulPose(Axis.XP.rotationDegrees(sw.xRot));
        Matrix4f matrix = matrices.last().pose();
        float outer = pixels + 0.3F;
        float inner = Math.max(0, pixels - style.ringWidth - 0.3F);
        int right = (int) outer;
        int left = right + 1;
        for (int y = 0; y <= outer; y++) {
            while (right > 0 && (float) Math.sqrt(right * right + y * y) > outer) right--;
            while (left > 0 && (float) Math.sqrt((left - 1) * (left - 1) + y * y) >= inner) left--;
            if (left > right) continue;
            row(matrix, buffer, y, left, right, scale, style, alpha);
            if (y > 0) row(matrix, buffer, -y, left, right, scale, style, alpha);
        }
        matrices.popPose();
    }

    private static void row(Matrix4f matrix, BufferBuilder buffer, int y, int left, int right, float scale, ShockwaveStyle style, int alpha) {
        float bottom = (y - 0.5F) * scale;
        float top = (y + 0.5F) * scale;
        float end = (right + 0.5F) * scale;
        float start = (left - 0.5F) * scale;
        if (left == 0) {
            span(matrix, buffer, -end, end, bottom, top, style, alpha);
        } else {
            span(matrix, buffer, -end, -start, bottom, top, style, alpha);
            span(matrix, buffer, start, end, bottom, top, style, alpha);
        }
    }

    private static void span(Matrix4f matrix, BufferBuilder buffer, float x0, float x1, float y0, float y1, ShockwaveStyle s, int a) {
        buffer.vertex(matrix, x0, y0, 0).color(s.r, s.g, s.b, a).endVertex();
        buffer.vertex(matrix, x1, y0, 0).color(s.r, s.g, s.b, a).endVertex();
        buffer.vertex(matrix, x1, y1, 0).color(s.r, s.g, s.b, a).endVertex();
        buffer.vertex(matrix, x0, y1, 0).color(s.r, s.g, s.b, a).endVertex();
    }

    public static class ShockwaveStyle {
        public static final ShockwaveStyle DEFAULT = builder().build();

        public final int r, g, b;
        public final float minRadius;
        public final float maxRadius;
        public final float ringWidth;
        public final float speed;
        public final float startTime;
        public final float endTime;
        public final float pixelRadiusStart;
        public final float pixelRadiusEnd;
        public final float forwardOffset;

        public ShockwaveStyle(int r, int g, int b, float minRadius, float maxRadius, float ringWidth, float speed, float startTime, float endTime, float pixelRadiusStart, float pixelRadiusEnd, float forwardOffset) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.minRadius = minRadius;
            this.maxRadius = maxRadius;
            this.ringWidth = ringWidth;
            this.speed = speed;
            this.startTime = startTime;
            this.endTime = endTime;
            this.pixelRadiusStart = pixelRadiusStart;
            this.pixelRadiusEnd = pixelRadiusEnd;
            this.forwardOffset = forwardOffset;
        }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private int r = 240, g = 250, b = 255;
            private float minRadius = 0.5F;
            private float maxRadius = 4.0F;
            private float ringWidth = 2.0F;
            private float speed = 1.5F;
            private float startTime = 0.25F;
            private float endTime = 0.65F;
            private float pixelRadiusStart = 4.0F;
            private float pixelRadiusEnd = 32.0F;
            private float forwardOffset = 2.5F;

            public Builder color(int r, int g, int b) {
                this.r = r;
                this.g = g;
                this.b = b;
                return this;
            }

            public Builder minRadius(float minRadius) {
                this.minRadius = minRadius;
                return this;
            }

            public Builder maxRadius(float maxRadius) {
                this.maxRadius = maxRadius;
                return this;
            }

            public Builder ringWidth(float ringWidth) {
                this.ringWidth = ringWidth;
                return this;
            }

            public Builder speed(float speed) {
                this.speed = speed;
                return this;
            }

            public Builder startTime(float startTime) {
                this.startTime = startTime;
                return this;
            }

            public Builder endTime(float endTime) {
                this.endTime = endTime;
                return this;
            }

            public Builder pixelRadiusStart(float pixelRadiusStart) {
                this.pixelRadiusStart = pixelRadiusStart;
                return this;
            }

            public Builder pixelRadiusEnd(float pixelRadiusEnd) {
                this.pixelRadiusEnd = pixelRadiusEnd;
                return this;
            }

            public Builder forwardOffset(float forwardOffset) {
                this.forwardOffset = forwardOffset;
                return this;
            }

            public ShockwaveStyle build() {
                return new ShockwaveStyle(r, g, b, minRadius, maxRadius, ringWidth, speed, startTime, endTime, pixelRadiusStart, pixelRadiusEnd, forwardOffset);
            }
        }
    }

    private static class ShockwaveInstance {
        int remainingTicks;
        final int durationTicks;
        final ShockwaveStyle style;
        final Vec3 position;
        final float yRot;
        final float xRot;

        ShockwaveInstance(int durationTicks, ShockwaveStyle style, Vec3 position, float yRot, float xRot) {
            this.durationTicks = durationTicks;
            this.remainingTicks = durationTicks;
            this.style = style;
            this.position = position;
            this.yRot = yRot;
            this.xRot = xRot;
        }
    }
}
