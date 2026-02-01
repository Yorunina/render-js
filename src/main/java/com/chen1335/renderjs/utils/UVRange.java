package com.chen1335.renderjs.utils;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class UVRange {
    public static final Codec<UVRange> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CodecUtils.getClampedFloat(0F, 1.0F).optionalFieldOf("minU", 0F).forGetter(UVRange::getMinU),
            CodecUtils.getClampedFloat(0F, 1.0F).optionalFieldOf("minV", 0F).forGetter(UVRange::getMinV),
            CodecUtils.getClampedFloat(0F, 1.0F).optionalFieldOf("maxU", 1.0F).forGetter(UVRange::getMaxU),
            CodecUtils.getClampedFloat(0F, 1.0F).optionalFieldOf("maxV", 1.0F).forGetter(UVRange::getMaxV)
    ).apply(instance, UVRange::new));
    private final float minU;
    private final float minV;
    private final float maxU;
    private final float maxV;

    public UVRange(float minU, float minV, float maxU, float maxV) {
        this.minU = minU;
        this.minV = minV;
        this.maxU = maxU;
        this.maxV = maxV;
    }

    public float getMinU() {
        return this.minU;
    }

    public float getMaxU() {
        return this.maxU;
    }

    public float getMinV() {
        return this.minV;
    }

    public float getMaxV() {
        return this.maxV;
    }

    public static UVRange of() {
        return new UVRange(0, 0, 1, 1);
    }

    public static final UVRange[] TEXTURE_FACES = new UVRange[]{
            new UVRange(0, 0, 1.0F / 3.0F, 1.0F / 2.0F), // bottom
            new UVRange(1.0F / 3.0F, 1.0F / 2.0F, 2.0F / 3.0F, 1), // north
            new UVRange(2.0F / 3.0F, 0, 1, 1.0F / 2.0F), // south
            new UVRange(1.0F / 3.0F, 0, 2.0F / 3.0F, 1.0F / 2.0F), // top
            new UVRange(2.0F / 3.0F, 1.0F / 2.0F, 1, 1), // east
            new UVRange(0, 1.0F / 2.0F, 1.0F / 3.0F, 1) // west
    };
}
