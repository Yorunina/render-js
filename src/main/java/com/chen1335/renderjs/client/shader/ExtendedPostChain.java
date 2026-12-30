package com.chen1335.renderjs.client.shader;

import com.chen1335.renderjs.mixin.PostChainAccessor;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.List;

class ExtendedPostChain extends PostChain {
    ExtendedPostChain(ResourceLocation resource) throws IOException {
        super(
                Minecraft.getInstance().getTextureManager(),
                Minecraft.getInstance().getResourceManager(),
                Minecraft.getInstance().getMainRenderTarget(),
                resource
        );
        Window window = Minecraft.getInstance().getWindow();
        this.resize(window.getWidth(), window.getHeight());
    }

    public EffectInstance getMainShader() {
        List<PostPass> passes = ((PostChainAccessor) this).renderjs$getPasses();
        return passes.get(0).getEffect();
    }

    @Override
    public void process(float partialTicks) {
        Window window = Minecraft.getInstance().getWindow();
        PostChainAccessor accessor = (PostChainAccessor) this;
        if (accessor.renderjs$getScreenWidth() != window.getWidth() || accessor.renderjs$getScreenHeight() != window.getHeight()) {
            this.resize(window.getWidth(), window.getHeight());
        }
        super.process(partialTicks);
    }
}
