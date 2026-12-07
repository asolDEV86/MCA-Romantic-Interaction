package com.mcaromanticinteraction.compat;

import java.util.List;

import com.mcaromanticinteraction.client.DivorceSignatureScreen;

import fabric.net.conczin.mca.item.BabyItem;
import fabric.net.conczin.mca.item.ItemsMCA;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Client-side MCA compatibility helpers, loaded only when MCA is present.
 */
public final class McaClientCompat {
    private McaClientCompat() {}

    public static ItemStack createDisplayBabyStack(boolean female) {
        return new ItemStack(female ? ItemsMCA.BABY_GIRL.get() : ItemsMCA.BABY_BOY.get());
    }

    public static ItemStack createEngagementRingStack() {
        return new ItemStack(ItemsMCA.ENGAGEMENT_RING.get());
    }

    public static ItemStack createWeddingRingStack() {
        return new ItemStack(ItemsMCA.WEDDING_RING.get());
    }

    public static ItemStack createDivorcePapersStack() {
        return new ItemStack(ItemsMCA.DIVORCE_PAPERS.get());
    }

    public static ItemStack createBouquetStack() {
        return new ItemStack(ItemsMCA.BOUQUET.get());
    }

    public static InteractionResultHolder<ItemStack> onUseItem(Player player, Level level, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() || !stack.is(ItemsMCA.DIVORCE_PAPERS.get())) {
            return InteractionResultHolder.pass(stack);
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(McaCompat.TAG_DIVORCE_SIGNATURE)) {
            return InteractionResultHolder.pass(stack);
        }
        byte[] signature = tag.getByteArray(McaCompat.TAG_DIVORCE_SIGNATURE);
        String spouse = tag.getString(McaCompat.TAG_DIVORCE_SPOUSE);
        DivorceSignatureScreen.openReadOnly(spouse, signature);
        return InteractionResultHolder.success(stack);
    }

    public static void onItemTooltip(
            ItemStack stack,
            TooltipFlag tooltipFlag,
            List<Component> lines
    ) {
        if (stack.is(ItemsMCA.DIVORCE_PAPERS.get())) {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains(McaCompat.TAG_DIVORCE_SIGNATURE)) {
                String spouse = tag.getString(McaCompat.TAG_DIVORCE_SPOUSE);
                lines.add(
                        Component.translatable("tooltip.mcaromanticinteraction.signed_divorce_papers", spouse)
                                .withStyle(ChatFormatting.GRAY)
                );
            }
            return;
        }
        if (stack.is(ItemsMCA.WEDDING_RING.get())
                || stack.is(ItemsMCA.WEDDING_RING_RG.get())
                || stack.is(ItemsMCA.ENGAGEMENT_RING.get())
                || stack.is(ItemsMCA.ENGAGEMENT_RING_RG.get())) {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.contains(McaCompat.TAG_MARRIED_PARTNER_A) && tag.contains(McaCompat.TAG_MARRIED_PARTNER_B)) {
                String partnerA = tag.getString(McaCompat.TAG_MARRIED_PARTNER_A);
                String partnerB = tag.getString(McaCompat.TAG_MARRIED_PARTNER_B);
                lines.add(
                        Component.translatable("tooltip.mcaromanticinteraction.married_ring", partnerA, partnerB)
                                .withStyle(ChatFormatting.LIGHT_PURPLE)
                );
            }
            return;
        }
        if (!(stack.getItem() instanceof BabyItem)) {
            return;
        }
        CompoundTag babyTag = BabyItem.getBabyNbt(stack);
        if (babyTag == null) {
            return;
        }

        replaceParentLine(lines, "item.mca.baby.mother", babyTag.getString("motherName"));
        replaceParentLine(lines, "item.mca.baby.father", babyTag.getString("fatherName"));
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
