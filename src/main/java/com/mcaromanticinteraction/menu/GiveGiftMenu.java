/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.menu;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.ModRegistry;
import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.item.GiftItem;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class GiveGiftMenu extends AbstractContainerMenu {
    public static final int GIFT_SLOTS = GiftMenu.GIFT_SLOTS;
    public static final int BUTTON_SEND = 0;
    public static final int BUTTON_BACK = 1;

    public record OpenData(UUID targetUuid, String targetName, int visualTargetId) {
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,
                OpenData::targetUuid,
                ByteBufCodecs.STRING_UTF8,
                OpenData::targetName,
                ByteBufCodecs.VAR_INT,
                OpenData::visualTargetId,
                OpenData::new
        );
    }

    private final SimpleContainer giftContainer = new SimpleContainer(GIFT_SLOTS);
    private final UUID targetUuid;
    private final String targetName;
    private final int visualTargetId;
    private boolean giftSent;
    private boolean returningToMenu;

    public GiveGiftMenu(int containerId, Inventory playerInventory, OpenData data) {
        this(containerId, playerInventory, data.targetUuid(), data.targetName(), data.visualTargetId());
    }

    public GiveGiftMenu(
            int containerId,
            Inventory playerInventory,
            UUID targetUuid,
            String targetName,
            int visualTargetId
    ) {
        super(ModRegistry.GIVE_GIFT_MENU, containerId);
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.visualTargetId = visualTargetId;

        for (int col = 0; col < GIFT_SLOTS; col++) {
            this.addSlot(new Slot(this.giftContainer, col, 8 + col * 18, 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof GiftItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, 9 + row * 9 + col, 8 + col * 18, 74 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 132));
        }
    }

    public boolean hasGift() {
        for (int i = 0; i < GIFT_SLOTS; i++) {
            ItemStack stack = this.giftContainer.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof GiftItem) {
                return true;
            }
        }
        return false;
    }

    public String getTargetName() {
        return this.targetName;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_BACK) {
            if (player.level().isClientSide) {
                return true;
            }
            if (this.giftSent || this.returningToMenu || !(player instanceof ServerPlayer sender)) {
                return false;
            }
            this.returningToMenu = true;
            this.clearContainer(sender, this.giftContainer);
            ServerPlayer targetPlayer = sender.server.getPlayerList().getPlayer(this.targetUuid);
            Entity target = targetPlayer != null ? targetPlayer : sender.serverLevel().getEntity(this.visualTargetId);
            sender.closeContainer();
            if (target != null
                    && target.isAlive()
                    && target.level() == sender.level()
                    && sender.distanceToSqr(target) <= InteractionTest.MAX_INTERACT_DISTANCE_SQR) {
                InteractionTest.sendPlayerMenuTo(sender, target);
            }
            return true;
        }
        if (id != BUTTON_SEND) {
            return false;
        }
        if (player.level().isClientSide) {
            return true;
        }
        if (this.giftSent || this.returningToMenu || !(player instanceof ServerPlayer sender)) {
            return false;
        }
        if (!hasGift()) {
            return false;
        }

        ServerPlayer targetPlayer = sender.server.getPlayerList().getPlayer(this.targetUuid);
        Entity visualTarget = targetPlayer != null ? targetPlayer : sender.serverLevel().getEntity(this.visualTargetId);

        if (visualTarget == null
                || visualTarget == sender
                || visualTarget.level() != sender.level()
                || sender.distanceToSqr(visualTarget) > InteractionTest.MAX_INTERACT_DISTANCE_SQR) {
            sender.displayClientMessage(
                    Component.translatable("message.mcaromanticinteraction.gift.target_too_far")
                            .withStyle(ChatFormatting.RED),
                    true
            );
            return false;
        }

        if (FabricLoader.getInstance().isModLoaded("mca") && !McaCompat.areCoupled(sender, this.targetUuid)) {
            return false;
        }

        List<ItemStack> giftsToSend = new ArrayList<>();
        for (int i = 0; i < GIFT_SLOTS; i++) {
            ItemStack slotItem = this.giftContainer.getItem(i);
            if (!slotItem.isEmpty() && slotItem.getItem() instanceof GiftItem) {
                giftsToSend.add(this.giftContainer.removeItem(i, 1));
            }
        }
        if (giftsToSend.isEmpty()) {
            return false;
        }
        this.giftSent = true;

        if (targetPlayer != null) {
            for (ItemStack giftToSend : giftsToSend) {
                if (!targetPlayer.addItem(giftToSend)) {
                    targetPlayer.drop(giftToSend, false);
                }
            }
            targetPlayer.inventoryMenu.broadcastChanges();
            targetPlayer.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.give_gift_target", sender.getDisplayName())
                            .withStyle(ChatFormatting.AQUA)
            );
        }

        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.spawnKissHearts(visualTarget);
        }

        sender.level().playSound(
                null,
                sender.getX(),
                sender.getY(),
                sender.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.9F,
                1.3F
        );
        sender.level().playSound(
                null,
                sender.getX(),
                sender.getY(),
                sender.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.7F,
                1.2F
        );

        sender.sendSystemMessage(
                Component.translatable("message.mcaromanticinteraction.mca.give_gift_sender", this.targetName)
                        .withStyle(ChatFormatting.AQUA)
        );
        sender.closeContainer();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack slotStack = slot.getItem();
        ItemStack copy = slotStack.copy();

        if (index < GIFT_SLOTS) {
            if (!this.moveItemStackTo(slotStack, GIFT_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!(slotStack.getItem() instanceof GiftItem)) {
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(slotStack, 0, GIFT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (slotStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        if (!this.giftSent && !this.returningToMenu) {
            this.clearContainer(player, this.giftContainer);
        }
        super.removed(player);
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.giftSent || this.returningToMenu) {
            return false;
        }
        if (player instanceof ServerPlayer sender) {
            ServerPlayer targetPlayer = sender.server.getPlayerList().getPlayer(this.targetUuid);
            Entity visualTarget = targetPlayer != null ? targetPlayer : sender.serverLevel().getEntity(this.visualTargetId);
            return visualTarget != null
                    && visualTarget.isAlive()
                    && visualTarget.level() == sender.level()
                    && sender.distanceToSqr(visualTarget) <= InteractionTest.MAX_INTERACT_DISTANCE_SQR;
        }
        return true;
    }
}
