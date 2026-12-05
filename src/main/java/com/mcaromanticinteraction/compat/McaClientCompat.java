package com.mcaromanticinteraction.compat;

import java.util.List;

import com.mcaromanticinteraction.client.DivorceSignatureScreen;

import net.conczin.mca.item.BabyItem;
import net.conczin.mca.item.components.BabyParentsComponent;
import net.conczin.mca.registry.DataComponentsMCA;
import net.conczin.mca.registry.ItemsMCA;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Client-side MCA compatibility helpers, loaded only when MCA is present.
 */
public final class McaClientCompat {
    private McaClientCompat() {}

    public static ItemStack createDisplayBabyStack(boolean female) {
        return new ItemStack(female ? ItemsMCA.BABY_GIRL : ItemsMCA.BABY_BOY);
    }

    public static ItemStack createEngagementRingStack() {
        return new ItemStack(ItemsMCA.ENGAGEMENT_RING);
    }

    public static ItemStack createWeddingRingStack() {
        return new ItemStack(ItemsMCA.WEDDING_RING);
    }

    public static ItemStack createDivorcePapersStack() {
        return new ItemStack(ItemsMCA.DIVORCE_PAPERS);
    }

    public static ItemStack createBouquetStack() {
        return new ItemStack(ItemsMCA.BOUQUET);
    }

    public static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() || !stack.is(ItemsMCA.DIVORCE_PAPERS)) {
            return InteractionResultHolder.pass(stack);
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return InteractionResultHolder.pass(stack);
        }
        CompoundTag tag = customData.copyTag();
        if (!tag.contains(McaCompat.TAG_DIVORCE_SIGNATURE)) {
            return InteractionResultHolder.pass(stack);
        }
        byte[] signature = tag.getByteArray(McaCompat.TAG_DIVORCE_SIGNATURE);
        String spouse = tag.getString(McaCompat.TAG_DIVORCE_SPOUSE);
        DivorceSignatureScreen.openReadOnly(spouse, signature);
        return InteractionResultHolder.success(stack);
    }

    public static void onItemTooltip(
            ItemStack stack,
            Item.TooltipContext tooltipContext,
            TooltipFlag tooltipFlag,
            List<Component> lines
    ) {
        if (stack.is(ItemsMCA.DIVORCE_PAPERS)) {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null && customData.copyTag().contains(McaCompat.TAG_DIVORCE_SIGNATURE)) {
                String spouse = customData.copyTag().getString(McaCompat.TAG_DIVORCE_SPOUSE);
                lines.add(
                        Component.translatable("tooltip.mcaromanticinteraction.signed_divorce_papers", spouse)
                                .withStyle(ChatFormatting.GRAY)
                );
            }
            return;
        }
        if (stack.is(ItemsMCA.WEDDING_RING)
                || stack.is(ItemsMCA.WEDDING_RING_RG)
                || stack.is(ItemsMCA.ENGAGEMENT_RING)
                || stack.is(ItemsMCA.ENGAGEMENT_RING_RG)) {
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains(McaCompat.TAG_MARRIED_PARTNER_A) && tag.contains(McaCompat.TAG_MARRIED_PARTNER_B)) {
                    String partnerA = tag.getString(McaCompat.TAG_MARRIED_PARTNER_A);
                    String partnerB = tag.getString(McaCompat.TAG_MARRIED_PARTNER_B);
                    lines.add(
                            Component.translatable("tooltip.mcaromanticinteraction.married_ring", partnerA, partnerB)
                                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                    );
                }
            }
            return;
        }
        if (!(stack.getItem() instanceof BabyItem)) {
            return;
        }
        BabyParentsComponent parents = stack.get(DataComponentsMCA.BABY_PARENTS);
        if (parents == null) {
            return;
        }

        replaceParentLine(lines, "item.mca.baby.mother", parents.motherName());
        replaceParentLine(lines, "item.mca.baby.father", parents.fatherName());
    }

    private static void replaceParentLine(List<Component> tooltip, String translationKey, String parentLabel) {
        if (parentLabel == null || parentLabel.isEmpty()) {
            return;
        }
        String prefix = Component.translatable(translationKey, "").getString();
        for (int i = 0; i < tooltip.size(); i++) {
            if (tooltip.get(i).getString().startsWith(prefix)) {
                tooltip.set(i, Component.translatable(translationKey, parentLabel).withStyle(ChatFormatting.GRAY));
                return;
            }
        }
    }
}
