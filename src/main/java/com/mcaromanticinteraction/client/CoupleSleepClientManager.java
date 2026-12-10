/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.client;

import com.mcaromanticinteraction.network.CoupleSleepPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side state for couple sleeping:
 * - sleeppose.bbmodel poses for player1 and player2
 * - slow 15-second sleep fade overlay
 * - smooth orbital cinematic camera around the couple
 */
public final class CoupleSleepClientManager {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private static final class ClientSession {
        final UUID player1Uuid;
        final UUID player2Uuid;
        final BlockPos bedPos;
        final Direction bedFacing;
        final int maxSleepTicks;
        final long startMillis;
        int sleepTicks;

        ClientSession(
                UUID player1Uuid,
                UUID player2Uuid,
                BlockPos bedPos,
                Direction bedFacing,
                int sleepTicks,
                int maxSleepTicks
        ) {
            this.player1Uuid = player1Uuid;
            this.player2Uuid = player2Uuid;
            this.bedPos = bedPos.immutable();
            this.bedFacing = bedFacing;
            this.sleepTicks = sleepTicks;
            this.maxSleepTicks = Math.max(1, maxSleepTicks);
            this.startMillis = System.currentTimeMillis();
        }
    }

    private static final Map<UUID, ClientSession> SESSION_BY_PLAYER = new HashMap<>();

    private CoupleSleepClientManager() {
    }

    public static void handlePayload(CoupleSleepPayload payload) {
        if (!payload.active()) {
            SESSION_BY_PLAYER.remove(payload.player1Uuid());
            SESSION_BY_PLAYER.remove(payload.player2Uuid());
            return;
        }
        ClientSession session = new ClientSession(
                payload.player1Uuid(),
                payload.player2Uuid(),
                payload.bedPos(),
                payload.bedFacing(),
                payload.sleepTicks(),
                payload.maxSleepTicks()
        );
        SESSION_BY_PLAYER.put(payload.player1Uuid(), session);
        SESSION_BY_PLAYER.put(payload.player2Uuid(), session);
    }

    public static void onClientTick() {
        if (SESSION_BY_PLAYER.isEmpty()) {
            return;
        }
        for (ClientSession session : java.util.Set.copyOf(SESSION_BY_PLAYER.values())) {
            if (session.sleepTicks < session.maxSleepTicks) {
                session.sleepTicks++;
            }
        }
    }

    public static void clear() {
        SESSION_BY_PLAYER.clear();
    }

    public static boolean isCoupleSleeping(UUID uuid) {
        return uuid != null && SESSION_BY_PLAYER.containsKey(uuid);
    }

    public static boolean isCoupleSleepLongEnough(UUID uuid) {
        ClientSession session = SESSION_BY_PLAYER.get(uuid);
        return session != null && session.sleepTicks >= session.maxSleepTicks;
    }

    public static boolean isPlayer1(UUID uuid) {
        ClientSession session = SESSION_BY_PLAYER.get(uuid);
        return session != null && session.player1Uuid.equals(uuid);
    }

