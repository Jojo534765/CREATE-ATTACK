package io.github.jojo534765.aicoach.command;

import java.util.Comparator;
import java.util.List;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

import io.github.jojo534765.aicoach.ai.LocalAiService;
import io.github.jojo534765.aicoach.chat.CoachChatHandler;
import io.github.jojo534765.aicoach.entity.CoachBotEntity;
import io.github.jojo534765.aicoach.entity.CoachEntityTypes;
import io.github.jojo534765.aicoach.security.CoachAccessPolicy;
import io.github.jojo534765.aicoach.voice.CoachVoiceService;

public final class CoachCommands {
    private CoachCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("coachbot")
                        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal(
                                    "/coachbot spawn | mirror | inventory | follow | spar | stop | teach spear | ai setup/status | voice setup/status | despawn"
                            ), false);
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.literal("spawn").executes(context -> spawn(context.getSource())))
                        .then(Commands.literal("mirror").executes(context -> mirror(context.getSource())))
                        .then(Commands.literal("inventory").executes(context -> showInventory(context.getSource())))
                        .then(Commands.literal("follow").executes(context -> toggleFollow(context.getSource())))
                        .then(Commands.literal("spar").executes(context -> startSparring(context.getSource())))
                        .then(Commands.literal("stop").executes(context -> stopBot(context.getSource())))
                        .then(Commands.literal("teach")
                                .then(Commands.literal("spear").executes(context -> teachSpear(context.getSource()))))
                        .then(Commands.literal("ai")
                                .then(Commands.literal("setup").executes(context -> aiSetup(context.getSource())))
                                .then(Commands.literal("status").executes(context -> aiStatus(context.getSource()))))
                        .then(Commands.literal("voice")
                                .then(Commands.literal("setup").executes(context -> voiceSetup(context.getSource())))
                                .then(Commands.literal("status").executes(context -> voiceStatus(context.getSource()))))
                        .then(Commands.literal("despawn").executes(context -> despawn(context.getSource())))
                )
        );
    }

    private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;

        Vec3 position = player.position().add(player.getLookAngle().scale(1.8D));
        CoachBotEntity bot = new CoachBotEntity(CoachEntityTypes.COACH_BOT, player.level());
        bot.setPos(position.x, position.y, position.z);
        bot.setYRot(player.getYRot());
        bot.setYHeadRot(player.getYRot());
        bot.setOwnerId(player.getUUID());
        bot.setFollowingOwner(true);
        bot.mirrorFrom(player);
        bot.setPersistenceRequired();

        ((ServerLevel) player.level()).addFreshEntity(bot);
        source.sendSuccess(() -> Component.literal("Combat Coach gespawnt; Ausrüstung kopiert. Sag 'Coach, hallo' oder schreibe 'Coach, wie geht ...?'."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int mirror(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }
        bot.mirrorFrom(player);
        source.sendSuccess(() -> Component.literal("Inventar und Ausrüstung erneut kopiert."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int showInventory(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }

        var inventory = bot.getMirroredInventory();
        int found = 0;
        source.sendSuccess(() -> Component.literal("§6[Coach] Kopiertes Inventar:"), false);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            found++;
            int slot = i + 1;
            String name = stack.getHoverName().getString();
            int count = stack.getCount();
            source.sendSuccess(() -> Component.literal("§7Slot " + slot + ": §f" + name + " x" + count), false);
        }
        if (found == 0) {
            source.sendSuccess(() -> Component.literal("Inventar ist leer."), false);
        }
        return found;
    }

    private static int toggleFollow(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }
        bot.setTarget(null);
        bot.setFollowingOwner(!bot.isFollowingOwner());
        String status = bot.isFollowingOwner() ? "folgt dir jetzt" : "bleibt stehen";
        source.sendSuccess(() -> Component.literal("CoachBot " + status + "."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int startSparring(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }
        bot.setFollowingOwner(false);
        bot.setTarget(player);
        bot.setAggressive(true);
        source.sendSuccess(() -> Component.literal("Sparring gestartet. Der Coach greift dich im Nahkampf an. /coachbot stop beendet es."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int stopBot(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }
        bot.stopCombatAndResumeFollowing();
        bot.setLesson("", 0);
        source.sendSuccess(() -> Component.literal("Der Coach hat angehalten und folgt dir wieder."), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int teachSpear(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachBotEntity bot = nearest(player);
        if (bot == null) {
            source.sendFailure(Component.literal("Kein eigener CoachBot in 64 Blöcken."));
            return 0;
        }
        CoachChatHandler.startSpearLesson(bot, player);
        return Command.SINGLE_SUCCESS;
    }

    private static int aiSetup(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        LocalAiService.setup(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int aiStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        LocalAiService.status(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int voiceSetup(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachVoiceService.setup(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int voiceStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        CoachVoiceService.status(player);
        return Command.SINGLE_SUCCESS;
    }

    private static int despawn(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!allowed(source, player)) return 0;
        List<CoachBotEntity> bots = player.level().getEntitiesOfClass(
                CoachBotEntity.class,
                player.getBoundingBox().inflate(64.0D),
                bot -> player.getUUID().equals(bot.getOwnerId())
        );
        bots.forEach(CoachBotEntity::discard);
        source.sendSuccess(() -> Component.literal("CoachBot(s) entfernt: " + bots.size()), false);
        return bots.size();
    }

    private static CoachBotEntity nearest(ServerPlayer player) {
        return player.level().getEntitiesOfClass(
                        CoachBotEntity.class,
                        player.getBoundingBox().inflate(64.0D),
                        bot -> player.getUUID().equals(bot.getOwnerId())
                ).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private static boolean allowed(CommandSourceStack source, ServerPlayer player) {
        if (CoachAccessPolicy.isAllowed(source.getServer(), player.getUUID())) return true;
        source.sendFailure(Component.literal(
                "Auf dedizierten Servern gesperrt. Aktiviere config/ai-combat-coach.properties "
                        + "und trage deine UUID unter allowedPlayers ein."
        ));
        return false;
    }
}
