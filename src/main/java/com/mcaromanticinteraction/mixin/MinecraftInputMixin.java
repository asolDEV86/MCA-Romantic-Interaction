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
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftInputMixin {
    @Shadow
    @Final
    public Options options;

    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$blockLeftClick(CallbackInfoReturnable<Boolean> cir) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$blockRightClick(CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ci.cancel();
        }
    }

    @Inject(method = "pickBlock()V", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$blockPickBlock(CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleKeybinds()V", at = @At("HEAD"))
    private void mcaromanticinteraction$blockHotbarAndHandKeys(CallbackInfo ci) {
        if (!ProposalAnimationManager.isLocalPlayerProposing()) {
            return;
        }
        while (this.options.keySwapOffhand.consumeClick()) {
            // Block swapping items
        }
        while (this.options.keyDrop.consumeClick()) {
            // Block dropping item
        }
        for (KeyMapping hotbarKey : this.options.keyHotbarSlots) {
            while (hotbarKey.consumeClick()) {
                // Block hotbar key switching
            }
        }
    }
}
