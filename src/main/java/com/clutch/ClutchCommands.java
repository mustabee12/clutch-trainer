package com.clutch;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class ClutchCommands {
    private interface Action {
        void run(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> simple(String name, Action action) {
        return Commands.literal(name).executes(c -> {
            action.run(c, c.getSource().getPlayerOrException());
            return 1;
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> word(String name, BiConsumer<ServerPlayer, String> action) {
        return Commands.literal(name).then(Commands.argument("value", StringArgumentType.word()).executes(c -> {
            action.accept(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "value").toLowerCase(Locale.ROOT));
            return 1;
        }));
    }

    private static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), false);
    }

    static LiteralArgumentBuilder<CommandSourceStack> build(ClutchManager m) {
        return Commands.literal("clutch")
            .then(simple("toggle", (c, p) -> m.toggle(p)))
            .then(simple("skip", (c, p) -> m.cancel(p)))
            .then(simple("pause", (c, p) -> m.pause(p)))
            .then(simple("restart", (c, p) -> m.restart(p)))
            .then(simple("stats", (c, p) -> say(p, m.score.summary())))
            .then(simple("list", (c, p) -> say(p, String.join(", ", ChallengeRegistry.ALL.keySet()))))
            .then(simple("random", (c, p) -> { m.setMode(ClutchManager.RunMode.RANDOM, null); say(p, "Random mode"); }))
            .then(simple("endless", (c, p) -> { m.setMode(ClutchManager.RunMode.ENDLESS, null); say(p, "Endless mode"); }))
            .then(word("practice", (p, id) -> {
                if (!ChallengeRegistry.ALL.containsKey(id)) { say(p, "Unknown id. Try /clutch list"); return; }
                m.setMode(ClutchManager.RunMode.PRACTICE, id);
                m.start(p, id);
            }))
            .then(word("preview", (p, id) -> {
                var ch = ChallengeRegistry.ALL.get(id);
                say(p, ch == null ? "Unknown id" : ch.name() + ": goal " + ch.goal() + ", scene " + ch.scene() + ", base height " + ch.height());
            }))
            .then(word("enable", (p, id) -> {
                if (id.equals("all")) m.config.disabled.clear(); else m.config.disabled.remove(id);
                m.saveConfig();
                say(p, "Enabled " + id);
            }))
            .then(word("disable", (p, id) -> {
                if (id.equals("all")) m.config.disabled.addAll(ChallengeRegistry.ALL.keySet()); else m.config.disabled.add(id);
                m.saveConfig();
                say(p, "Disabled " + id);
            }))
            .then(word("difficulty", (p, v) -> {
                m.config.randomDifficulty = v.equals("random");
                for (Difficulty d : Difficulty.values()) if (d.name().equalsIgnoreCase(v)) m.config.difficulty = d;
                m.saveConfig();
                say(p, "Difficulty: " + (m.config.randomDifficulty ? "random" : m.config.difficulty));
            }))
            .then(word("randomize", (p, v) -> {
                switch (v) {
                    case "height" -> m.config.randomHeight ^= true;
                    case "surface" -> m.config.randomSurface ^= true;
                    case "start" -> m.config.randomStart ^= true;
                    case "obstacles" -> m.config.randomObstacles ^= true;
                    default -> { say(p, "Use height, surface, start or obstacles"); return; }
                }
                m.saveConfig();
                say(p, "height=" + m.config.randomHeight + " surface=" + m.config.randomSurface
                        + " start=" + m.config.randomStart + " obstacles=" + m.config.randomObstacles);
            }))
            .then(Commands.literal("height").then(Commands.argument("blocks", IntegerArgumentType.integer(0, ArenaGenerator.MAX_HEIGHT))
                .executes(c -> {
                    m.config.customHeight = IntegerArgumentType.getInteger(c, "blocks");
                    m.saveConfig();
                    return 1;
                })))
            .then(Commands.literal("interval").then(Commands.argument("min", IntegerArgumentType.integer(1, 600))
                .then(Commands.argument("max", IntegerArgumentType.integer(1, 600)).executes(c -> {
                    int min = IntegerArgumentType.getInteger(c, "min");
                    m.config.minSeconds = min;
                    m.config.maxSeconds = Math.max(min, IntegerArgumentType.getInteger(c, "max"));
                    m.saveConfig();
                    return 1;
                }))));
    }
}
