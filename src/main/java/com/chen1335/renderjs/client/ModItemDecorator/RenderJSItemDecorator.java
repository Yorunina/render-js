package com.chen1335.renderjs.client.ModItemDecorator;

import com.chen1335.renderjs.Renderjs;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.IItemDecorator;

import java.util.function.Consumer;

@OnlyIn(Dist.CLIENT)
public class RenderJSItemDecorator implements IItemDecorator {
    private volatile Consumer<renderContext> consumer;

    public RenderJSItemDecorator(Consumer<renderContext> consumer) {
        this.consumer = consumer;
    }

    public void setRender(Consumer<renderContext> consumer) {
        this.consumer = consumer;
    }

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        draw(new renderContext(guiGraphics, font, stack, xOffset, yOffset));
        return true;
    }

    void draw(renderContext ctx) {
        var current = consumer;
                if (current == null) return;
                try {
                    current.accept(ctx);
        } catch (RuntimeException ex) {
            consumer = null;
            Renderjs.LOGGER.error("Disabled failing item decorator until client reload", ex);
        } finally {
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    public static class renderContext {
        public final Font font;
        public final ItemStack itemStack;
        public final int xOffset;
        public final int yOffset;
        public final GuiGraphics guiGraphics;

        public renderContext(GuiGraphics guiGraphics, Font font, ItemStack itemStack, int xOffset, int yOffset) {
            this.font = font;
            this.itemStack = itemStack;
            this.xOffset = xOffset;
            this.yOffset = yOffset;
            this.guiGraphics = guiGraphics;
        }
    }
}
