package com.chen1335.renderjs.client;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Renderjs.MODID, value = Dist.CLIENT)
public final class BossBars extends EventJS {
    private static final String PREFIX = "renderjs:boss_bar/";
    private static volatile BossBars active = new BossBars();
    private final Map<String, Bar> styles = new HashMap<>();

    public static void install(BossBars bars) {
        active = bars;
    }

    public Bar create(ResourceLocation id) {
        Bar bar = new Bar();
        styles.put(PREFIX + id, bar);
        return bar;
    }

    Bar lookup(Component name) {
        Bar bar = styles.get(name.getStyle().getInsertion());
        return bar != null && bar.valid() ? bar : null;
    }

    @SubscribeEvent
    public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Bar bar = active.lookup(event.getBossEvent().getName());
        if (bar == null) return;
        event.setCanceled(true);
        event.setIncrement(bar.increment());
        bar.draw(event);
    }

    public static final class Bar {
        private ResourceLocation frame, fill, overlay;
        private int width, height, left, top, length, thickness;
        private boolean showName = true;

        public Bar frame(ResourceLocation texture) {
            frame = texture;
            return this;
        }

        public Bar fill(ResourceLocation texture) {
            fill = texture;
            return this;
        }

        public Bar overlay(ResourceLocation texture) {
            overlay = texture;
            return this;
        }

        public Bar size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        public Bar progressArea(int x, int y, int width, int height) {
            left = x;
            top = y;
            length = width;
            thickness = height;
            return this;
        }

        public Bar showName(boolean visible) {
            showName = visible;
            return this;
        }

        private boolean valid() {
            return frame != null && fill != null && width > 0 && height > 0 && left >= 0 && top >= 0
                    && length > 0 && thickness > 0 && left <= width - length && top <= height - thickness;
        }

        int pixels(float progress) {
            return Math.max(0, Math.min(length, Math.round(progress * length)));
        }

        int increment() {
            return height + (showName ? 14 : 4);
        }

        private void draw(CustomizeGuiOverlayEvent.BossEventProgress event) {
            var gui = event.getGuiGraphics();
            var boss = event.getBossEvent();
            int center = gui.guiWidth() / 2;
            int x = center - width / 2;
            int y = event.getY() - 9;
            if (showName) {
                gui.drawCenteredString(Minecraft.getInstance().font, boss.getName(), center, y, 0xffffff);
                y += 10;
            }
            int visible = pixels(boss.getProgress());
            RenderSystem.enableBlend();
            gui.blit(frame, x, y, 0, 0, width, height, width, height);
            if (visible > 0) gui.blit(fill, x + left, y + top, 0, 0, visible, thickness, length, thickness);
            if (overlay != null) gui.blit(overlay, x, y, 0, 0, width, height, width, height);
            RenderSystem.disableBlend();
        }
    }
}