    public static boolean isLocalCoupleSleeping() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && isCoupleSleeping(mc.player.getUUID());
    }

    public static boolean isLocalPlayer1() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && isPlayer1(mc.player.getUUID());
    }

    public static float getLocalSleepFadeAlpha(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0.0f;
        }
        ClientSession session = SESSION_BY_PLAYER.get(mc.player.getUUID());
        if (session == null) {
            return 0.0f;
        }
        float progress = Mth.clamp((session.sleepTicks + partialTick) / (float) session.maxSleepTicks, 0.0f, 1.0f);
        // Smooth, slower dark fade-in over the full 15 seconds (starts gentle, deepens near sleep completion)
        float eased = progress * progress * (3.0f - 2.0f * progress);
        return Mth.clamp(eased * 0.92f, 0.0f, 0.92f);
    }

    public static Vec3 getCinematicCameraPosition(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        ClientSession session = SESSION_BY_PLAYER.get(mc.player.getUUID());
        if (session == null) {
            return null;
        }
        Vec3 center = getBedCenter(session);
        Direction toFoot = session.bedFacing.getOpposite();
        Direction side = session.bedFacing.getClockWise();
        double elapsedSec = (System.currentTimeMillis() - session.startMillis) / 1000.0;
        double swaySide = Math.sin(elapsedSec * 0.45) * 0.25;
        double swayUp = Math.sin(elapsedSec * 0.35) * 0.08;
        double footDist = 2.35;
        double camX = center.x + toFoot.getStepX() * footDist + side.getStepX() * swaySide;
        double camZ = center.z + toFoot.getStepZ() * footDist + side.getStepZ() * swaySide;
        double camY = center.y + 1.65 + swayUp;
        return new Vec3(camX, camY, camZ);
    }

    public static Vec3 getCinematicLookTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return null;
        }
        ClientSession session = SESSION_BY_PLAYER.get(mc.player.getUUID());
        return session != null ? getBedCenter(session) : null;
    }

    private static Vec3 getBedCenter(ClientSession session) {
        Direction toFoot = session.bedFacing.getOpposite();
        return new Vec3(
                session.bedPos.getX() + 0.5 + toFoot.getStepX() * 0.42,
                session.bedPos.getY() + 0.65,
                session.bedPos.getZ() + 0.5 + toFoot.getStepZ() * 0.42
        );
    }

    /**
     * Offsets and rolls player1 / player2 in PlayerModel PoseStack space while sleeping together.
     * In PlayerModel space when sleeping: +X = left side of player1, -X = right side of player1,
     * +Y = toward feet, -Y = toward head, -Z = up (sky), +Z = down (mattress).
     */
    public static void applyBodyTransform(Entity entity, PoseStack poseStack) {
        if (entity == null) {
            return;
        }
        ClientSession session = SESSION_BY_PLAYER.get(entity.getUUID());
        if (session == null) {
            return;
        }
        boolean isP1 = session.player1Uuid.equals(entity.getUUID());
        if (isP1) {
            // Shift player1 slightly toward +X (left side) so player2 fits on -X (right side)
            poseStack.translate(0.22f, 0.0f, 0.0f);
        } else {
            // Shift player2 to -X (right side) and roll -80 degrees around Y so face (-Z) turns toward player1 (+X)
            poseStack.translate(-0.22f, 0.04f, -0.06f);
            poseStack.mulPose(Axis.YP.rotationDegrees(-80.0f));
        }
    }

    /**
     * Applies sleeppose.bbmodel bone rotations for player1 and player2 after setupAnim / EMF.
     */
    public static void applyToModel(PlayerModel<?> model, ModelPart cloak, Entity entity) {
        if (entity == null) {
            return;
        }
        ClientSession session = SESSION_BY_PLAYER.get(entity.getUUID());
        if (session == null) {
            return;
        }
        double elapsedSec = (System.currentTimeMillis() - session.startMillis) / 1000.0;
        float breath = (float) Math.sin(elapsedSec * 1.6);

        if (session.player1Uuid.equals(entity.getUUID())) {
            applyPlayer1Pose(model, cloak, breath);
        } else {
            applyPlayer2Pose(model, cloak, breath);
        }
    }

    private static void applyPlayer1Pose(PlayerModel<?> model, ModelPart cloak, float breath) {
        model.body.xRot = 0.0f;
        model.body.yRot = 0.0f;
        model.body.zRot = 0.0f;

        // Look slightly toward player2 (-X -> +yRot)
        model.head.xRot = (12.5f + breath * 1.2f) * DEG_TO_RAD;
        model.head.yRot = 25.0f * DEG_TO_RAD;
        model.head.zRot = 0.0f;

        // Left arm (+X) resting flat on the bed, slightly open outward
        model.leftArm.xRot = (6.0f + breath * 1.2f) * DEG_TO_RAD;
        model.leftArm.yRot = 0.0f;
        model.leftArm.zRot = -25.0f * DEG_TO_RAD;

        // Right arm (-X) extended flat across the mattress toward player2 (+zRot -> -X)
        model.rightArm.xRot = 0.0f;
        model.rightArm.yRot = 0.0f;
        model.rightArm.zRot = 75.0f * DEG_TO_RAD;

        // Legs slightly relaxed outward
        model.leftLeg.xRot = 0.0f;
        model.leftLeg.yRot = 0.0f;
        model.leftLeg.zRot = -7.5f * DEG_TO_RAD;

        model.rightLeg.xRot = 0.0f;
        model.rightLeg.yRot = 0.0f;
        model.rightLeg.zRot = 5.0f * DEG_TO_RAD;

        syncOverlays(model, cloak);
    }

    private static void applyPlayer2Pose(PlayerModel<?> model, ModelPart cloak, float breath) {
        model.body.xRot = 0.0f;
        model.body.yRot = 0.0f;
        model.body.zRot = 0.0f;

        // Head tilted gently toward player1
        model.head.xRot = (14.0f + breath * 1.3f) * DEG_TO_RAD;
        model.head.yRot = 18.0f * DEG_TO_RAD;
        model.head.zRot = 10.0f * DEG_TO_RAD;

        // Upper arm (leftArm, +X side = sky): reach forward (-Z) and drape down (+yRot -> -X) over player1
        model.leftArm.xRot = (-72.0f + breath * 1.4f) * DEG_TO_RAD;
        model.leftArm.yRot = 25.0f * DEG_TO_RAD;
        model.leftArm.zRot = 0.0f;

        // Lower arm (rightArm, -X side = mattress): extend forward (-Z) slightly up (-yRot -> +X) along mattress
        model.rightArm.xRot = (-75.0f + breath * 1.4f) * DEG_TO_RAD;
        model.rightArm.yRot = -10.0f * DEG_TO_RAD;
        model.rightArm.zRot = 0.0f;

        // Both legs gently tucked forward (-Z) together, upper leg resting slightly downward (+zRot -> -X)
        model.leftLeg.xRot = (-18.0f + breath * 0.6f) * DEG_TO_RAD;
        model.leftLeg.yRot = 0.0f;
        model.leftLeg.zRot = 6.0f * DEG_TO_RAD;

        model.rightLeg.xRot = -10.0f * DEG_TO_RAD;
        model.rightLeg.yRot = 0.0f;
        model.rightLeg.zRot = 0.0f;

        syncOverlays(model, cloak);
    }

    private static void syncOverlays(PlayerModel<?> model, ModelPart cloak) {
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
        if (cloak != null) {
            cloak.xRot = 0.0f;
            cloak.yRot = 0.0f;
            cloak.zRot = 0.0f;
        }
    }
}
