package com.clutch;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Builds and clears the arena. Only ever touches the mod's own dimension. */
public final class ArenaGenerator {
    public static final int FLOOR_Y = 64, MAX_HEIGHT = 120, REACH = 20;

    public static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    public static void floor(ServerLevel level, int centreX, int radius, boolean twoWide, Block block) {
        for (int x = -radius; x <= radius + (twoWide ? 1 : 0); x++)
            for (int z = -radius; z <= radius; z++)
                set(level, new BlockPos(centreX + x, FLOOR_Y, z), block);
    }

    public static void build(ServerLevel level, ClutchChallenge c, Difficulty d, int height, boolean obstacles, Random random) {
        clear(level);
        int radius = c.has(ClutchChallenge.Mod.SMALL) || c.has(ClutchChallenge.Mod.TWO_WIDE) ? 0 : d.radius;
        int top = FLOOR_Y + height;
        int wallX = c.has(ClutchChallenge.Mod.FAR_WALL) ? 3 : 2;
        if (c.scene() != ClutchChallenge.Scene.VOID) {
            Block floor = c.surface() == Blocks.HONEY_BLOCK ? Blocks.STONE : c.surface();
            floor(level, 0, radius, c.has(ClutchChallenge.Mod.TWO_WIDE), floor);
        }
        switch (c.scene()) {
            case WALL -> {
                Block wall = c.surface() == Blocks.HONEY_BLOCK ? Blocks.HONEY_BLOCK : Blocks.STONE;
                for (int y = FLOOR_Y + 1; y <= top; y++)
                    for (int z = -2; z <= 2; z++) set(level, new BlockPos(wallX - 1, y, z), wall);
            }
            case OVERHANG -> {
                for (int y = FLOOR_Y + 6; y < top; y += 5) set(level, new BlockPos(1, y, 0), Blocks.STONE);
            }
            case VOID -> {
                if (c.targets().contains(Blocks.GOLD_BLOCK)) {
                    for (int x = 4; x <= 4 + d.radius; x++)
                        for (int z = -d.radius; z <= d.radius; z++) set(level, new BlockPos(x, top - 12, z), Blocks.GOLD_BLOCK);
                } else {
                    for (int y = top - 8; y <= top + 1; y++) set(level, new BlockPos(wallX - 1, y, 0), Blocks.STONE);
                }
            }
            default -> { }
        }
        // Obstacles stay outside the fall column, so a straight drop is always possible.
        if (obstacles && c.scene() == ClutchChallenge.Scene.FLOOR) {
            int count = d.obstacles + (c.has(ClutchChallenge.Mod.OBSTACLES) ? 8 : 0);
            for (int i = 0; i < count; i++) {
                int x = (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(3));
                int z = (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(3));
                set(level, new BlockPos(x, FLOOR_Y + 3 + random.nextInt(Math.max(1, height - 6)), z), Blocks.GLASS);
            }
        }
    }

    public static void clear(ServerLevel level) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -REACH; x <= REACH; x++)
            for (int z = -REACH; z <= REACH; z++)
                for (int y = FLOOR_Y - 16; y <= FLOOR_Y + MAX_HEIGHT + 4; y++)
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) set(level, pos, Blocks.AIR);
        AABB box = new AABB(-REACH - 8, FLOOR_Y - 64, -REACH - 8, REACH + 8, FLOOR_Y + MAX_HEIGHT + 16, REACH + 8);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player))) entity.discard();
    }

    private ArenaGenerator() {}
}
