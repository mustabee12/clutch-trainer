package com.clutch;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;

/** Saves the player to disk before a challenge, so a crash cannot lose their inventory. */
public final class InventoryManager {
    static final class Snapshot {
        String dimension, gameMode;
        double x, y, z;
        float yaw, pitch, health;
        int food, slot;
        List<JsonElement> items = new ArrayList<>();
    }

    private static Path file(ServerPlayer player) {
        return player.level().getServer().getWorldPath(LevelResource.ROOT)
                .resolve("clutchtrainer-" + player.getUUID() + ".json");
    }

    public static boolean hasSnapshot(ServerPlayer player) {
        return Files.exists(file(player));
    }

    /** Returns false, leaving the player untouched, if anything could not be saved. */
    public static boolean save(ServerPlayer player) {
        if (hasSnapshot(player)) return false;
        player.closeContainer();
        player.inventoryMenu.removed(player);
        Snapshot s = new Snapshot();
        s.dimension = player.level().dimension().identifier().toString();
        s.gameMode = player.gameMode.getGameModeForPlayer().getName();
        s.x = player.getX();
        s.y = player.getY();
        s.z = player.getZ();
        s.yaw = player.getYRot();
        s.pitch = player.getXRot();
        s.health = player.getHealth();
        s.food = player.getFoodData().getFoodLevel();
        s.slot = player.getInventory().getSelectedSlot();
        var ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var encoded = ItemStack.OPTIONAL_CODEC.encodeStart(ops, player.getInventory().getItem(i)).result();
            if (encoded.isEmpty()) return false;
            s.items.add(encoded.get());
        }
        return Storage.save(file(player), s);
    }

    public static void restore(ServerPlayer player) {
        Snapshot s = Storage.load(file(player), Snapshot.class, null);
        if (s == null) return;
        ResourceKey<net.minecraft.world.level.Level> key =
                ResourceKey.create(Registries.DIMENSION, Identifier.parse(s.dimension));
        ServerLevel level = player.level().getServer().getLevel(key);
        if (level == null) return;
        player.stopRiding();
        player.teleportTo(level, s.x, s.y, s.z, Set.of(), s.yaw, s.pitch, false);
        player.setGameMode(GameType.byName(s.gameMode, GameType.SURVIVAL));
        var ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        player.getInventory().clearContent();
        for (int i = 0; i < s.items.size(); i++) {
            int slot = i;
            ItemStack.OPTIONAL_CODEC.parse(ops, s.items.get(i)).result()
                    .ifPresent(stack -> player.getInventory().setItem(slot, stack));
        }
        select(player, s.slot);
        player.setHealth(s.health);
        player.getFoodData().setFoodLevel(s.food);
        player.resetFallDistance();
        player.clearFire();
        player.inventoryMenu.broadcastChanges();
        try {
            Files.delete(file(player));
        } catch (java.io.IOException e) {
            ClutchTrainerMod.LOG.error("Could not delete session file", e);
        }
    }

    public static void select(ServerPlayer player, int slot) {
        player.getInventory().setSelectedSlot(slot);
        player.connection.send(new ClientboundSetHeldSlotPacket(slot));
    }

    private InventoryManager() {}
}
