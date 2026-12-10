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
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class ServerLevelSleepMixin {
    @Inject(method = "wakeUpAllPlayers()V", at = @At("HEAD"))
    private void mcaromanticinteraction$onWakeUpAllPlayers(CallbackInfo ci) {
        CoupleSleepManager.onWakeUpAllPlayers((ServerLevel) (Object) this);
    }
}
