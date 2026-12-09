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

import com.mcaromanticinteraction.network.ProposalAnimationPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Smoothly interpolates a player into and out of the kneeling marriage proposal pose from dsds.bbmodel.
 */
public final class ProposalAnimationManager {
    private static final float ENTER_DURATION_MS = 417.0f; // 0.41667s from dsds.bbmodel
    private static final float EXIT_DURATION_MS = 350.0f;
    private static final float MAX_HEAD_YAW_OFFSET_DEG = 60.0f;
    private static final float MIN_HEAD_PITCH_DEG = -55.0f;
    private static final float MAX_HEAD_PITCH_DEG = 45.0f;

    // Target pose values derived from dsds.bbmodel
    private static final float TORSO_DROP_Y = 5.0f;
    private static final float LEFT_ARM_X_ROT = (float) Math.toRadians(-92.97532);
    private static final float LEFT_ARM_Y_ROT = (float) Math.toRadians(19.82169);
    private static final float LEFT_ARM_Z_ROT = (float) Math.toRadians(-2.71994);
    private static final float RIGHT_ARM_X_ROT = (float) Math.toRadians(-93.11003);
    private static final float RIGHT_ARM_Y_ROT = (float) Math.toRadians(-22.29711);
    private static final float RIGHT_ARM_Z_ROT = (float) Math.toRadians(3.09472);

    private static final float LEFT_LEG_Y = 17.0f;
    private static final float LEFT_LEG_Z = -0.8f;
    private static final float LEFT_LEG_X_ROT = (float) Math.toRadians(55.0);

    private static final float RIGHT_LEG_Y = 13.0f;
    private static final float RIGHT_LEG_Z = -4.5f;
    private static final float RIGHT_LEG_X_ROT = (float) Math.toRadians(22.5);

    private record AnimState(boolean active, long startTimeMs, float startWeight, float bodyYaw, ItemStack ringStack) {}

    private static final Map<UUID, AnimState> STATES = new HashMap<>();
    private static int lockedHotbarSlot = -1;

    private ProposalAnimationManager() {
    }

