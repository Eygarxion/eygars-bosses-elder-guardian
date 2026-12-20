package com.eygarxion.eygarsbosses.elderguardian;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianAccess;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.Comparator;

public final class GuardianCommands {
    private GuardianCommands() {}

    static final String ROOT = "eygarsbosses";

    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher()
                .register(
                        Commands.literal(ROOT)
                                .requires(s -> s.hasPermission(2))
                                .then(
                                        Commands.literal("guardian")
                                                .then(
                                                        Commands.literal("action")
                                                                .then(
                                                                        Commands.argument(
                                                                                        "name",
                                                                                        StringArgumentType
                                                                                                .word())
                                                                                .suggests(
                                                                                        (c, b) ->
                                                                                                SharedSuggestionProvider
                                                                                                        .suggest(
                                                                                                                Arrays
                                                                                                                        .asList(
                                                                                                                                GuardianData
                                                                                                                                        .ACTION_NAMES),
                                                                                                                b))
                                                                                .executes(
                                                                                        GuardianCommands
                                                                                                ::action)))));
    }

    private static <T extends Entity> T nearest(
            CommandSourceStack src, Class<T> type, double range) {
        return src
                .getLevel()
                .getEntitiesOfClass(
                        type, new AABB(src.getPosition(), src.getPosition()).inflate(range))
                .stream()
                .min(Comparator.comparingDouble(d -> d.distanceToSqr(src.getPosition())))
                .orElse(null);
    }

    private static int index(String[] names, String name) {
        return Arrays.asList(names).indexOf(name);
    }

    private static Component msg(String key, Object... args) {
        return Component.translatable("commands." + EygarsElderGuardian.MODID + "." + key, args);
    }

    private static final double RANGE = 100;

    private static int action(CommandContext<CommandSourceStack> c) {
        ElderGuardian g = nearest(c.getSource(), ElderGuardian.class, RANGE);
        if (g == null) {
            c.getSource().sendFailure(msg("not_found", (int) RANGE));
            return 0;
        }
        String name = StringArgumentType.getString(c, "name");
        int idx = index(GuardianData.ACTION_NAMES, name);
        if (idx < 0) {
            c.getSource().sendFailure(msg("unknown", name));
            return 0;
        }
        ((GuardianAccess) g).eygarsGuardian$brain().forceAction(idx);
        c.getSource().sendSuccess(() -> msg("action_set", name), true);
        return 1;
    }
}
