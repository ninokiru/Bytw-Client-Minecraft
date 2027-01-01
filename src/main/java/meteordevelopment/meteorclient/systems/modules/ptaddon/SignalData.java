/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.ptaddon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.EnumMap;
import java.util.Map;

/**
 * Represents anomaly signal data at a specific chunk position.
 */
public class SignalData {
    public final ChunkPos chunkPos;
    public final Map<SignalType, Float> signalStrengths;
    public final long lastUpdated;
    public final int sampleCount;

    public SignalData(ChunkPos chunkPos) {
        this.chunkPos = chunkPos;
        this.signalStrengths = new EnumMap<>(SignalType.class);
        this.lastUpdated = System.currentTimeMillis();
        this.sampleCount = 1;
        
        // Initialize all signal types to 0
        for (SignalType type : SignalType.values()) {
            signalStrengths.put(type, 0.0f);
        }
    }

    public void addSignal(SignalType type, float strength) {
        float current = signalStrengths.getOrDefault(type, 0.0f);
        signalStrengths.put(type, Math.min(1.0f, current + strength));
    }

    public float getSignal(SignalType type) {
        return signalStrengths.getOrDefault(type, 0.0f);
    }

    public float getTotalSignal() {
        float total = 0;
        for (float strength : signalStrengths.values()) {
            total += strength;
        }
        return total;
    }

    public SignalData withUpdatedSample(Map<SignalType, Float> newStrengths) {
        SignalData updated = new SignalData(chunkPos);
        updated.signalStrengths.putAll(this.signalStrengths);
        for (Map.Entry<SignalType, Float> entry : newStrengths.entrySet()) {
            updated.addSignal(entry.getKey(), entry.getValue());
        }
        // Note: sampleCount and lastUpdated would need to be mutable in real implementation
        return updated;
    }

    public BlockPos getCenterPos() {
        return new BlockPos(chunkPos.getMinBlockX() + 8, 64, chunkPos.getMinBlockZ() + 8);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("SignalData{chunk=").append(chunkPos.toString());
        sb.append(", total=").append(String.format("%.2f", getTotalSignal()));
        for (Map.Entry<SignalType, Float> entry : signalStrengths.entrySet()) {
            if (entry.getValue() > 0.01f) {
                sb.append(", ").append(entry.getKey().name()).append("=").append(String.format("%.2f", entry.getValue()));
            }
        }
        sb.append("}");
        return sb.toString();
    }
}