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
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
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
 * In third-person / remote player rendering, hides any held items and renders the
 * wedding ring centered between both hands while the player is in the kneeling proposal pose.
 * First-person hand rendering is untouched.
 */
@Mixin(ItemInHandLayer.class)
public class ItemInHandLayerMixin<T extends LivingEntity, M extends EntityModel<T> & ArmedModel> {
    @Shadow
    @Final
    private ItemInHandRenderer itemInHandRenderer;

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mcaromanticinteraction$renderProposalRingBetweenHands(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            T livingEntity,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!(livingEntity instanceof Player player)) {
            return;
        }
        ItemStack ring = ProposalAnimationManager.getRingStack(player.getUUID());
        if (ring.isEmpty()) {
            return;
        }

        // Always suppress normal third-person held items during the proposal pose
        ci.cancel();

        if (player.isSleeping() || player.isSwimming() || player.isPassenger()) {
            return;
        }

        float w = ProposalAnimationManager.getBlendWeight(player.getUUID());
        float scale = 0.44f * w;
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
                livingEntity,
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
