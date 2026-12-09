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
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Translates the cape PoseStack down by 5 pixels during the kneeling proposal pose
 * so it works identically with both vanilla rendering and Fresh Animations / EMF.
 */
@Mixin(value = CapeLayer.class, priority = 2000)
public class CapeLayerMixin {
    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",
                    shift = At.Shift.AFTER
            )
    )
    private void mcaromanticinteraction$dropCapeDuringProposal(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (player.isSleeping() || player.isSwimming() || player.isPassenger()) {
            return;
        }
        float dropPx = ProposalAnimationManager.getTorsoDropPx(player.getUUID());
        if (dropPx > 0.001f) {
            poseStack.translate(0.0f, dropPx / 16.0f, 0.0f);
        }
    }
}
