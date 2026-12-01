package com.example.deathpenalty.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

final class BeaconMercy {
    private static final int MAX_RANGE = 50;

    static boolean coversRespawn(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        AABB playerBounds = player.getBoundingBox();
        BlockPos position = player.blockPosition();
        int reach = MAX_RANGE + 1; // 信标方块本身宽一格，玩家也有碰撞箱。
        int minX = SectionPos.blockToSectionCoord(position.getX() - reach);
        int maxX = SectionPos.blockToSectionCoord(position.getX() + reach);
        int minZ = SectionPos.blockToSectionCoord(position.getZ() - reach);
        int maxZ = SectionPos.blockToSectionCoord(position.getZ() + reach);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof BeaconBlockEntity beacon && !beacon.isRemoved()
                            && !beacon.getBeamSections().isEmpty()) {
                        // 沿用原版信标的方形范围和向上延伸规则。
                        int range = beacon.saveWithoutMetadata().getInt("Levels") * 10 + 10;
                        AABB bounds = new AABB(beacon.getBlockPos()).inflate(range)
                                .expandTowards(0, level.getHeight(), 0);
                        if (bounds.intersects(playerBounds)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private BeaconMercy() {
    }
}