    public static void handlePayload(ProposalAnimationPayload payload) {
        long now = Util.getMillis();
        float currentWeight = getBlendWeight(payload.playerUuid(), now);
        AnimState previous = STATES.get(payload.playerUuid());
        float bodyYaw = payload.active()
                ? payload.bodyYaw()
                : (previous != null ? previous.bodyYaw() : payload.bodyYaw());
        ItemStack ring = payload.active() ? payload.ringStack() : ItemStack.EMPTY;
        STATES.put(payload.playerUuid(), new AnimState(payload.active(), now, currentWeight, bodyYaw, ring));

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getUUID().equals(payload.playerUuid())) {
            lockedHotbarSlot = payload.active() ? mc.player.getInventory().selected : -1;
        }
    }

    public static void clear() {
        STATES.clear();
        lockedHotbarSlot = -1;
    }

    public static void enforceLocalSlotLock(Player player) {
        if (player != null && isLocalPlayerProposing() && lockedHotbarSlot >= 0) {
            if (player.getInventory().selected != lockedHotbarSlot) {
                player.getInventory().selected = lockedHotbarSlot;
            }
        }
    }

    public static boolean isLocalPlayerProposing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        AnimState state = STATES.get(mc.player.getUUID());
        return state != null && state.active();
    }

    public static void clampLocalPlayerLook(Player player) {
        if (player == null) {
            return;
        }
        AnimState state = STATES.get(player.getUUID());
        if (state == null || !state.active()) {
            return;
        }
        float anchorYaw = state.bodyYaw();
        float yawDelta = Mth.wrapDegrees(player.getYRot() - anchorYaw);
        float clampedDelta = Mth.clamp(yawDelta, -MAX_HEAD_YAW_OFFSET_DEG, MAX_HEAD_YAW_OFFSET_DEG);
        float clampedYaw = anchorYaw + clampedDelta;
        player.setYRot(clampedYaw);
        player.yRotO = clampedYaw;
        player.setYHeadRot(clampedYaw);
        player.yHeadRotO = clampedYaw;

        float clampedPitch = Mth.clamp(player.getXRot(), MIN_HEAD_PITCH_DEG, MAX_HEAD_PITCH_DEG);
        player.setXRot(clampedPitch);
        player.xRotO = clampedPitch;

        player.yBodyRot = anchorYaw;
        player.yBodyRotO = anchorYaw;
    }

    public static void lockBodyYawIfProposing(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return;
        }
        AnimState state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        if (getBlendWeight(player.getUUID()) > 0.001f) {
            float anchorYaw = state.bodyYaw();
            player.yBodyRot = anchorYaw;
            player.yBodyRotO = anchorYaw;
        }
    }

    public static ItemStack getRingStack(UUID playerUuid) {
        AnimState state = STATES.get(playerUuid);
        if (state == null || !state.active()) {
            return ItemStack.EMPTY;
        }
        return state.ringStack();
    }

    public static boolean isAnimating(UUID playerUuid) {
        return getBlendWeight(playerUuid) > 0.001f;
    }

    public static float getBlendWeight(UUID playerUuid) {
        return getBlendWeight(playerUuid, Util.getMillis());
    }

    public static float getTorsoDropPx(UUID playerUuid) {
        long now = Util.getMillis();
        float w = getBlendWeight(playerUuid, now);
        if (w <= 0.001f) {
            return 0.0f;
        }
        float t = getAnimTimeSeconds(now);
        float breath = 0.22f * Mth.sin(t * 2.1f);
        return (TORSO_DROP_Y + breath) * w;
    }

    public static float getArmsDropPx(UUID playerUuid) {
        long now = Util.getMillis();
        float w = getBlendWeight(playerUuid, now);
        if (w <= 0.001f) {
            return 0.0f;
        }
        float t = getAnimTimeSeconds(now);
        float torsoY = TORSO_DROP_Y + 0.22f * Mth.sin(t * 2.1f);
        float armBreath = Mth.sin(t * 2.1f - 0.55f);
        return (torsoY + 0.14f * armBreath) * w;
    }

    private static float getAnimTimeSeconds(long nowMs) {
        return (nowMs % 1_000_000L) / 1000.0f;
    }

    private static float getBlendWeight(UUID playerUuid, long nowMs) {
        AnimState state = STATES.get(playerUuid);
        if (state == null) {
            return 0.0f;
        }
        float duration = state.active() ? ENTER_DURATION_MS : EXIT_DURATION_MS;
        float progress = Mth.clamp((nowMs - state.startTimeMs()) / duration, 0.0f, 1.0f);
        // Smoothstep easing for fluid transition into and out of the kneeling pose
        float eased = progress * progress * (3.0f - 2.0f * progress);
        float target = state.active() ? 1.0f : 0.0f;
        float weight = Mth.lerp(eased, state.startWeight(), target);
        if (!state.active() && progress >= 1.0f) {
            STATES.remove(playerUuid);
            return 0.0f;
        }
        return weight;
    }

    public static void applyToModel(PlayerModel<?> model, ModelPart cloak, LivingEntity entity) {
        if (!(entity instanceof Player player) || player.isSleeping() || player.isSwimming() || player.isPassenger()) {
            return;
        }
        long now = Util.getMillis();
        float w = getBlendWeight(player.getUUID(), now);
        if (w <= 0.001f) {
            return;
        }

        // Fresh Animations-inspired organic idle breathing and subtle sway
        float t = getAnimTimeSeconds(now);
        float breathPrimary = Mth.sin(t * 2.1f);
        float breathSecondary = Mth.cos(t * 1.4f);
        float armBreath = Mth.sin(t * 2.1f - 0.55f);

        float torsoY = TORSO_DROP_Y + 0.22f * breathPrimary;
        float torsoXRot = 0.045f + 0.018f * breathPrimary;
        float headTiltZ = 0.028f * breathSecondary;
        float headNodX = 0.018f * Mth.cos(t * 2.1f);

        float maxHeadYawRad = (float) Math.toRadians(MAX_HEAD_YAW_OFFSET_DEG);
        float clampedHeadYRot = Mth.clamp(model.head.yRot, -maxHeadYawRad, maxHeadYawRad);

        model.head.x = Mth.lerp(w, model.head.x, 0.0f);
        model.head.y = Mth.lerp(w, model.head.y, torsoY);
        model.head.z = Mth.lerp(w, model.head.z, -0.35f);
        model.head.xRot = Mth.lerp(w, model.head.xRot, model.head.xRot + headNodX);
        model.head.yRot = Mth.lerp(w, model.head.yRot, clampedHeadYRot);
        model.head.zRot = Mth.lerp(w, model.head.zRot, headTiltZ);

        model.body.x = Mth.lerp(w, model.body.x, 0.0f);
        model.body.y = Mth.lerp(w, model.body.y, torsoY);
        model.body.z = Mth.lerp(w, model.body.z, 0.0f);
        model.body.xRot = Mth.lerp(w, model.body.xRot, torsoXRot);
        model.body.yRot = Mth.lerp(w, model.body.yRot, 0.0f);
        model.body.zRot = Mth.lerp(w, model.body.zRot, 0.012f * breathSecondary);

        model.leftArm.x = Mth.lerp(w, model.leftArm.x, 5.0f);
        model.leftArm.y = Mth.lerp(w, model.leftArm.y, 2.0f + torsoY + 0.14f * armBreath);
        model.leftArm.z = Mth.lerp(w, model.leftArm.z, -0.25f);
        model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, LEFT_ARM_X_ROT + 0.04f * armBreath);
        model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, LEFT_ARM_Y_ROT + 0.015f * breathSecondary);
        model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, LEFT_ARM_Z_ROT - 0.02f * breathSecondary);

        model.rightArm.x = Mth.lerp(w, model.rightArm.x, -5.0f);
        model.rightArm.y = Mth.lerp(w, model.rightArm.y, 2.0f + torsoY + 0.14f * armBreath);
        model.rightArm.z = Mth.lerp(w, model.rightArm.z, -0.25f);
        model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, RIGHT_ARM_X_ROT + 0.04f * armBreath);
        model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, RIGHT_ARM_Y_ROT - 0.015f * breathSecondary);
        model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, RIGHT_ARM_Z_ROT + 0.02f * breathSecondary);

        model.leftLeg.x = Mth.lerp(w, model.leftLeg.x, 1.9f);
        model.leftLeg.y = Mth.lerp(w, model.leftLeg.y, LEFT_LEG_Y + 0.08f * breathPrimary);
        model.leftLeg.z = Mth.lerp(w, model.leftLeg.z, LEFT_LEG_Z);
        model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, LEFT_LEG_X_ROT);
        model.leftLeg.yRot = Mth.lerp(w, model.leftLeg.yRot, 0.0f);
        model.leftLeg.zRot = Mth.lerp(w, model.leftLeg.zRot, 0.0f);

        model.rightLeg.x = Mth.lerp(w, model.rightLeg.x, -1.9f);
        model.rightLeg.y = Mth.lerp(w, model.rightLeg.y, RIGHT_LEG_Y + 0.08f * breathPrimary);
        model.rightLeg.z = Mth.lerp(w, model.rightLeg.z, RIGHT_LEG_Z);
        model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, RIGHT_LEG_X_ROT - 0.015f * breathPrimary);
        model.rightLeg.yRot = Mth.lerp(w, model.rightLeg.yRot, 0.0f);
        model.rightLeg.zRot = Mth.lerp(w, model.rightLeg.zRot, 0.0f);

        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }
}
