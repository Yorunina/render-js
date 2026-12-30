package com.chen1335.renderjs.client.shader;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, value = Dist.CLIENT)
public final class EntityPostEffects {
    private static final float OUTER_RADIUS = 10.0F;
    private static final float MAX_DISTANCE = 128.0F;
    private static final float MAX_DISTANCE_SQ = MAX_DISTANCE * MAX_DISTANCE;
    private static final Matrix4f INVERSE_MAT = new Matrix4f();

    private record Target(Entity entity, ResourceLocation shader) {}
    private static final List<Target> TARGETS = new ArrayList<>();
    private static ClientLevel trackedLevel;
    private static volatile Map<ResourceLocation, ResourceLocation> registrations = Map.of();
    private static Map<ResourceLocation, ResourceLocation> trackedRegistrations = Map.of();
    private static ResourceLocation chainResource;
    private static ExtendedPostChain chain;

    private EntityPostEffects() {}

    // Script loading can precede client setup. Only publish IDs here; GL work belongs to the render thread.
    public static void registerShaderEntity(String entityId, String shaderResource) {
        var updated = new HashMap<>(registrations);
        updated.put(new ResourceLocation(entityId), new ResourceLocation(shaderResource));
        registrations = Map.copyOf(updated);
    }

    public static void clearRegistrations() {
        registrations = Map.of();
    }

    @Mod.EventBusSubscriber(modid = Renderjs.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ReloadEvents {
        @SubscribeEvent
        public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> closeChain());
        }
    }

    private static void closeChain() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
        chainResource = null;
    }

    private static void track(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        ResourceLocation shader = id == null ? null : trackedRegistrations.get(id);
        if (shader != null) {
            TARGETS.add(new Target(entity, shader));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() == trackedLevel && !trackedRegistrations.isEmpty()) {
            track(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() == trackedLevel && !TARGETS.isEmpty()) {
            TARGETS.removeIf(target -> target.entity() == event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() == trackedLevel) {
            TARGETS.clear();
            trackedLevel = null;
            closeChain();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || event.getFrustum() == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        // Seed once per world or script reload, including entities that joined before registration.
        var current = registrations;
        if (trackedLevel != level || trackedRegistrations != current) {
            if (chainResource != null) {
                closeChain();
                minecraft.getMainRenderTarget().bindWrite(false);
            }
            trackedLevel = level;
            trackedRegistrations = current;
            TARGETS.clear();
            if (!current.isEmpty()) {
                level.entitiesForRendering().forEach(EntityPostEffects::track);
            }
        }
        if (TARGETS.isEmpty()) {
            return;
        }

        Camera camera = event.getCamera();
        Frustum frustum = event.getFrustum();
        float frameTime = event.getPartialTick();
        Vec3 camPos = camera.getPosition();
        double closestDistSq = Double.POSITIVE_INFINITY;
        double closestX = 0.0;
        double closestY = 0.0;
        double closestZ = 0.0;

        ResourceLocation closestShader = null;
        for (Target target : TARGETS) {
            Entity entity = target.entity();
            if (entity.isRemoved() || level.getEntity(entity.getId()) != entity) {
                continue;
            }
            double x = Mth.lerp(frameTime, entity.xo, entity.getX());
            double y = Mth.lerp(frameTime, entity.yo, entity.getY()) + entity.getBbHeight() * 0.5F;
            double z = Mth.lerp(frameTime, entity.zo, entity.getZ());
            double distSq = camPos.distanceToSqr(x, y, z);
            if (distSq > MAX_DISTANCE_SQ || distSq >= closestDistSq) {
                continue;
            }
            if (!frustum.isVisible(new AABB(
                    x - OUTER_RADIUS, y - OUTER_RADIUS, z - OUTER_RADIUS,
                    x + OUTER_RADIUS, y + OUTER_RADIUS, z + OUTER_RADIUS
            ))) {
                continue;
            }
            closestShader = target.shader();
            closestDistSq = distSq;
            closestX = x;
            closestY = y;
            closestZ = z;
        }

        if (closestShader == null) {
            return;
        }

        // Load on first use, remembering failures until a reload instead of retrying every frame.
        if (!closestShader.equals(chainResource)) {
            closeChain();
            chainResource = closestShader;
            try {
                chain = new ExtendedPostChain(closestShader);
            } catch (Exception e) {
                Renderjs.LOGGER.error("Failed to load entity post effect {}", closestShader, e);
            } finally {
                minecraft.getMainRenderTarget().bindWrite(false);
            }
        }
        if (chain == null) {
            return;
        }

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(Axis.XP.rotationDegrees(camera.getXRot()));
        poseStack.mulPose(Axis.YP.rotationDegrees(camera.getYRot() + 180.0F));
        poseStack.translate(closestX - camPos.x, closestY - camPos.y, closestZ - camPos.z);

        Matrix4f projection = event.getProjectionMatrix();
        EffectInstance shader = chain.getMainShader();
        shader.safeGetUniform("InverseTransformMatrix").set(INVERSE_MAT.identity().mul(projection).mul(poseStack.last().pose()).invert());
        shader.safeGetUniform("ProjectionMatrix").set(projection);
        shader.safeGetUniform("ViewMatrix").set(poseStack.last().pose());

        RenderSystem.depthMask(false);
        try {
            chain.process(frameTime);
        } finally {
            minecraft.getMainRenderTarget().bindWrite(false);
            RenderSystem.depthMask(true);
        }
    }
}
