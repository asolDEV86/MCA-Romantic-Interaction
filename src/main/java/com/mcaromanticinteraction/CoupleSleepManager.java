/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction;

import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.mixin.PlayerSleepMixin;
import com.mcaromanticinteraction.network.CoupleSleepPayload;
import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Coordinates two married players sharing the same bed:
 * player1 enters first, player2 joins second, player1 cannot leave until player2 leaves,
 * sleeping together takes 15 seconds (300 ticks), and hearts appear on wake-up.
 */
public final class CoupleSleepManager {
    public static final int COUPLE_SLEEP_DURATION_TICKS = 15 * 20;

    private static final class CoupleSleepSession {
        final UUID player1Uuid;
        final UUID player2Uuid;
        final BlockPos headPos;
        final Direction bedFacing;
        final ServerLevel level;
        int coupleTicks;
        boolean wakingUpFromMorning;

        CoupleSleepSession(UUID player1Uuid, UUID player2Uuid, BlockPos headPos, Direction bedFacing, ServerLevel level) {
            this.player1Uuid = player1Uuid;
            this.player2Uuid = player2Uuid;
            this.headPos = headPos.immutable();
            this.bedFacing = bedFacing;
            this.level = level;
        }
    }

    private static final Map<UUID, CoupleSleepSession> SESSION_BY_PLAYER = new HashMap<>();
    private static final Map<BlockPos, CoupleSleepSession> SESSION_BY_BED = new HashMap<>();
    private static final Map<UUID, BlockPos> RESTORE_OCCUPIED_BED = new HashMap<>();

    private CoupleSleepManager() {
    }

    public static boolean tryJoinOccupiedBed(ServerPlayer player2, BlockPos clickedPos) {
        if (player2 == null || player2.isSleeping() || !(player2.level() instanceof ServerLevel level)) {
            return false;
        }
        BlockState state = level.getBlockState(clickedPos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return false;
        }
        Direction facing = state.getValue(BedBlock.FACING);
        BlockPos headPos = state.getValue(BedBlock.PART) == BedPart.HEAD
                ? clickedPos
                : clickedPos.relative(facing);
        BlockState headState = level.getBlockState(headPos);
        if (!(headState.getBlock() instanceof BedBlock) || !headState.getValue(BedBlock.OCCUPIED)) {
            return false;
        }

        if (SESSION_BY_BED.containsKey(headPos)) {
            return false;
        }

        ServerPlayer player1 = findFirstSleeperAt(level, headPos, player2.getUUID());
        if (player1 == null) {
            return false;
        }
        if (!ModList.get().isLoaded("mca") || !McaCompat.areMarriedToEntity(player1, player2.getUUID())) {
            return false;
        }

        Either<Player.BedSleepingProblem, Unit> result = player2.startSleepInBed(headPos);
        if (result.left().isPresent()) {
            Player.BedSleepingProblem problem = result.left().get();
            if (problem.getMessage() != null) {
                player2.displayClientMessage(problem.getMessage(), true);
            }
            return true;
        }

        CoupleSleepSession session = new CoupleSleepSession(
                player1.getUUID(),
                player2.getUUID(),
                headPos,
                facing,
                level
        );
        SESSION_BY_PLAYER.put(player1.getUUID(), session);
        SESSION_BY_PLAYER.put(player2.getUUID(), session);
        SESSION_BY_BED.put(headPos, session);

        broadcastSession(session, true);
        return true;
    }

    private static ServerPlayer findFirstSleeperAt(ServerLevel level, BlockPos headPos, UUID excludeUuid) {
        for (ServerPlayer candidate : level.players()) {
            if (!candidate.getUUID().equals(excludeUuid)
                    && candidate.isSleeping()
                    && candidate.getSleepingPos().map(headPos::equals).orElse(false)) {
                return candidate;
            }
        }
        return null;
    }

    public static void tick(MinecraftServer server) {
        if (!RESTORE_OCCUPIED_BED.isEmpty()) {
            for (Map.Entry<UUID, BlockPos> entry : new ArrayList<>(RESTORE_OCCUPIED_BED.entrySet())) {
                ServerPlayer player1 = server.getPlayerList().getPlayer(entry.getKey());
                BlockPos headPos = entry.getValue();
                if (player1 != null && player1.isSleeping() && player1.level() instanceof ServerLevel level) {
                    BlockState state = level.getBlockState(headPos);
                    if (state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED)) {
                        level.setBlock(headPos, state.setValue(BedBlock.OCCUPIED, true), 3);
                    }
                }
            }
            RESTORE_OCCUPIED_BED.clear();
        }

        if (SESSION_BY_BED.isEmpty()) {
            return;
        }

