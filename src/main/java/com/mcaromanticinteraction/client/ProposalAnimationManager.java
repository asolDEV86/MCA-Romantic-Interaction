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

    private record AnimState(boolean active, long startTimeMs, float startWeight, ItemStack ringStack) {}

    private static final Map<UUID, AnimState> STATES = new HashMap<>();

    private ProposalAnimationManager() {
    }

    public static void handlePayload(ProposalAnimationPayload payload) {
        long now = Util.getMillis();
        float currentWeight = getBlendWeight(payload.playerUuid(), now);
        ItemStack ring = payload.active() ? payload.ringStack() : ItemStack.EMPTY;
        STATES.put(payload.playerUuid(), new AnimState(payload.active(), now, currentWeight, ring));
    }

    public static void clear() {
        STATES.clear();
    }

    public static boolean isLocalPlayerProposing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        AnimState state = STATES.get(mc.player.getUUID());
        return state != null && state.active();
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
        float w = getBlendWeight(player.getUUID());
        if (w <= 0.001f) {
            return;
        }

        model.head.x = Mth.lerp(w, model.head.x, 0.0f);
        model.head.y = Mth.lerp(w, model.head.y, TORSO_DROP_Y);
        model.head.z = Mth.lerp(w, model.head.z, 0.0f);
        model.head.zRot = Mth.lerp(w, model.head.zRot, 0.0f);

        model.body.x = Mth.lerp(w, model.body.x, 0.0f);
        model.body.y = Mth.lerp(w, model.body.y, TORSO_DROP_Y);
        model.body.z = Mth.lerp(w, model.body.z, 0.0f);
        model.body.xRot = Mth.lerp(w, model.body.xRot, 0.0f);
        model.body.yRot = Mth.lerp(w, model.body.yRot, 0.0f);
        model.body.zRot = Mth.lerp(w, model.body.zRot, 0.0f);
        if (cloak != null) {
            cloak.y = Mth.lerp(w, cloak.y, TORSO_DROP_Y);
        }

        model.leftArm.x = Mth.lerp(w, model.leftArm.x, 5.0f);
        model.leftArm.y = Mth.lerp(w, model.leftArm.y, 2.0f + TORSO_DROP_Y);
        model.leftArm.z = Mth.lerp(w, model.leftArm.z, 0.0f);
        model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, LEFT_ARM_X_ROT);
        model.leftArm.yRot = Mth.lerp(w, model.leftArm.yRot, LEFT_ARM_Y_ROT);
        model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, LEFT_ARM_Z_ROT);

        model.rightArm.x = Mth.lerp(w, model.rightArm.x, -5.0f);
        model.rightArm.y = Mth.lerp(w, model.rightArm.y, 2.0f + TORSO_DROP_Y);
        model.rightArm.z = Mth.lerp(w, model.rightArm.z, 0.0f);
        model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, RIGHT_ARM_X_ROT);
        model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, RIGHT_ARM_Y_ROT);
        model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, RIGHT_ARM_Z_ROT);

        model.leftLeg.x = Mth.lerp(w, model.leftLeg.x, 1.9f);
        model.leftLeg.y = Mth.lerp(w, model.leftLeg.y, LEFT_LEG_Y);
        model.leftLeg.z = Mth.lerp(w, model.leftLeg.z, LEFT_LEG_Z);
        model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, LEFT_LEG_X_ROT);
        model.leftLeg.yRot = Mth.lerp(w, model.leftLeg.yRot, 0.0f);
        model.leftLeg.zRot = Mth.lerp(w, model.leftLeg.zRot, 0.0f);

        model.rightLeg.x = Mth.lerp(w, model.rightLeg.x, -1.9f);
        model.rightLeg.y = Mth.lerp(w, model.rightLeg.y, RIGHT_LEG_Y);
        model.rightLeg.z = Mth.lerp(w, model.rightLeg.z, RIGHT_LEG_Z);
        model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, RIGHT_LEG_X_ROT);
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
