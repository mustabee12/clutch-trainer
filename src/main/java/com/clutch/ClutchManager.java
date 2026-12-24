package com.clutch;

import com.clutch.ClutchChallenge.Goal;
import com.clutch.ClutchChallenge.Mod;
import com.clutch.ClutchChallenge.Scene;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Scheduler, fall sequence and success detection for the single local player. */
public final class ClutchManager {
    public enum RunMode { RANDOM, ENDLESS, PRACTICE }

    private enum Phase { WAITING, PREPARING, FALLING }

    private static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath("clutchtrainer", "arena"));
    private static final BlockPos.MutableBlockPos START = new BlockPos.MutableBlockPos();

    public final ClutchConfig config = Storage.load(Storage.config("clutchtrainer.json"), ClutchConfig.class, new ClutchConfig());
    public final Score score = Storage.load(Storage.config("clutchtrainer-stats.json"), Score.class, new Score());
    private final Random random = new Random();
    private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Clutch Trainer"),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);

    private boolean enabled, paused;
    private RunMode mode = RunMode.RANDOM;
    private String practiceId = "water";
    private ClutchChallenge current;
    private Difficulty difficulty;
    private Phase phase = Phase.WAITING;
    private int wait, ticks, height, stage, landedTicks;
    private long reactionMs;
    private boolean perfect;
    /** A result decided inside the damage event, applied on the next tick. */
    private Runnable pending;

    public void toggle(ServerPlayer player) {
        if (enabled) {
            stop(player);
        } else {
            enabled = true;
            paused = false;
            wait = 60;
            phase = Phase.WAITING;
            message(player, "Clutch Trainer ON", ChatFormatting.GREEN);
        }
    }

    public void stop(ServerPlayer player) {
        cancel(player);
        enabled = false;
        bar.removeAllPlayers();
        message(player, "Clutch Trainer OFF", ChatFormatting.GRAY);
    }

    /** Ends any active attempt without counting it. */
    public void cancel(ServerPlayer player) {
        if (phase != Phase.WAITING) leaveArena(player);
        phase = Phase.WAITING;
        wait = nextDelay();
    }

    public void pause(ServerPlayer player) {
        cancel(player);
        paused = !paused;
        message(player, paused ? "Training paused" : "Training resumed", ChatFormatting.YELLOW);
    }

    public void setMode(RunMode newMode, String id) {
        mode = newMode;
        if (id != null) practiceId = id;
    }

    public void restart(ServerPlayer player) {
        ClutchChallenge last = current;
        cancel(player);
        if (last != null) start(player, last.id());
    }

    public void saveConfig() {
        Storage.save(Storage.config("clutchtrainer.json"), config);
    }

    private int nextDelay() {
        if (mode != RunMode.RANDOM) return 60;
        int min = Math.max(1, config.minSeconds), max = Math.max(min, config.maxSeconds);
        return (min + random.nextInt(max - min + 1)) * 20;
    }

    private ClutchChallenge pick() {
        if (mode == RunMode.PRACTICE) return ChallengeRegistry.ALL.get(practiceId);
        List<ClutchChallenge> pool = new ArrayList<>(ChallengeRegistry.ALL.values());
        pool.removeIf(c -> config.disabled.contains(c.id()));
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    /** Meta challenges borrow the rules of another challenge but keep their own name. */
    private ClutchChallenge resolve(ClutchChallenge c) {
        String[] choices = switch (c.id()) {
            case "random_block" -> new String[]{"slime", "honey", "hay", "cobweb"};
            case "random_item" -> new String[]{"water", "boat", "ladder", "powder_snow", "scaffolding"};
            case "ultimate" -> ChallengeRegistry.ALL.keySet().stream()
                    .filter(id -> !id.startsWith("random") && !id.equals("ultimate")).toArray(String[]::new);
            default -> null;
        };
        if (choices == null) return c;
        ClutchChallenge o = ChallengeRegistry.ALL.get(choices[random.nextInt(choices.length)]);
        return new ClutchChallenge(c.id(), c.name() + ": " + o.name(), o.goal(), o.kit(), o.targets(),
                o.scene(), o.surface(), o.height(), o.mods());
    }

    public void start(ServerPlayer player, String id) {
        cancel(player);
        ClutchChallenge chosen = ChallengeRegistry.ALL.get(id);
        ServerLevel arena = player.level().getServer().getLevel(ARENA);
        if (chosen == null || arena == null) {
            message(player, chosen == null ? "Unknown challenge" : "Arena dimension missing", ChatFormatting.RED);
            return;
        }
        if (!InventoryManager.save(player)) {
            message(player, "Could not safely save your inventory, so nothing was changed", ChatFormatting.RED);
            enabled = false;
            return;
        }
        current = resolve(chosen);
        difficulty = config.randomDifficulty ? Difficulty.values()[random.nextInt(4)] : config.difficulty;
        boolean fixed = current.scene() == Scene.VOID;
        double h = current.height();
        if (!fixed) {
            h *= difficulty.heightScale;
            if (config.randomHeight) h *= 0.85 + random.nextDouble() * 0.3;
            if (config.customHeight > 0) h = config.customHeight;
            h = Math.max(5, Math.min(ArenaGenerator.MAX_HEIGHT, h));
        } else if (current.targets().contains(Blocks.GOLD_BLOCK)) {
            h = 30;
        }
        height = (int) Math.round(h);
        stage = 0;
        if (config.randomSurface && current.scene() == Scene.FLOOR && current.surface() == Blocks.STONE) {
            var surfaces = new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.OAK_PLANKS, Blocks.DEEPSLATE, Blocks.SANDSTONE};
            current = new ClutchChallenge(current.id(), current.name(), current.goal(), current.kit(), current.targets(),
                    current.scene(), surfaces[random.nextInt(surfaces.length)], current.height(), current.mods());
        }
        player.stopRiding();
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(arena, 0.5, ArenaGenerator.FLOOR_Y + height, 0.5, Set.of(), 0, 45, false);
        ArenaGenerator.build(arena, current, difficulty, height, config.randomObstacles, random);
        bar.addPlayer(player);
        prepare(player);
    }

    /** Stands the player on a barrier at the start; removing it begins the fall. */
    private void prepare(ServerPlayer player) {
        ServerLevel level = player.level();
        double x = 0.5, z = 0.5;
        if (config.randomStart && current.scene() == Scene.FLOOR && difficulty.radius > 0 && !current.has(Mod.SMALL)) {
            x += random.nextDouble() * 0.6 - 0.3;
            z += random.nextDouble() * 0.6 - 0.3;
        }
        float yaw = current.has(Mod.HIDDEN) ? 90 : -90;
        START.set(0, ArenaGenerator.FLOOR_Y + height - 1, 0);
        ArenaGenerator.set(level, START, Blocks.BARRIER);
        player.stopRiding();
        player.teleportTo(level, x, START.getY() + 1, z, Set.of(), yaw, 45, false);
        player.resetFallDistance();
        player.getInventory().clearContent();
        InventoryManager.select(player, 0);
        phase = Phase.PREPARING;
        ticks = difficulty.prepTicks;
        landedTicks = 0;
        pending = null;
        reactionMs = -1;
        perfect = false;
        title(player, current.name(), current.kit().isEmpty() ? "No item: steer" : "Get ready: " + itemNames());
    }

    private String itemNames() {
        return String.join(" + ", current.kit().stream().map(i -> new ItemStack(i).getHoverName().getString()).toList());
    }

    private void drop(ServerPlayer player) {
        int slot = 0;
        for (var item : current.kit()) {
            boolean stackable = new ItemStack(item).getMaxStackSize() > 1;
            int count = !stackable || current.has(Mod.LIMITED) ? 1 : 8;
            player.getInventory().setItem(slot++, new ItemStack(item, count));
        }
        player.inventoryMenu.broadcastChanges();
        ArenaGenerator.set(player.level(), START, Blocks.AIR);
        if (current.has(Mod.PUSH)) {
            // +x is toward the wall; open floors get a small sideways shove instead.
            boolean open = current.scene() == Scene.FLOOR;
            player.setDeltaMovement(new Vec3(open ? 0 : 0.08, 0, open ? (random.nextBoolean() ? 0.08 : -0.08) : 0));
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if (current.has(Mod.BLIND)) player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40));
        phase = Phase.FALLING;
        ticks = 0;
    }

    public void tick(MinecraftServer server) {
        if (server.getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        switch (phase) {
            case WAITING -> {
                if (!enabled || paused || !player.onGround() || player.isPassenger() || player.isSleeping() || !player.isAlive()) return;
                if (--wait > 0) return;
                ClutchChallenge next = pick();
                if (next == null) {
                    message(player, "Every challenge is disabled", ChatFormatting.RED);
                    stop(player);
                } else {
                    start(player, next.id());
                }
            }
            case PREPARING -> {
                if (leftArena(player)) return;
                if (--ticks <= 0) drop(player);
            }
            case FALLING -> {
                if (leftArena(player)) return;
                ticks++;
                if (pending != null) {
                    Runnable result = pending;
                    pending = null;
                    result.run();
                    return;
                }
                updatePlatform(player);
                detect(player);
            }
        }
    }

    private boolean leftArena(ServerPlayer player) {
        if (player.level().dimension().equals(ARENA)) return false;
        cancel(player);
        return true;
    }

    private void updatePlatform(ServerPlayer player) {
        ServerLevel level = player.level();
        if (current.has(Mod.MOVING) && ticks % 8 == 0 && player.getY() > ArenaGenerator.FLOOR_Y + 8) {
            int[] path = {0, 1, 2, 1, 0, -1, -2, -1};
            ArenaGenerator.floor(level, path[(ticks / 8 - 1) % 8], 0, false, Blocks.AIR);
            ArenaGenerator.floor(level, path[(ticks / 8) % 8], 0, false, current.surface());
        }
        // The full floor shrinks to one block partway down.
        if (current.has(Mod.VANISHING) && ticks == 15) {
            ArenaGenerator.floor(level, 0, 4, false, Blocks.AIR);
            ArenaGenerator.floor(level, 0, 0, false, current.surface());
        }
    }

    private void detect(ServerPlayer player) {
        bar.setName(Component.literal(String.format("%s | %s | %s | %.1fs | fell %d | score %d | streak %d",
                current.name(), itemNames(), difficulty, ticks / 20.0, (int) Math.max(0, START.getY() + 1 - player.getY()),
                score.points, score.streak)));
        bar.setProgress(Math.max(0f, 1f - ticks / 200f));
        double fallen = START.getY() + 1 - player.getY();
        BlockPos feet = player.blockPosition();
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.3, player.getZ());
        ServerLevel level = player.level();
        boolean done = switch (current.goal()) {
            case IN -> current.targets().contains(level.getBlockState(feet).getBlock());
            case ON -> current.targets().contains(level.getBlockState(below).getBlock())
                    && (player.onGround() || current.targets().contains(Blocks.SLIME_BLOCK));
            case RIDE -> player.getVehicle() instanceof AbstractBoat || player.getVehicle() instanceof AbstractMinecart;
        };
        boolean bounce = current.targets().contains(Blocks.SLIME_BLOCK);
        if (done && fallen > 0.5) {
            if (++landedTicks >= (bounce ? 1 : 3)) succeed(player, (int) fallen);
            return;
        }
        landedTicks = 0;
        boolean stuckOnFloor = player.onGround() && fallen > 1.5 && ticks > 5;
        if (player.getY() < ArenaGenerator.FLOOR_Y - 12) fail(player, "Fell into the void");
        else if (ticks > 200) fail(player, "Out of time");
        else if (stuckOnFloor && ticks % 20 == 0) fail(player, "Missed");
    }

    /** All damage is cancelled during an attempt; fall damage usually means it failed. */
    public boolean allowDamage(ServerPlayer player, DamageSource source) {
        if (phase == Phase.WAITING) return true;
        if (phase == Phase.FALLING && source.is(DamageTypeTags.IS_FALL) && !source.is(DamageTypes.ENDER_PEARL)) {
            var block = player.level().getBlockState(
                    BlockPos.containing(player.getX(), player.getY() - 0.3, player.getZ())).getBlock();
            // Hay and honey only reduce damage, so landing on the required one still counts.
            int fall = (int) (START.getY() + 1 - player.getY());
            boolean cushioned = (block == Blocks.HAY_BLOCK || block == Blocks.HONEY_BLOCK)
                    && current.targets().contains(block);
            if (pending == null) pending = cushioned ? () -> succeed(player, fall) : () -> fail(player, "Took fall damage");
        }
        return false;
    }

    public void itemUsed(ServerPlayer player) {
        if (phase != Phase.FALLING || reactionMs >= 0) return;
        reactionMs = ticks * 50L;
        double above = player.getY() - (ArenaGenerator.FLOOR_Y + 1);
        perfect = current.scene() == Scene.VOID ? reactionMs <= 350 : above <= 3.5;
    }

    private void succeed(ServerPlayer player, int fall) {
        int stages = current.has(Mod.THRICE) ? 3 : current.has(Mod.TWICE) ? 2 : 1;
        if (++stage < stages) {
            ArenaGenerator.build(player.level(), current, difficulty, height, config.randomObstacles, random);
            prepare(player);
            return;
        }
        int gained = score.success(current.id(), reactionMs, fall, perfect, difficulty.points);
        effects(player, true);
        finish(player, perfect ? "PERFECT!" : "Success!", "+" + gained + "  x" + score.streak, ChatFormatting.GREEN);
    }

    private void fail(ServerPlayer player, String why) {
        score.failure();
        effects(player, false);
        finish(player, "Failed", why, ChatFormatting.RED);
    }

    private void effects(ServerPlayer player, boolean good) {
        ServerLevel level = player.level();
        level.sendParticles(good ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE,
                player.getX(), player.getY() + 1, player.getZ(), 30, 0.5, 0.5, 0.5, 0.02);
    }

    private void finish(ServerPlayer player, String head, String detail, ChatFormatting colour) {
        phase = Phase.WAITING;
        wait = nextDelay();
        Storage.save(Storage.config("clutchtrainer-stats.json"), score);
        leaveArena(player);
        // Played after returning, so the player hears it.
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                head.equals("Failed") ? SoundEvents.VILLAGER_NO : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1f);
        title(player, head, detail);
        message(player, head + " " + detail, colour);
    }

    private void leaveArena(ServerPlayer player) {
        ServerLevel arena = player.level().getServer().getLevel(ARENA);
        player.removeEffect(MobEffects.BLINDNESS);
        InventoryManager.restore(player);
        bar.removeAllPlayers();
        if (arena != null) ArenaGenerator.clear(arena);
    }

    /** After a crash: give back anything saved, and leave the arena. */
    public void recover(ServerPlayer player) {
        if (InventoryManager.hasSnapshot(player)) InventoryManager.restore(player);
    }

    public void shutdown(ServerPlayer player) {
        cancel(player);
        enabled = false;
        paused = false;
        mode = RunMode.RANDOM;
        current = null;
        bar.removeAllPlayers();
    }

    private void title(ServerPlayer player, String head, String sub) {
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(head)));
    }

    private void message(ServerPlayer player, String text, ChatFormatting colour) {
        player.displayClientMessage(Component.literal(text).withStyle(colour), false);
    }
}
