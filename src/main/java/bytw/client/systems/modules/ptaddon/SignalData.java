/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import java.util.EnumMap;
import java.util.Map;

/**
 * Anomaly signal state for one chunk column.
 *
 * Mutable by design: the analyzer updates one instance per chunk in place as
 * block updates, chunk loads, particles and sounds arrive. {@code lastUpdated}
 * and {@code sampleCount} track the observation window so decay and ranking
 * can use them.
 *
 * Thread safety: fields are guarded by the instance monitor. The analyzer may
 * write from the client thread while a worker thread reads for ranking.
 */
public final class SignalData {
    public final int chunkX;
    public final int chunkZ;
    public final Map<SignalType, Float> signalStrengths = new EnumMap<>(SignalType.class);
    private long lastUpdated;
    private int sampleCount;

    public SignalData(int chunkX, int chunkZ) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.lastUpdated = System.currentTimeMillis();
        this.sampleCount = 1;
        for (SignalType type : SignalType.values()) {
            signalStrengths.put(type, 0f);
        }
    }

    public synchronized long lastUpdated() {
        return lastUpdated;
    }

    public synchronized int sampleCount() {
        return sampleCount;
    }

    public synchronized void addSignal(SignalType type, float strength) {
        if (strength <= 0f) return;
        float current = signalStrengths.getOrDefault(type, 0f);
        signalStrengths.put(type, Math.min(1f, current + strength));
        lastUpdated = System.currentTimeMillis();
    }

    public synchronized float getSignal(SignalType type) {
        return signalStrengths.getOrDefault(type, 0f);
    }

    public synchronized float getTotalSignal() {
        float total = 0f;
        for (float strength : signalStrengths.values()) total += strength;
        return total;
    }

    /**
     * Apply a new observation sample to this instance in place: increments the
     * sample counter, refreshes the timestamp, and adds every signal in the
     * sample. Returns {@code this} for chaining.
     */
    public synchronized SignalData recordSample(Map<SignalType, Float> sample) {
        sampleCount++;
        lastUpdated = System.currentTimeMillis();
        for (Map.Entry<SignalType, Float> e : sample.entrySet()) {
            float strength = e.getValue() == null ? 0f : e.getValue();
            if (strength <= 0f) continue;
            float current = signalStrengths.getOrDefault(e.getKey(), 0f);
            signalStrengths.put(e.getKey(), Math.min(1f, current + strength));
        }
        return this;
    }

    /** Backwards-compatible alias for {@link #recordSample(Map)} — mutates in place. */
    public SignalData withUpdatedSample(Map<SignalType, Float> newStrengths) {
        return recordSample(newStrengths);
    }

    /** Reduce every signal by {@code amount}, flooring at zero. */
    public synchronized void decay(float amount) {
        if (amount <= 0f) return;
        for (Map.Entry<SignalType, Float> e : signalStrengths.entrySet()) {
            float v = e.getValue() - amount;
            e.setValue(Math.max(0f, v));
        }
    }

    /** Strongest enabled signal type, or {@code null} when everything is below the floor. */
    public synchronized SignalType dominant(java.util.function.Predicate<SignalType> enabled, float floor) {
        SignalType best = null;
        float bestValue = floor;
        for (Map.Entry<SignalType, Float> e : signalStrengths.entrySet()) {
            if (e.getValue() > bestValue && enabled.test(e.getKey())) {
                bestValue = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    public int centerX() {
        return (chunkX << 4) + 8;
    }

    public int centerZ() {
        return (chunkZ << 4) + 8;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("SignalData{chunk=").append(chunkX).append(',').append(chunkZ);
        sb.append(", samples=").append(sampleCount);
        sb.append(", total=").append(String.format(java.util.Locale.ROOT, "%.2f", getTotalSignal()));
        synchronized (this) {
            for (Map.Entry<SignalType, Float> entry : signalStrengths.entrySet()) {
                if (entry.getValue() > 0.01f) {
                    sb.append(", ").append(entry.getKey().name()).append('=')
                        .append(String.format(java.util.Locale.ROOT, "%.2f", entry.getValue()));
                }
            }
        }
        sb.append('}');
        return sb.toString();
    }
}
