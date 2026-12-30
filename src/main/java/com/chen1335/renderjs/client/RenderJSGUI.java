package com.chen1335.renderjs.client;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class RenderJSGUI extends GuiGraphics {

    public static RenderJSGUI instance;
    private static final CopyOnWriteArrayList<Consumer<renderContext>> callbacks = new CopyOnWriteArrayList<>();

    private final Minecraft minecraft;

    public RenderJSGUI(Minecraft minecraft) {
        super(minecraft, minecraft.renderBuffers().bufferSource());
        this.minecraft = minecraft;
    }

    public static RenderJSGUI getInstance() {
        return instance;
    }

    public static void clearRender() {
        callbacks.clear();
    }

    public void addRender(Consumer<renderContext> consumer) {
        callbacks.add(consumer);
    }

    @SubscribeEvent
    public static void RenderGuiEvent(RenderGuiEvent.Post event) {
        if (callbacks.isEmpty()) return;
        var ctx = renderContext.instance.setContext(event);
        var pose = ctx.guiGraphics.pose();
        for (var callback : callbacks) {
            pose.pushPose();
            try {
                callback.accept(ctx);
            } catch (RuntimeException ex) {
                callbacks.remove(callback);
                Renderjs.LOGGER.error("Disabled failing GUI renderer until client reload", ex);
            } finally {
                pose.popPose();
                RenderSystem.enableDepthTest();
                RenderSystem.setShaderColor(1, 1, 1, 1);
            }
        }
    }

    @Info("drawCenteredString")
    public void drawCenteredStringJS(Font font, Component component, int x, int y, int color) {
        this.drawCenteredString(font, component, x, y, color);
    }

    @Info("drawString")
    public void drawStringJS(Font font, Component component, int x, int y, int color, boolean dropShadow) {
        this.drawString(font, component, x, y, color, dropShadow);
    }

    @Info(value = "drawString")
    public void drawInBatchJS(Component pText, float pX, float pY, int pColor, boolean pDropShadow, Matrix4f pMatrix, MultiBufferSource pBuffer, Font.DisplayMode pDisplayMode, int pBackgroundColor, int pPackedLightCoords) {
        this.getFont().drawInBatch(pText, pX, pY, pColor, pDropShadow, pMatrix, pBuffer, pDisplayMode, pBackgroundColor, pPackedLightCoords);
    }

    @Info("rgba color to int color")
    public int rgbaColor(int r, int g, int b, int a) {
        return new Color(r, g, b, a).getRGB();
    }

    @Info("drawTexture,Texture size:256x256")
    public void blitJS(ResourceLocation textureLocation, int x, int y, int uOffset, int vOffset, int uWidth, int vHeight) {
        this.blitJS(textureLocation, x, y,0, uOffset, vOffset, uWidth, vHeight,256,256);
    }

    @Info("drawTexture")
    public void blitJS(ResourceLocation textureLocation, int x, int y, int blitOffset, float uOffset, float vOffset, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        super.blit(textureLocation, x, y, blitOffset, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
    }

    @Info("get font")
    public Font getFont() {
        return this.minecraft.font;
    }

    public static class renderContext {
        public static renderContext instance = new renderContext();
        public Window window;
        public GuiGraphics guiGraphics;
        public float partialTick;

                public renderContext setContext(RenderGuiEvent.Post event) {
            this.window = event.getWindow();
            this.guiGraphics = event.getGuiGraphics();
            this.partialTick = event.getPartialTick();
            return this;
        }
    }
}
