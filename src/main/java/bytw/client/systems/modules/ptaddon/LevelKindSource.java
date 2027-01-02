/*
 * This file is part of the Bytw Client distribution (https://github.com/ninokiru/Bytw-Client-Minecraft).
 * Copyright (c) Bytw Client.
 */

package bytw.client.systems.modules.ptaddon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Live {@link KindSource} over the client level.
 *
 * Never triggers a chunk load: unloaded chunks read as air, and empty
 * sections are skipped via the section's {@code hasOnlyAir} flag. A shared
 * cursor keeps the hot loop allocation-free.
 */
public final class LevelKindSource implements KindSource {
    private final ClientLevel level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private LevelKindSource(ClientLevel level) {
        this.level = level;
    }

    public static @Nullable LevelKindSource current() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return null;
        ClientLevel level = mc.level;
        if (level == null) return null;
        return new LevelKindSource(level);
    }

    @Override
    public BlockKind get(int x, int y, int z) {
        if (y < minY() || y > maxY()) return BlockKind.AIR;
        if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) return BlockKind.AIR;
        cursor.set(x, y, z);
        BlockState state = level.getBlockState(cursor);
        return PtBlockUtil.kind(state);
    }

    @Override
    public int minY() {
        return level.getMinY();
    }

    @Override
    public int maxY() {
        return level.getMaxY();
    }

    @Override
    public boolean isLoaded(int chunkX, int chunkZ) {
        return level.getChunkSource().hasChunk(chunkX, chunkZ);
    }

    @Override
    public boolean isSectionEmpty(int chunkX, int sectionY, int chunkZ) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return true;
        int index = chunk.getSectionIndex(sectionY << 4);
        LevelChunkSection[] sections = chunk.getSections();
        if (index < 0 || index >= sections.length) return true;
        LevelChunkSection section = sections[index];
        return section == null || section.hasOnlyAir();
    }

    @Override
    public List<BlockEntityInfo> blockEntities(int chunkX, int chunkZ) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return List.of();

        Map<BlockPos, BlockEntity> map = chunk.getBlockEntities();
        if (map.isEmpty()) return List.of();

        List<BlockEntityInfo> out = new ArrayList<>(map.size());
        for (BlockEntity be : map.values()) {
            Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
            String path = id == null ? "" : id.getPath();
            BlockPos pos = be.getBlockPos();
            out.add(new BlockEntityInfo(path, pos.getX(), pos.getY(), pos.getZ()));
        }
        return out;
    }

    @Override
    public String dimensionId() {
        return level.dimension().toString();
    }
}
