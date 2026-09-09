package com.chen1335.renderjs.mixin;

import com.chen1335.renderjs.kubejs.bindings.event.MoonRenderEventJS;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.chen1335.renderjs.kubejs.bindings.event.RenderJSEvents.RENDER_MOON;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Unique
    private MoonRenderEventJS renderjs$moonEvent;
    @Unique
    private float renderjs$partialTick;

    @Inject(method = "renderSky", at = @At("HEAD"))
    private void renderjs$resetMoonEvent(PoseStack poseStack, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        this.renderjs$moonEvent = null;
        this.renderjs$partialTick = partialTick;
    }

    @ModifyArg(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", ordinal = 1), index = 1)
    private ResourceLocation renderjs$modifyMoonTexture(ResourceLocation original) {
        MoonRenderEventJS event = this.renderjs$postMoonEvent(original);
        return event != null ? event.getTexture() : original;
    }

    @Inject(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private void renderjs$applyMoonColor(PoseStack poseStack, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        MoonRenderEventJS event = this.renderjs$moonEvent;
        if (event != null && event.hasColorChanged()) {
            RenderSystem.setShaderColor(event.getRed(), event.getGreen(), event.getBlue(), event.getAlpha());
        }
    }

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 20.0F))
    private float renderjs$modifyMoonSize(float originalSize) {
        MoonRenderEventJS event = this.renderjs$moonEvent;
        return event != null ? event.getSize() : originalSize;
    }

    @Unique
    private MoonRenderEventJS renderjs$postMoonEvent(ResourceLocation originalTexture) {
        if (this.renderjs$moonEvent != null) {
            return this.renderjs$moonEvent;
        }
        if (!RENDER_MOON.hasListeners()) {
            return null;
        }
        ClientLevel level = Minecraft.getInstance().level;
        int moonPhase = level != null ? level.getMoonPhase() : 0;
        float alpha = level != null ? 1.0F - level.getRainLevel(this.renderjs$partialTick) : 1.0F;
        MoonRenderEventJS event = new MoonRenderEventJS(level, this.renderjs$partialTick, moonPhase, originalTexture, 20.0F, alpha);
        RENDER_MOON.post(event);
        this.renderjs$moonEvent = event;
        return event;
    }
}
