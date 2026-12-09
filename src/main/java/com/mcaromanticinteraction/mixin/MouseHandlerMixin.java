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

import com.mcaromanticinteraction.client.ProposalAnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "turnPlayer(D)V", at = @At("TAIL"))
    private void mcaromanticinteraction$clampCameraDuringProposal(double movementTime, CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ProposalAnimationManager.clampLocalPlayerLook(Minecraft.getInstance().player);
        }
    }

    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$blockHotbarScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ci.cancel();
        }
    }
}
