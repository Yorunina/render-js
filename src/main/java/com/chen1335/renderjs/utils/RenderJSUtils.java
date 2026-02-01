package com.chen1335.renderjs.utils;


import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.awt.*;

public class RenderJSUtils {


    @Info("Draw texture (rotatable and scalable)")
    public static void blit(GuiGraphics guiGraphics,
                            ResourceLocation pAtlasLocation,
                            double x,
                            double y,
                            float scaleX,
                            float scaleY,
                            float rotate,
                            int uOffset,
                            int vOffset,
                            int uWidth,
                            int vHeight,
                            int textureWidth,
                            int textureHeight) {
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotate));
        poseStack.scale(scaleX, scaleY, 1);
        poseStack.translate((double) -uWidth / 2, -(double) vHeight / 2, 0);
        guiGraphics.blit(pAtlasLocation, 0, 0, uOffset, vOffset, uWidth, vHeight, textureWidth, textureHeight);
        poseStack.popPose();
    }


    public static void fill(GuiGraphics guiGraphics,
                            int pMinX,
                            int pMinY,
                            int pMaxX,
                            int pMaxY,
                            int pRed,
                            int pGreen,
                            int pBlue,
                            int pAlpha) {
        guiGraphics.fill(pMinX, pMinY, pMaxX, pMaxY, new Color(pRed, pGreen, pBlue, pAlpha).getRGB());
    }


    public static void fillRect(GuiGraphics guiGraphics, double pX, double pY, int pWidth, int pHeight, int pRed, int pGreen, int pBlue, int pAlpha) {
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder pRenderer = tesselator.getBuilder();
        Matrix4f matrix4f = guiGraphics.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        pRenderer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        pRenderer.vertex(matrix4f, (float) pX, (float) pY, 0.0F).color(pRed, pGreen, pBlue, pAlpha).endVertex();
        pRenderer.vertex(matrix4f, (float) pX, (float) pY + pHeight, 0.0F).color(pRed, pGreen, pBlue, pAlpha).endVertex();
        pRenderer.vertex(matrix4f, (float) pX + pWidth, (float) pY + pHeight, 0.0F).color(pRed, pGreen, pBlue, pAlpha).endVertex();
        pRenderer.vertex(matrix4f, (float) pX + pWidth, (float) pY, 0.0F).color(pRed, pGreen, pBlue, pAlpha).endVertex();
        BufferUploader.drawWithShader(pRenderer.end());
    }
}
