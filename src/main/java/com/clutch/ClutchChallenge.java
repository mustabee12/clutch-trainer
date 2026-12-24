package com.clutch;

import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public record ClutchChallenge(String id, String name, Goal goal, List<Item> kit, Set<Block> targets,
                              Scene scene, Block surface, int height, Set<Mod> mods) {
    /** IN: feet inside a target block. ON: stand on one. RIDE: enter a boat or minecart. */
    public enum Goal { IN, ON, RIDE }

    /** FLOOR: open landing. WALL: wall beside the fall. OVERHANG: ledge to hang from. VOID: no floor. */
    public enum Scene { FLOOR, WALL, OVERHANG, VOID }

    public enum Mod { MOVING, VANISHING, OBSTACLES, PUSH, BLIND, LIMITED, TWICE, THRICE, SMALL, HIDDEN, FAR_WALL, TWO_WIDE }

    public boolean has(Mod mod) {
        return mods.contains(mod);
    }
}
