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
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerItemInHandLayer.class)
public class PlayerItemInHandLayerMixin {
    @ModifyVariable(
            method = "renderArmWithItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private ItemStack mcaromanticinteraction$showProposalRingInHand(
            ItemStack original,
            LivingEntity entity,
            ItemStack itemStack,
            net.minecraft.world.item.ItemDisplayContext displayContext,
            HumanoidArm arm
    ) {
        if (!(entity instanceof Player player)) {
            return original;
        }
        ItemStack ring = ProposalAnimationManager.getRingStack(player.getUUID());
        if (ring.isEmpty()) {
            return original;
        }
        return arm == HumanoidArm.RIGHT ? ring : ItemStack.EMPTY;
    }
}
