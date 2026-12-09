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
import com.mojang.math.Axis;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces held items during the kneeling proposal pose with the wedding ring
 * centered between both hands.
 */
@Mixin(PlayerItemInHandLayer.class)
public class PlayerItemInHandLayerMixin {
    @Shadow
    @Final
    private ItemInHandRenderer itemInHandRenderer;

    @Inject(
            method = "renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mcaromanticinteraction$renderProposalRingBetweenHands(
            LivingEntity entity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }
        ItemStack ring = ProposalAnimationManager.getRingStack(player.getUUID());
        if (ring.isEmpty()) {
            return;
        }

        // Hide normal held items on both hands while proposing
        ci.cancel();

        if (arm != HumanoidArm.RIGHT) {
            return;
        }

        float w = ProposalAnimationManager.getBlendWeight(player.getUUID());
        float scale = 0.42f * w;
        if (scale <= 0.01f) {
            return;
        }

        float handsY = (2.0f + ProposalAnimationManager.getArmsDropPx(player.getUUID())) / 16.0f - 0.02f;
        poseStack.pushPose();
        poseStack.translate(0.0f, handsY, -0.60f);
        poseStack.mulPose(Axis.XP.rotationDegrees(110.0f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0f));
        poseStack.scale(scale, scale, scale);
        this.itemInHandRenderer.renderItem(
                entity,
                ring,
                ItemDisplayContext.FIXED,
                false,
                poseStack,
                buffer,
                packedLight
        );
        poseStack.popPose();
    }
}
