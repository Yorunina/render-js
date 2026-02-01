package com.chen1335.renderjs.kubejs.bindings.event;

import dev.latvian.mods.kubejs.client.ClientEventJS;
import net.minecraft.resources.ResourceLocation;

public class BindCustomMoonTextureJS extends ClientEventJS {

    private final int moonTextureId;
    private final ResourceLocation moonTexture;
    private boolean isOverride = false;
    public BindCustomMoonTextureJS(int moonTextureId, ResourceLocation moonTexture) {
        super();
        this.moonTextureId = moonTextureId;
        this.moonTexture = moonTexture;
    }

    public boolean isOverride() {
        return isOverride;
    }
    public void setOverride() {
        isOverride = true;
    }

    public int getMoonTextureId() {
        return moonTextureId;
    }
    public ResourceLocation getMoonTexture() {
        return moonTexture;
    }
}
