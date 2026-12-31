package com.chen1335.renderjs.client;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class BossBarTest {
    public static void main(String[] args) {
        var styles = new BossBars();
        var id = new ResourceLocation("test:whale");
        var bar = styles.create(id).frame(id).fill(id).size(246, 30).progressArea(29, 16, 188, 6).showName(false);
        assert bar.pixels(-1) == 0 && bar.pixels(0) == 0;
        assert bar.pixels(0.5f) == 94 && bar.pixels(1) == 188 && bar.pixels(2) == 188;
        assert bar.increment() == 34;
        assert bar.showName(true).increment() == 44;
        var name = Component.empty().withStyle(s -> s.withInsertion("renderjs:boss_bar/test:whale")).append("A");
        var wire = Component.Serializer.fromJson(Component.Serializer.toJson(name));
        assert styles.lookup(wire) == bar;
        assert styles.lookup(Component.literal("test:whale")) == null;
        assert styles.lookup(name.copy().withStyle(s -> s.withInsertion("renderjs:boss_bar/test:other"))) == null;
        assert styles.lookup(name.copy().withStyle(s -> s.withInsertion("other"))) == null;
        assert styles.lookup(name.copy().withStyle(s -> s.withInsertion("renderjs:boss_bar/!!"))) == null;
        bar.progressArea(59, 16, 188, 6);
        assert styles.lookup(wire) == null;
        assert new BossBars().lookup(wire) == null;
        System.out.println("PASS boss bar clipping, stacking, marker round trip, fallback and reload");
    }
}
