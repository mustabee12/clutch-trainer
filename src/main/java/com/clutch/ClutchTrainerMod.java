package com.clutch;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ClutchTrainerMod implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("clutchtrainer");
    private final ClutchManager manager = new ClutchManager();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                server.getPlayerList().getPlayers().forEach(manager::shutdown));
        ServerTickEvents.END_SERVER_TICK.register(server -> manager.tick(server));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                server.execute(() -> manager.recover(handler.getPlayer())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> manager.shutdown(handler.getPlayer()));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer p) || manager.allowDamage(p, source));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayer p) manager.itemUsed(p);
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player instanceof ServerPlayer p) manager.itemUsed(p);
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            dispatcher.register(ClutchCommands.build(manager));
        });
    }
}
