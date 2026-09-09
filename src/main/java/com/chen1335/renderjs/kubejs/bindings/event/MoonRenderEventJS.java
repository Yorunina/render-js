package com.chen1335.renderjs.kubejs.bindings.event;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

public class MoonRenderEventJS extends EventJS {
    @Nullable
    private final ClientLevel level;
    private final float partialTick;
    private final int moonPhase;
    private ResourceLocation texture;
    private float size;
    private float red = 1.0F;
    private float green = 1.0F;
    private float blue = 1.0F;
    private float alpha;
    private boolean colorChanged;

    public MoonRenderEventJS(@Nullable ClientLevel level, float partialTick, int moonPhase, ResourceLocation texture, float size, float alpha) {
        this.level = level;
        this.partialTick = partialTick;
        this.moonPhase = moonPhase;
        this.texture = texture;
        this.size = size;
        this.alpha = alpha;
    }

    @Nullable
    @Info("The client level currently rendering the sky")
    public ClientLevel getLevel() {
        return level;
    }

    @Info("Partial tick for the current frame")
    public float getPartialTick() {
        return partialTick;
    }

    @Info("Vanilla moon phase, 0-7")
    public int getMoonPhase() {
        return moonPhase;
    }

    @Info("Texture used for the moon quad")
    public ResourceLocation getTexture() {
        return texture;
    }

    @Info("Replace the moon texture")
    public void setTexture(ResourceLocation texture) {
        if (texture != null) {
            this.texture = texture;
        }
    }

    @Info("Moon quad size. Vanilla is 20")
    public float getSize() {
        return size;
    }

    @Info("Set moon quad size. Vanilla is 20")
    public void setSize(float size) {
        this.size = size;
    }

    @Info("Set moon shader color, keeping the current alpha (vanilla rain fade)")
    public void setColor(float r, float g, float b) {
        setColor(r, g, b, this.alpha);
    }

    @Info("Set moon shader color including alpha")
    public void setColor(float r, float g, float b, float a) {
        this.red = r;
        this.green = g;
        this.blue = b;
        this.alpha = a;
        this.colorChanged = true;
    }

    public float getRed() {
        return red;
    }

    public float getGreen() {
        return green;
    }

    public float getBlue() {
        return blue;
    }

    public float getAlpha() {
        return alpha;
    }

    @HideFromJS
    public boolean hasColorChanged() {
        return colorChanged;
    }
}
