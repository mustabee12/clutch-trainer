package com.clutch;

import static com.clutch.ClutchChallenge.Goal.*;
import static com.clutch.ClutchChallenge.Mod.*;
import static com.clutch.ClutchChallenge.Scene.*;
import static net.minecraft.world.item.Items.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class ChallengeRegistry {
    public static final Map<String, ClutchChallenge> ALL = new LinkedHashMap<>();

    private static void add(String id, String name, ClutchChallenge.Goal goal, List<Item> kit, Set<Block> targets,
                            ClutchChallenge.Scene scene, Block surface, int height, ClutchChallenge.Mod... mods) {
        ALL.put(id, new ClutchChallenge(id, name, goal, kit, targets, scene, surface, height, Set.of(mods)));
    }

    static {
        Block stone = Blocks.STONE;
        List<Item> water = List.of(WATER_BUCKET), boat = List.of(OAK_BOAT), wool = List.of(WHITE_WOOL);
        Set<Block> wet = Set.of(Blocks.WATER), woolT = Set.of(Blocks.WHITE_WOOL), gold = Set.of(Blocks.GOLD_BLOCK);
        Set<Block> web = Set.of(Blocks.COBWEB), snow = Set.of(Blocks.POWDER_SNOW), slime = Set.of(Blocks.SLIME_BLOCK);
        Set<Block> hay = Set.of(Blocks.HAY_BLOCK), honey = Set.of(Blocks.HONEY_BLOCK), scaffold = Set.of(Blocks.SCAFFOLDING);
        Set<Block> ladder = Set.of(Blocks.LADDER);

        add("water", "Water Bucket", IN, water, wet, FLOOR, stone, 18);
        add("boat", "Boat", RIDE, boat, Set.of(), FLOOR, stone, 16);
        add("ladder", "Ladder", IN, List.of(LADDER), ladder, WALL, stone, 18);
        add("slime", "Slime Block", ON, List.of(SLIME_BLOCK), slime, FLOOR, stone, 20);
        add("honey", "Honey Block", ON, List.of(HONEY_BLOCK), honey, FLOOR, stone, 16);
        add("hay", "Hay Bale", ON, List.of(HAY_BLOCK), hay, FLOOR, stone, 16);
        add("cobweb", "Cobweb", IN, List.of(COBWEB), web, FLOOR, stone, 18);
        add("berry", "Sweet Berry Bush", IN, List.of(SWEET_BERRIES), Set.of(Blocks.SWEET_BERRY_BUSH), FLOOR, Blocks.GRASS_BLOCK, 14);
        add("powder_snow", "Powder Snow", IN, List.of(POWDER_SNOW_BUCKET), snow, FLOOR, stone, 18);
        add("scaffolding", "Scaffolding", IN, List.of(SCAFFOLDING), scaffold, FLOOR, stone, 16);

        add("mlg_water", "MLG Water Bucket", IN, water, wet, FLOOR, stone, 40);
        add("mlg_boat", "MLG Boat", RIDE, boat, Set.of(), FLOOR, stone, 40);
        add("double_water", "Double Water Bucket", IN, water, wet, FLOOR, stone, 24, TWICE);
        add("water_block", "Water + Block", IN, List.of(WATER_BUCKET, WHITE_WOOL), wet, WALL, stone, 24, OBSTACLES);
        add("ladder_wall", "Ladder Wall", IN, List.of(LADDER), ladder, WALL, stone, 30, PUSH);
        add("vine", "Vine", IN, List.of(VINE), Set.of(Blocks.VINE), WALL, stone, 18);
        add("glow_berry", "Glow Berry Vine", IN, List.of(GLOW_BERRIES), Set.of(Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT), OVERHANG, stone, 20);
        add("twisting", "Twisting Vine", IN, List.of(TWISTING_VINES), Set.of(Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT), FLOOR, Blocks.WARPED_NYLIUM, 16);
        add("weeping", "Weeping Vine", IN, List.of(WEEPING_VINES), Set.of(Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT), OVERHANG, Blocks.CRIMSON_NYLIUM, 20);
        add("pearl", "Ender Pearl", ON, List.of(ENDER_PEARL), gold, VOID, stone, 30);

        // A placed block does not cancel fall damage, so these are void saves within 3 blocks of the start.
        add("block", "Block Save", ON, wool, woolT, VOID, stone, 3);
        add("side_block", "Side Block Save", ON, wool, woolT, VOID, stone, 3, PUSH);
        add("corner_block", "Corner Block Save", ON, wool, woolT, VOID, stone, 3, SMALL);
        add("wall_block", "Wall Block Save", ON, wool, woolT, VOID, stone, 3, FAR_WALL);
        add("tower", "Tower Catch", ON, wool, woolT, VOID, stone, 2);
        add("one_block", "One Block Landing", IN, water, wet, FLOOR, stone, 20, SMALL);
        add("two_block", "Two Block Landing", IN, water, wet, FLOOR, stone, 20, TWO_WIDE);
        add("diagonal_block", "Diagonal Block Save", ON, wool, woolT, VOID, stone, 3, PUSH, FAR_WALL);
        add("reverse_block", "Turn-Around Block Save", ON, wool, woolT, VOID, stone, 3, HIDDEN);
        add("platform", "Emergency Platform", ON, wool, woolT, VOID, stone, 3, THRICE);

        add("minecart", "Minecart", RIDE, List.of(RAIL, MINECART), Set.of(), FLOOR, stone, 24);
        add("slime_wall", "Slime Wall Foot (place slime)", ON, List.of(SLIME_BLOCK), slime, WALL, stone, 30, PUSH);
        add("honey_wall", "Honey Wall (place cobweb beside)", IN, List.of(COBWEB), web, WALL, Blocks.HONEY_BLOCK, 24);
        add("water_flow", "Water Flow", IN, water, wet, WALL, stone, 26, PUSH);
        add("cobweb_wall", "Cobweb Wall", IN, List.of(COBWEB), web, WALL, stone, 24);
        add("snow_bucket", "Powder Snow Bucket Precision", IN, List.of(POWDER_SNOW_BUCKET), snow, FLOOR, stone, 26, SMALL);
        add("boat_ice", "Boat on Ice", RIDE, boat, Set.of(), FLOOR, Blocks.ICE, 20);
        add("boat_slime", "Boat on Slime", RIDE, boat, Set.of(), FLOOR, Blocks.SLIME_BLOCK, 20);
        add("scaffold_catch", "Scaffolding Catch", IN, List.of(SCAFFOLDING), scaffold, WALL, stone, 24, PUSH);
        add("hay_precision", "Hay Bale Landing", ON, List.of(HAY_BLOCK), hay, FLOOR, stone, 18, SMALL);

        add("fast_water", "High-Speed Water", IN, water, wet, FLOOR, stone, 60);
        add("low_water", "Low-Height Water", IN, water, wet, FLOOR, stone, 6);
        add("moving", "Moving Platform", IN, water, wet, FLOOR, stone, 30, MOVING, SMALL);
        add("vanishing", "Disappearing Platform", IN, water, wet, FLOOR, stone, 30, VANISHING);
        add("multi_wall", "Multiple Wall", IN, List.of(LADDER), ladder, WALL, stone, 24, THRICE);
        add("random_block", "Random Block", ON, List.of(SLIME_BLOCK), slime, FLOOR, stone, 24);
        add("random_item", "Random Item", IN, water, wet, FLOOR, stone, 22);
        add("blind", "Blind Reaction", IN, water, wet, FLOOR, stone, 24, BLIND);
        add("limited", "Limited Item", IN, List.of(COBWEB), web, FLOOR, stone, 24, LIMITED, SMALL);
        add("extreme", "Extreme Height", IN, water, wet, FLOOR, stone, 90);
        add("double_landing", "Double Landing", IN, List.of(COBWEB), web, FLOOR, stone, 20, TWICE);
        add("triple_block", "Triple Block", ON, wool, woolT, VOID, stone, 3, THRICE, PUSH);
        add("slime_bounce", "Slime Bounce", ON, List.of(SLIME_BLOCK), slime, FLOOR, stone, 45);
        add("honey_slide", "Honey Slide (drift into the wall)", ON, List.of(), Set.of(Blocks.STONE), WALL, Blocks.HONEY_BLOCK, 24);
        add("boat_direction", "Boat Direction", RIDE, boat, Set.of(), FLOOR, stone, 24, PUSH);
        add("obstacle", "Randomized Obstacle", IN, water, wet, FLOOR, stone, 30, OBSTACLES);
        add("wall_to_wall", "Wall-to-Wall", IN, List.of(VINE), Set.of(Blocks.VINE), WALL, stone, 26, FAR_WALL, PUSH);
        add("precision", "Precision Landing", IN, water, wet, FLOOR, stone, 34, SMALL, PUSH);
        add("speed", "Speed Reaction", IN, water, wet, FLOOR, stone, 8, HIDDEN);
        add("ultimate", "Ultimate Random", IN, water, wet, FLOOR, stone, 30);
    }

    private ChallengeRegistry() {}
}