        List<CoupleSleepSession> sessions = new ArrayList<>(SESSION_BY_BED.values());
        for (CoupleSleepSession session : sessions) {
            ServerPlayer p1 = server.getPlayerList().getPlayer(session.player1Uuid);
            ServerPlayer p2 = server.getPlayerList().getPlayer(session.player2Uuid);
            if (p1 == null || p2 == null
                    || !p1.isAlive() || !p2.isAlive()
                    || !p1.isSleeping() || !p2.isSleeping()
                    || p1.level() != session.level || p2.level() != session.level) {
                endSession(session, false);
                continue;
            }

            session.coupleTicks++;
            if (session.coupleTicks < COUPLE_SLEEP_DURATION_TICKS) {
                int vanillaSyncTicks = Math.min(99, (session.coupleTicks * 99) / COUPLE_SLEEP_DURATION_TICKS);
                if ((Object) p1 instanceof PlayerSleepMixin accessor1) {
                    accessor1.mcaromanticinteraction$setSleepCounter(vanillaSyncTicks);
                }
                if ((Object) p2 instanceof PlayerSleepMixin accessor2) {
                    accessor2.mcaromanticinteraction$setSleepCounter(vanillaSyncTicks);
                }
            }
        }
    }

    public static boolean isCoupleSleeping(Player player) {
        return player != null && SESSION_BY_PLAYER.containsKey(player.getUUID());
    }

    public static boolean isCoupleSleepLongEnough(Player player) {
        CoupleSleepSession session = SESSION_BY_PLAYER.get(player.getUUID());
        return session != null && session.coupleTicks >= COUPLE_SLEEP_DURATION_TICKS;
    }

    public static boolean canPlayerLeaveBed(Player player) {
        if (player == null || player.level().isClientSide) {
            return true;
        }
        CoupleSleepSession session = SESSION_BY_PLAYER.get(player.getUUID());
        if (session == null) {
            return true;
        }
        if (session.wakingUpFromMorning || player.level().isDay() || !player.isAlive()) {
            return true;
        }
        if (player.getUUID().equals(session.player1Uuid)) {
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(
                        Component.translatable("message.mcaromanticinteraction.sleep.wait_partner")
                                .withStyle(ChatFormatting.LIGHT_PURPLE),
                        true
                );
            }
            return false;
        }
        return true;
    }

    public static void onPlayerStopSleeping(Player player) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        CoupleSleepSession session = SESSION_BY_PLAYER.get(player.getUUID());
        if (session == null) {
            return;
        }
        if (player.getUUID().equals(session.player2Uuid) && !session.wakingUpFromMorning) {
            RESTORE_OCCUPIED_BED.put(session.player1Uuid, session.headPos);
            endSession(session, false);
        } else if (player.getUUID().equals(session.player1Uuid)) {
            endSession(session, session.wakingUpFromMorning);
        }
    }

    public static void onPlayerStoppedSleepingPost(Player player) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        if (player.getServer() == null) {
            return;
        }
        for (Map.Entry<UUID, BlockPos> entry : new ArrayList<>(RESTORE_OCCUPIED_BED.entrySet())) {
            ServerPlayer player1 = player.getServer().getPlayerList().getPlayer(entry.getKey());
            BlockPos headPos = entry.getValue();
            if (player1 != null && player1.isSleeping() && player1.level() instanceof ServerLevel level) {
                BlockState state = level.getBlockState(headPos);
                if (state.getBlock() instanceof BedBlock && !state.getValue(BedBlock.OCCUPIED)) {
                    level.setBlock(headPos, state.setValue(BedBlock.OCCUPIED, true), 3);
                }
            }
        }
    }

    public static void onWakeUpAllPlayers(ServerLevel level) {
        if (SESSION_BY_BED.isEmpty()) {
            return;
        }
        List<CoupleSleepSession> sessions = new ArrayList<>(SESSION_BY_BED.values());
        for (CoupleSleepSession session : sessions) {
            if (session.level == level) {
                session.wakingUpFromMorning = true;
                ServerPlayer p1 = level.getServer().getPlayerList().getPlayer(session.player1Uuid);
                ServerPlayer p2 = level.getServer().getPlayerList().getPlayer(session.player2Uuid);
                if (p1 != null && p2 != null) {
                    CelebrationManager.spawnWakeUpHearts(p1, p2);
                }
                endSession(session, true);
            }
        }
    }

    private static void endSession(CoupleSleepSession session, boolean wakeUpHearts) {
        SESSION_BY_BED.remove(session.headPos, session);
        SESSION_BY_PLAYER.remove(session.player1Uuid, session);
        SESSION_BY_PLAYER.remove(session.player2Uuid, session);
        broadcastSession(session, false);
    }

    private static void broadcastSession(CoupleSleepSession session, boolean active) {
        CoupleSleepPayload payload = new CoupleSleepPayload(
                session.player1Uuid,
                session.player2Uuid,
                session.headPos,
                session.bedFacing,
                active,
                session.coupleTicks,
                COUPLE_SLEEP_DURATION_TICKS
        );
        for (ServerPlayer viewer : session.level.players()) {
            PacketDistributor.sendToPlayer(viewer, payload);
        }
    }

    public static void clear() {
        SESSION_BY_PLAYER.clear();
        SESSION_BY_BED.clear();
        RESTORE_OCCUPIED_BED.clear();
    }
}
