package com.chen1335.renderjs.mixin;

import com.chen1335.renderjs.Renderjs;
import dev.latvian.mods.kubejs.script.ScriptType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(dev.latvian.mods.kubejs.script.ScriptManager.class)
public class ScriptManagerMixin {
    @Shadow(remap = false)
    @Final
    public ScriptType scriptType;

    @Inject(method = "reload", at = @At("HEAD"), remap = false)
    private void renderjs$beforeReload(CallbackInfo ci) {
        if (scriptType == ScriptType.CLIENT) Renderjs.beginClientReload();
    }

    @Inject(method = "reload", at = @At("RETURN"), remap = false)
    private void renderjs$afterReload(CallbackInfo ci) {
        if (scriptType == ScriptType.CLIENT && Renderjs.CLIENT_INIT) Renderjs.reloadRenders();
    }
}
