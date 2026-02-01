package com.chen1335.renderjs.kubejs.bindings.event;

import dev.latvian.mods.kubejs.client.ClientEventJS;
import net.minecraft.world.item.ItemStack;

public class ChangeMoonColorJS extends ClientEventJS {

    private final float partialTick;

    public ChangeMoonColorJS(float pPartialTick) {
        super();
        this.partialTick = pPartialTick;
    }

    public float getPartialTick() {
        return partialTick;
    }

}
