package com.chen1335.renderjs.mixin;

import com.chen1335.renderjs.kubejs.bindings.event.BindCustomMoonTextureJS;
import com.chen1335.renderjs.kubejs.bindings.event.ChangeMoonColorJS;
import com.chen1335.renderjs.kubejs.bindings.event.ModifyMoonSizeJS;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.chen1335.renderjs.kubejs.bindings.event.RenderJSEvents.*;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    @Final
    private static ResourceLocation MOON_LOCATION;

    @Inject(method = "renderSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private void changeMoonColor(PoseStack pPoseStack, Matrix4f pProjectionMatrix, float pPartialTick, Camera pCamera, boolean pIsFoggy, Runnable pSkyFogSetup, CallbackInfo ci) {
        CHANGE_MOON_COLOR.post(new ChangeMoonColorJS(pPartialTick));
    }


    @Redirect(method = "renderSky", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", ordinal = 1))
    private void bindCustomMoonTexture(int moonTextureId, ResourceLocation resourceLocation) {
        BindCustomMoonTextureJS event = new BindCustomMoonTextureJS(moonTextureId, MOON_LOCATION);
        BIND_CUSTOM_MOON_TEXTURE.post(event);
        if (!event.isOverride()) {
            RenderSystem.setShaderTexture(0, event.getMoonTexture());
        }
    }


    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 20.0F))
    private float modifyMoonSize(float ogSize) {
        ModifyMoonSizeJS event = new ModifyMoonSizeJS(ogSize);
        MODIFY_MOON_SIZE.post(event);
        return event.getMoonSize();
    }
}
