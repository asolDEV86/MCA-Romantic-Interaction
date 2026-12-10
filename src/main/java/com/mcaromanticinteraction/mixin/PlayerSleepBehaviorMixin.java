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

import com.mcaromanticinteraction.CoupleSleepManager;
import com.mcaromanticinteraction.client.CoupleSleepClientManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerSleepBehaviorMixin {
    @Inject(method = "isSleepingLongEnough()Z", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$coupleSleepDuration(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide) {
            if (CoupleSleepClientManager.isCoupleSleeping(self.getUUID())) {
                cir.setReturnValue(CoupleSleepClientManager.isCoupleSleepLongEnough(self.getUUID()));
            }
            return;
        }
        if (CoupleSleepManager.isCoupleSleeping(self)) {
            cir.setReturnValue(CoupleSleepManager.isCoupleSleepLongEnough(self));
        }
    }

    @Inject(method = "stopSleepInBed(ZZ)V", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$preventPlayer1WakeEarly(
            boolean wakeImmediately,
            boolean updateLevelForSleepingPlayers,
            CallbackInfo ci
    ) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide) {
            if (!CoupleSleepManager.canPlayerLeaveBed(self)) {
                ci.cancel();
                return;
            }
            CoupleSleepManager.onPlayerStopSleeping(self);
        }
    }

    @Inject(method = "stopSleepInBed(ZZ)V", at = @At("RETURN"))
    private void mcaromanticinteraction$restoreOccupiedBed(
            boolean wakeImmediately,
            boolean updateLevelForSleepingPlayers,
            CallbackInfo ci
    ) {
        Player self = (Player) (Object) this;
        if (!self.level().isClientSide) {
            CoupleSleepManager.onPlayerStoppedSleepingPost(self);
        }
    }
}
