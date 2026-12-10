/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.mixin;

import com.mcaromanticinteraction.client.CoupleSleepClientManager;
import com.mcaromanticinteraction.client.ProposalAnimationManager;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lowers the first-person camera while kneeling in a proposal, and runs an orbital cinematic camera
 * when two married players sleep together in the same bed.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    public abstract Vec3 getPosition();

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Inject(
            method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At("TAIL")
    )
    private void mcaromanticinteraction$updateCustomCamera(
            BlockGetter level,
            Entity entity,
            boolean detached,
            boolean thirdPersonReverse,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }

        if (CoupleSleepClientManager.isLocalCoupleSleeping()) {
            Vec3 camPos = CoupleSleepClientManager.getCinematicCameraPosition(partialTick);
            Vec3 target = CoupleSleepClientManager.getCinematicLookTarget();
            if (camPos != null && target != null) {
                this.detached = true;
                this.setPosition(camPos.x, camPos.y, camPos.z);
                double dx = target.x - camPos.x;
                double dy = target.y - camPos.y;
                double dz = target.z - camPos.z;
                double horiz = Math.sqrt(dx * dx + dz * dz);
                float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                float pitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));
                this.setRotation(yaw, pitch);
            }
            return;
        }

        if (detached || player.isSleeping() || player.isSwimming() || player.isPassenger()) {
            return;
        }
        float dropPx = ProposalAnimationManager.getTorsoDropPx(player.getUUID());
        if (dropPx > 0.001f) {
            Vec3 pos = this.getPosition();
            this.setPosition(pos.x, pos.y - (dropPx / 16.0), pos.z);
        }
    }
}
