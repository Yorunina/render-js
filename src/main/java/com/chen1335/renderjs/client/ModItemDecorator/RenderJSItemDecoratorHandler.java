package com.chen1335.renderjs.client.ModItemDecorator;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.concurrent.ConcurrentHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class RenderJSItemDecoratorHandler {
    private static final RenderJSItemDecoratorHandler instance = new RenderJSItemDecoratorHandler();
    private static final Decorators global = new Decorators();
    private static final Map<Item, Decorators> byItem = new ConcurrentHashMap<>();

    public static RenderJSItemDecoratorHandler getInstance() {
        return instance;
    }

    public static void clear() {
        global.clear();
        byItem.clear();
    }

    public static void render(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        var local = byItem.get(stack.getItem());
        if (local == null && global.active.length == 0) return;
        var ctx = new RenderJSItemDecorator.renderContext(graphics, font, stack, x, y);
        if (local != null) {
            for (var decorator : local.active) decorator.draw(ctx);
        }
        for (var decorator : global.active) decorator.draw(ctx);
    }

    public RenderJSItemDecorator register(Item item, String id, Consumer<RenderJSItemDecorator.renderContext> consumer) {
        return byItem.computeIfAbsent(item, key -> new Decorators()).put(id, consumer);
    }

    public RenderJSItemDecorator registerForAllItem(String id, Consumer<RenderJSItemDecorator.renderContext> consumer) {
        return global.put(id, consumer);
    }

    private static final class Decorators {
        private final Map<String, RenderJSItemDecorator> entries = new LinkedHashMap<>();
        private volatile RenderJSItemDecorator[] active = new RenderJSItemDecorator[0];

        synchronized RenderJSItemDecorator put(String id, Consumer<RenderJSItemDecorator.renderContext> consumer) {
            var decorator = entries.get(id);
            if (decorator == null) {
                decorator = new RenderJSItemDecorator(consumer);
                entries.put(id, decorator);
                active = entries.values().toArray(RenderJSItemDecorator[]::new);
            } else {
                decorator.setRender(consumer);
            }
            return decorator;
        }

        synchronized void clear() {
            entries.clear();
            active = new RenderJSItemDecorator[0];
        }
    }
}
