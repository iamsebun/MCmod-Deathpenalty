package com.example.deathpenalty.logic;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * 「激活的信标范围内」判定。
 *
 * <p>与 {@link BeaconBlockEntity} 自己的作用范围保持一致：
 * <ul>
 *   <li>信标要有金字塔（{@code Levels >= 1}），无光束 / 未激活的信标不算。</li>
 *   <li>作用半径 {@code j = levels * 10 + 10}（I 级 20 格、II 级 30、III 级 40、IV 级 50）。</li>
 *   <li>水平方向 ±j；垂直方向：信标向下 j 格，向上一直延伸到世界高度。</li>
 * </ul>
 *
 * <p>整个判定只做一次几何计算（重生瞬间），不做每 tick 扫描。
 */
public final class BeaconMercy {
    private BeaconMercy() {
    }

    /** 单根信标的作用半径：I 20 / II 30 / III 40 / IV 50 格。 */
    public static int range(int levels) {
        return levels <= 0 ? 0 : levels * 10 + 10;
    }

    /** 纯几何判定，便于 GameTest 直接断言（不碰世界）。 */
    public static boolean inBeaconRange(BlockPos beacon, int levels, Vec3 point, int worldHeight) {
        if (levels <= 0) {
            return false;
        }
        int j = range(levels);
        double cx = beacon.getX() + 0.5D;
        double cz = beacon.getZ() + 0.5D;
        if (Math.abs(point.x - cx) > j || Math.abs(point.z - cz) > j) {
            return false;
        }
        if (point.y < beacon.getY() - j) {
            return false;
        }
        return point.y <= beacon.getY() + j + worldHeight;
    }

    /** 玩家当前所在位置是否被任意一根激活的信标覆盖。 */
    public static boolean covers(Player player) {
        return covers(player, player.position());
    }

    /** 指定坐标（例如重生点）是否被任意一根激活的信标覆盖。 */
    public static boolean covers(Player player, Vec3 point) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        BlockPos origin = BlockPos.containing(point);
        int chunkRadius = 4; // 最大作用半径 50 格 -> 4 个区块足够覆盖
        int pcx = origin.getX() >> 4;
        int pcz = origin.getZ() >> 4;
        int worldHeight = level.getHeight();
        for (int cx = pcx - chunkRadius; cx <= pcx + chunkRadius; cx++) {
            for (int cz = pcz - chunkRadius; cz <= pcz + chunkRadius; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue; // 未加载的区块里不可能生效（信标也不会 tick）
                }
                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    if (!(entry.getValue() instanceof BeaconBlockEntity beacon)) {
                        continue;
                    }
                    // 1.20.1 的 BeaconBlockEntity#levels 没有公开 getter，官方 NBT 里叫 "Levels"
                    int levels = beacon.getUpdateTag().getInt("Levels");
                    if (inBeaconRange(entry.getKey(), levels, point, worldHeight)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
