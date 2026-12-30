package com.chen1335.renderjs.mixin;

import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(PostChain.class)
public interface PostChainAccessor {
    @Accessor("passes")
    List<PostPass> renderjs$getPasses();

    @Accessor("screenWidth")
    int renderjs$getScreenWidth();

    @Accessor("screenHeight")
    int renderjs$getScreenHeight();
}
