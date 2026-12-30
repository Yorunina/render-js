package com.chen1335.renderjs.client;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, value = Dist.CLIENT)
public final class RenderJSEffects {
    private static boolean hideFire;

    private RenderJSEffects() {}

    public static void updateBlockHighlights(CompoundTag data) {
        BlockHighlights.update(data);
    }

    public static void setNoFireRender(boolean value) {
        hideFire = value;
    }

    @SubscribeEvent
    public static void overlay(RenderBlockScreenEffectEvent event) {
        if (hideFire && event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        hideFire = false;
    }

    public static void spawnShockwave(int durationTicks) {
        spawnShockwaveByStyle(durationTicks, Shockwaves.ShockwaveStyle.DEFAULT);
    }

    public static void spawnShockwaveByStyle(int durationTicks, Shockwaves.ShockwaveStyle style) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        Vec3 center = player.getEyePosition(0).add(player.getViewVector(0).scale(style.forwardOffset));
        spawnShockwaveAt(durationTicks, style, center, player.getViewYRot(0), player.getViewXRot(0));
    }

    public static void spawnShockwaveAt(int durationTicks, Shockwaves.ShockwaveStyle style, Vec3 position, float yaw, float pitch) {
        Shockwaves.addShockwave(durationTicks, style, position, yaw, pitch);
    }

    public static void renderEntity(GuiGraphics graphics, int x, int y, int scale, float mouseX, float mouseY, LivingEntity entity) {
        if (entity == null) return;
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, x, y, scale, mouseX, mouseY, entity);
    }

    public static boolean isKeyDown(int keyCode) {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), keyCode);
    }
}
