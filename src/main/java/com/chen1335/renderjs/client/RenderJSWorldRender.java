package com.chen1335.renderjs.client;

import com.chen1335.renderjs.Renderjs;
import com.chen1335.renderjs.client.renderer.ModRenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.awt.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class RenderJSWorldRender {
    public static final Logger LOGGER = LogUtils.getLogger();
    private static Minecraft minecraft;
    private static final RenderJSWorldRender instance = new RenderJSWorldRender();
    private static final CopyOnWriteArrayList<Consumer<RenderContext>> callbacks = new CopyOnWriteArrayList<>();

    public static RenderJSWorldRender getInstance() {
        return instance;
    }

    public static void init() {
        minecraft = Minecraft.getInstance();
    }

    @SubscribeEvent
    public static void RenderLevelStageEvent(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !WorldEffect.isEmpty()) {
            WorldEffect.renderAll(RenderContext.getInstance().setParam(event, getRenderBuffers().bufferSource()));
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) return;
        if (callbacks.isEmpty()) return;
        RenderContext ctx = RenderContext.getInstance().setParam(event, getRenderBuffers().bufferSource());
        for (var callback : callbacks) {
            ctx.poseStack.pushPose();
            try {
                callback.accept(ctx);
            } catch (RuntimeException ex) {
                callbacks.remove(callback);
                LOGGER.error("Disabled failing world renderer until client reload", ex);
            } finally {
                ctx.poseStack.popPose();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.enableCull();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
                RenderSystem.setShaderColor(1, 1, 1, 1);
            }
        }
    }

    public static void clearRender() {
        callbacks.clear();
        WorldEffect.clear();
    }

    public static void renderShape(PoseStack pPoseStack, VertexConsumer pConsumer, VoxelShape pShape, double pX, double pY, double pZ, float pRed, float pGreen, float pBlue, float pAlpha) {
        PoseStack.Pose posestack$pose = pPoseStack.last();
        pShape.forAllEdges((p_234280_, p_234281_, p_234282_, p_234283_, p_234284_, p_234285_) -> {
            float f = (float) (p_234283_ - p_234280_);
            float f1 = (float) (p_234284_ - p_234281_);
            float f2 = (float) (p_234285_ - p_234282_);
            float f3 = Mth.sqrt(f * f + f1 * f1 + f2 * f2);
            f /= f3;
            f1 /= f3;
            f2 /= f3;
            pConsumer.vertex(posestack$pose.pose(), (float) (p_234280_ + pX), (float) (p_234281_ + pY), (float) (p_234282_ + pZ)).color(pRed, pGreen, pBlue, pAlpha).normal(posestack$pose.normal(), f, f1, f2).endVertex();
            pConsumer.vertex(posestack$pose.pose(), (float) (p_234283_ + pX), (float) (p_234284_ + pY), (float) (p_234285_ + pZ)).color(pRed, pGreen, pBlue, pAlpha).normal(posestack$pose.normal(), f, f1, f2).endVertex();
        });
    }

    public void addWorldRender(Consumer<RenderContext> consumer) {
        callbacks.add(consumer);
    }

    @Info("RenderType uses this to make the rendered blocks penetrate the terrain (BlockOutLine, please use getTopLayerLineType())")
    public static RenderType getTopLayerType() {
        return ModRenderType.TOP_LAYER_TARGET;
    }

    @Info("The RenderType of BlockOutLine can be used to make the rendered blocks penetrate the terrain")
    public static RenderType getTopLayerLineType() {
        return ModRenderType.TOP_LAYER_LINE_TARGET;
    }

    @Info(value = "render block, can only be used in AddWorldRenderEvent", params = {
            @Param(name = "renderType", value = "@Nullable")})
    public static void renderBlock1(BlockPos blockPos, BlockState blockState,int packedLight, @Nullable RenderType renderType) {
        MultiBufferSource.BufferSource bufferSource = getRenderBuffers().bufferSource();
        PoseStack poseStack = RenderContext.instance.poseStack;
        Vec3 playerPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        poseStack.pushPose();
        try {
            poseStack.translate(blockPos.getX() - playerPos.x, blockPos.getY() - playerPos.y, blockPos.getZ() - playerPos.z);
            minecraft.getBlockRenderer().renderSingleBlock(blockState, poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, renderType);
        } finally {
            poseStack.popPose();
        }
    }

    @Info(value = "render block", params = {@Param(name = "renderType", value = "@Nullable")})
    public static void renderBlock2(PoseStack poseStack, BlockState blockState,int packedLight, @Nullable RenderType renderType) {
        minecraft.getBlockRenderer().renderSingleBlock(blockState, poseStack, getRenderBuffers().bufferSource(), packedLight, OverlayTexture.NO_OVERLAY, net.minecraftforge.client.model.data.ModelData.EMPTY, renderType);
    }


    @Info(value = "render block,with full param", params = {@Param(name = "renderType", value = "@Nullable"), @Param(name = "modelData", value = "@Nullable")})
    public static void renderSingleBlock(BlockState blockState, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay, @Nullable ModelData modelData, RenderType renderType) {
        minecraft.getBlockRenderer().renderSingleBlock(blockState, poseStack, bufferSource, packedLight, packedOverlay, modelData == null ? ModelData.EMPTY : modelData, renderType);
    }

    @Info(value = "Drawing block border lines can only be used in AddWorldRenderEvent", params = {@Param(name = "renderType", value = "@Nullable")})
    public static void renderBlockOutLine1(BlockPos blockPos, BlockState blockState, @Nullable RenderType renderType, String color) {
        if (!blockState.isAir()) {
            MultiBufferSource.BufferSource bufferSource = getRenderBuffers().bufferSource();
            Vec3 playerPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            PoseStack poseStack = RenderContext.instance.poseStack;

            RenderType renderType1 = renderType == null ? RenderType.lines() : renderType;
            VertexConsumer vertexconsumer = bufferSource.getBuffer(renderType1);
            getInstance().renderHitOutline(poseStack, vertexconsumer, Minecraft.getInstance().gameRenderer.getMainCamera().getEntity(), playerPos.x, playerPos.y, playerPos.z, blockPos, blockState, color);
            bufferSource.endBatch(renderType1);
        }
    }


    @Info(value = "render block out lines", params = {@Param(name = "renderType", value = "@Nullable")})
    public static void renderBlockOutLine2(PoseStack poseStack, BlockPos blockPos, BlockState blockState, @Nullable RenderType renderType, String color) {
        if (!blockState.isAir()) {
            MultiBufferSource.BufferSource bufferSource = getRenderBuffers().bufferSource();
            Vec3 playerPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            RenderType renderType1 = renderType == null ? RenderType.lines() : renderType;
            VertexConsumer vertexconsumer = bufferSource.getBuffer(renderType1);
            getInstance().renderHitOutline(poseStack, vertexconsumer, Minecraft.getInstance().gameRenderer.getMainCamera().getEntity(), playerPos.x, playerPos.y, playerPos.z, blockPos, blockState, color);
        }
    }

    @Info(value = "renderItem")
    public static void renderItem(PoseStack pMatrixStack, ItemStack itemStack, int packedLight, Level level) {
        MultiBufferSource.BufferSource bufferSource = getRenderBuffers().bufferSource();
        minecraft.getItemRenderer().renderStatic(itemStack, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, pMatrixStack, bufferSource, level, minecraft.player.getId());
    }
    @Info(value = "renderItem")
    public static void renderStatic(ItemStack itemStack, ItemDisplayContext itemDisplayContext, int combinedLight, int combinedOverlay, PoseStack poseStack, MultiBufferSource bufferSource, @Nullable Level pLevel, int pSeed) {
        minecraft.getItemRenderer().renderStatic(itemStack, itemDisplayContext, combinedLight, combinedOverlay, poseStack, bufferSource, pLevel, pSeed);
    }

    public static BakedModel getBlockModel(BlockState blockState) {
        return minecraft.getBlockRenderer().getBlockModel(blockState);
    }

    @Info(value = "getPackedLight")
    public static int getPackedLight(int BlockLight,int SkyLight){
        return LightTexture.pack(BlockLight, SkyLight);
    }
    public static BlockColors getBlockColors() {
        return minecraft.getBlockColors();
    }

    public static RenderBuffers getRenderBuffers() {
        return minecraft.renderBuffers();
    }

    public static ModelBlockRenderer getModelRenderer() {
        return minecraft.getBlockRenderer().getModelRenderer();
    }

    public void renderHitOutline(PoseStack pPoseStack, VertexConsumer pConsumer, Entity pEntity, double pCamX, double pCamY, double pCamZ, BlockPos pPos, BlockState pState, String color) {
        Color colornm = Color.decode(color);
        renderShape(pPoseStack, pConsumer, pState.getShape(pEntity.level(), pPos, CollisionContext.of(pEntity)), (double) pPos.getX() - pCamX, (double) pPos.getY() - pCamY, (double) pPos.getZ() - pCamZ,
                colornm.getRed()/ 255.0F, colornm.getGreen() / 255.0F, colornm.getBlue() / 255.0F, 0.4F);
    }

    public static class RenderContext {
        private static final RenderContext instance = new RenderContext();
        public MultiBufferSource.BufferSource bufferSource;
        public RenderJSWorldRender worldRender = RenderJSWorldRender.getInstance();
        public Camera camera;
        public LevelRenderer levelRenderer;
        public PoseStack poseStack;
        public Matrix4f projectionMatrix;
        public int renderTick;
        public float partialTick;
        public Frustum frustum;

        public static RenderContext getInstance() {
            return instance;
        }

        public RenderContext setParam(RenderLevelStageEvent event, MultiBufferSource.BufferSource bufferSource) {
            this.levelRenderer = event.getLevelRenderer();
            this.poseStack = event.getPoseStack();
            this.projectionMatrix = event.getProjectionMatrix();
            this.renderTick = event.getRenderTick();
            this.partialTick = event.getPartialTick();
            this.camera = event.getCamera();
            this.frustum = event.getFrustum();
            this.bufferSource = bufferSource;
            return this;
        }
    }
}