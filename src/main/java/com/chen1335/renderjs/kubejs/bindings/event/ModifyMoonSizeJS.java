package com.chen1335.renderjs.kubejs.bindings.event;

import dev.latvian.mods.kubejs.client.ClientEventJS;

public class ModifyMoonSizeJS extends ClientEventJS {

    private float moonSize;
    public ModifyMoonSizeJS(float moonSize) {
        super();
        this.moonSize = moonSize;
    }

    public float getMoonSize() {
        return moonSize;
    }
    public void setMoonSize(float moonSize) {
        this.moonSize = moonSize;
    }

}
