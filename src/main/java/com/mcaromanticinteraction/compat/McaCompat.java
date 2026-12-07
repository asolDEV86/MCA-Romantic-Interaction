package com.mcaromanticinteraction.compat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.mcaromanticinteraction.BabyCooldownData;
import com.mcaromanticinteraction.CelebrationManager;
import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.network.DivorceOfferPayload;
import com.mcaromanticinteraction.network.DivorcePaymentPayload;
import com.mcaromanticinteraction.network.DivorceSignaturePayload;
import com.mcaromanticinteraction.network.MarriageSurnameConfirmPayload;
import com.mcaromanticinteraction.network.MarriageSurnamePromptPayload;
import com.mcaromanticinteraction.network.PartnerRequestPayload;
import com.mcaromanticinteraction.network.PartnerRequestPayload.RequestType;
import com.mcaromanticinteraction.network.PartnerTagsPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mojang.authlib.GameProfile;

import net.conczin.mca.Config;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.VillagerFactory;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.relationship.AgeState;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.conczin.mca.entity.ai.relationship.RelationshipState;
import net.conczin.mca.item.BabyItem;
import net.conczin.mca.item.components.BabyParentsComponent;
import net.conczin.mca.registry.DataComponentsMCA;
import net.conczin.mca.registry.ItemsMCA;
import net.conczin.mca.server.world.data.FamilyTree;
import net.conczin.mca.server.world.data.PlayerSaveData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Isolated bridge to MCA Reborn so the mod can still run when MCA is not installed.
 */
public final class McaCompat {
    public static final String MOD_ID = "mca";
    private static final int REQUEST_TIMEOUT_SECONDS = 10;
    private static final int REQUEST_TIMEOUT_TICKS = REQUEST_TIMEOUT_SECONDS * 20;
    private static final int DIVORCE_PAYMENT_TIMEOUT_SECONDS = 20;
    private static final int DIVORCE_PAYMENT_TIMEOUT_TICKS = DIVORCE_PAYMENT_TIMEOUT_SECONDS * 20;
    private static final int MAX_DIVORCE_DIAMONDS = 64;

    private record PendingRequest(UUID requesterUuid, UUID targetUuid, RequestType type, int expiresAtTick) {}
    private record PendingDivorceOffer(UUID requesterUuid, UUID targetUuid) {}
    private record PendingDivorcePayment(UUID payerUuid, UUID receiverUuid, int diamondAmount, int expiresAtTick) {}
    private record PendingSurnameApproval(UUID proposerUuid, UUID responderUuid, String surname) {}

    public static final String TAG_DIVORCE_SIGNATURE = "mcaromanticinteraction_signature";
    public static final String TAG_DIVORCE_SPOUSE = "mcaromanticinteraction_spouse";
    public static final String TAG_MARRIED_PARTNER_A = "mcaromanticinteraction_partner_a";
    public static final String TAG_MARRIED_PARTNER_B = "mcaromanticinteraction_partner_b";

    // Maps target UUID -> active request waiting for a 10-second Yes/No response.
    private static final Map<UUID, PendingRequest> PENDING_REQUESTS = new HashMap<>();
    // Maps target UUID -> active divorce offer waiting for diamond amount selection.
    private static final Map<UUID, PendingDivorceOffer> PENDING_DIVORCE_OFFERS = new HashMap<>();
    // Maps payer UUID -> demanded diamond payment waiting for confirmation.
    private static final Map<UUID, PendingDivorcePayment> PENDING_DIVORCE_PAYMENTS = new HashMap<>();
    // Players who just divorced and are awaiting their signature submission.
    private static final Set<UUID> PENDING_SIGNED_PAPERS = new HashSet<>();
    // Maps proposer UUID -> spouse UUID awaiting shared family surname choice.
    private static final Map<UUID, UUID> PENDING_SURNAME_CHOICE = new HashMap<>();
    // Maps responder UUID -> pending surname approval before finalizing marriage.
    private static final Map<UUID, PendingSurnameApproval> PENDING_SURNAME_APPROVAL = new HashMap<>();
    // Last partner-initial and surname maps sent to clients, used to avoid redundant syncs.
    private static final Map<UUID, String> LAST_SYNCED_INITIALS = new HashMap<>();
    private static final Map<UUID, String> LAST_SYNCED_SURNAMES = new HashMap<>();

    private McaCompat() {}

    public static boolean areMarried(ServerPlayer playerA, ServerPlayer playerB) {
        return PlayerSaveData.get(playerA).isMarriedTo(playerB.getUUID());
    }

    public static boolean areMarriedToEntity(ServerPlayer player, UUID targetUuid) {
        return PlayerSaveData.get(player).isMarriedTo(targetUuid);
    }

    public static boolean areCoupled(ServerPlayer playerA, UUID playerBUuid) {
        return areMarriedToEntity(playerA, playerBUuid)
                || BabyCooldownData.areDating(playerA.server, playerA.getUUID(), playerBUuid);
    }

    public static boolean isEntityMarried(ServerPlayer referencePlayer, UUID entityUuid) {
        return PlayerSaveData.get(referencePlayer.serverLevel(), entityUuid).isMarried();
    }

    public static void setDebugPlayerGender(ServerLevel level, UUID targetUuid, boolean female) {
        Gender gender = female ? Gender.FEMALE : Gender.MALE;
        PlayerSaveData saveData = PlayerSaveData.get(level, targetUuid);
        CompoundTag entityData = saveData.getEntityData();
        entityData.putInt("Gender", gender.getId());
        saveData.setEntityData(entityData);
        saveData.setEntityDataSet(true);
        saveData.setDirty();
    }

    public static boolean isSameGender(ServerPlayer playerA, UUID targetUuid) {
        Gender genderA = PlayerSaveData.get(playerA).getGender();
        Gender genderB = PlayerSaveData.get(playerA.serverLevel(), targetUuid).getGender();
        return genderA != Gender.UNASSIGNED && genderA == genderB;
    }

    public static boolean hasEngagementRing(ServerPlayer player) {
        return hasInventoryItem(player, stack -> stack.is(ItemsMCA.ENGAGEMENT_RING) || stack.is(ItemsMCA.ENGAGEMENT_RING_RG));
    }

    public static boolean hasWeddingRing(ServerPlayer player) {
        return hasInventoryItem(player, stack -> stack.is(ItemsMCA.WEDDING_RING) || stack.is(ItemsMCA.WEDDING_RING_RG));
    }

    public static boolean hasBouquet(ServerPlayer player) {
        return hasInventoryItem(player, stack -> stack.is(ItemsMCA.BOUQUET));
    }

    public static boolean hasDivorcePapers(ServerPlayer player) {
        return hasInventoryItem(player, stack -> stack.is(ItemsMCA.DIVORCE_PAPERS) && !isSignedDivorcePaper(stack));
    }

    public static boolean hasDiamond(ServerPlayer player) {
        return player.getInventory().countItem(Items.DIAMOND) > 0;
    }

    public static boolean isSignedDivorcePaper(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(ItemsMCA.DIVORCE_PAPERS)) {
            return false;
        }
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        return customData != null && customData.copyTag().contains(TAG_DIVORCE_SIGNATURE);
    }

    private static boolean hasInventoryItem(ServerPlayer player, Predicate<ItemStack> predicate) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && predicate.test(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty() && predicate.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static void handleDebugMannequinAction(
            ServerPlayer sender,
            Entity mannequin,
            PlayerInteractionPayload.Action action
    ) {
        String name = mannequin.getName().getString();
        FakePlayer fakeSpouse = FakePlayerFactory.get(
                sender.serverLevel(),
                new GameProfile(mannequin.getUUID(), name)
        );
        switch (action) {
            case MCA_DECLARE -> {
                if (PlayerSaveData.get(sender).isMarried() || BabyCooldownData.isDatingAnyone(sender.server, sender.getUUID())) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.already_has_partner")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (!hasBouquet(sender)) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_bouquet")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                completeDeclare(sender, fakeSpouse);
            }
            case MCA_ENGAGE -> {
                if (!BabyCooldownData.areDating(sender.server, sender.getUUID(), fakeSpouse.getUUID())) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_dating")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (PlayerSaveData.get(sender).isMarried() || BabyCooldownData.isEngagedAnyone(sender.server, sender.getUUID())) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.already_engaged")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (BabyCooldownData.getRelationshipPoints(sender.server, sender.getUUID(), fakeSpouse.getUUID()) < BabyCooldownData.THRESHOLD_ENGAGE) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_bond_engage", BabyCooldownData.THRESHOLD_ENGAGE)
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (!hasEngagementRing(sender)) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_engagement_ring")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                completeEngage(sender, fakeSpouse);
            }
            case MCA_MARRY -> {
                if (!BabyCooldownData.areEngaged(sender.server, sender.getUUID(), fakeSpouse.getUUID())) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_engaged")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (BabyCooldownData.getRelationshipPoints(sender.server, sender.getUUID(), fakeSpouse.getUUID()) < BabyCooldownData.THRESHOLD_MARRY) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_bond_marry", BabyCooldownData.THRESHOLD_MARRY)
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (!hasWeddingRing(sender)) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_wedding_ring")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                completeMarriage(sender, fakeSpouse);
            }
            case MCA_PROCREATE -> completeDebugProcreation(sender, fakeSpouse, false, null);
            case MCA_ADOPT_GIRL -> completeDebugProcreation(sender, fakeSpouse, true, Gender.FEMALE);
            case MCA_ADOPT_BOY -> completeDebugProcreation(sender, fakeSpouse, true, Gender.MALE);
            case MCA_KISS -> performKiss(sender, fakeSpouse, mannequin);
            case MCA_GIFT_DIAMOND -> performDiamondGift(sender, fakeSpouse, mannequin);
            case MCA_BREAK_UP -> performBreakUp(sender, fakeSpouse);
            case MCA_DEBUG_ADD_POINTS -> addCouplePoints(sender, mannequin.getUUID(), 10);
            case MCA_DEBUG_SUB_POINTS -> addCouplePoints(sender, mannequin.getUUID(), -10);
            case MCA_DIVORCE -> {
                if (!areMarriedToEntity(sender, mannequin.getUUID())) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target", mannequin.getDisplayName())
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                if (!hasDivorcePapers(sender)) {
                    sender.sendSystemMessage(
                            Component.translatable("message.mcaromanticinteraction.mca.need_divorce_papers")
                                    .withStyle(ChatFormatting.RED));
                    return;
                }
                int debugDemand = 5;
                int expiresAt = sender.server.getTickCount() + DIVORCE_PAYMENT_TIMEOUT_TICKS;
                PENDING_DIVORCE_PAYMENTS.put(
                        sender.getUUID(),
                        new PendingDivorcePayment(sender.getUUID(), mannequin.getUUID(), debugDemand, expiresAt)
                );
                PacketDistributor.sendToPlayer(
                        sender,
                        new DivorcePaymentPayload(mannequin.getUUID(), name, debugDemand, DIVORCE_PAYMENT_TIMEOUT_SECONDS)
                );
                playPrivateSound(sender, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.0f);
            }
        }
    }

    private static void completeDebugProcreation(
            ServerPlayer sender,
            FakePlayer fakeSpouse,
            boolean adopt,
            Gender chosenGender
    ) {
        if (!areMarriedToEntity(sender, fakeSpouse.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target", fakeSpouse.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (isOnBabyCooldown(sender, null)) {
            return;
        }
        boolean senderIsFemale = PlayerSaveData.get(sender).getGender() == Gender.FEMALE;
        ServerPlayer mother = senderIsFemale ? sender : fakeSpouse;
        ServerPlayer father = senderIsFemale ? fakeSpouse : sender;
        String fakeLabel = fakeSpouse.getName().getString();
        String motherLabel = senderIsFemale ? formatParentLabel(sender) : fakeLabel;
        String fatherLabel = senderIsFemale ? fakeLabel : formatParentLabel(sender);

        ItemStack baby = createBabyItem(sender, sender, chosenGender, sender.getRandom().nextLong());
        baby.set(
                DataComponentsMCA.BABY_PARENTS,
                new BabyParentsComponent(mother.getUUID(), father.getUUID(), motherLabel, fatherLabel)
        );
        if (!sender.addItem(baby)) {
            sender.drop(baby, false);
        }
        BabyCooldownData.setCooldown(sender.server, sender.getUUID());
        addCouplePoints(sender, fakeSpouse.getUUID(), BabyCooldownData.POINTS_BABY);
        CelebrationManager.startBabyHearts(sender, sender);
        playWorldSound(sender, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.1f);
        playWorldSound(sender, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.3f);
        String msgKey = adopt
                ? "message.mcaromanticinteraction.mca.adopt_success"
                : "message.mcaromanticinteraction.mca.procreate_success";
        sender.sendSystemMessage(
                Component.translatable(
                        msgKey,
                        Component.literal(motherLabel),
                        Component.literal(fatherLabel)
                ).withStyle(ChatFormatting.GREEN));
    }

    public static void sendDeclareRequest(ServerPlayer sender, ServerPlayer target) {
        if (PlayerSaveData.get(sender).isMarried() || BabyCooldownData.isDatingAnyone(sender.server, sender.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.already_has_partner")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (PlayerSaveData.get(target).isMarried() || BabyCooldownData.isDatingAnyone(sender.server, target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.target_already_has_partner", target.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasBouquet(sender)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_bouquet")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        dispatchPendingRequest(sender, target, RequestType.DECLARE, "message.mcaromanticinteraction.mca.declare_sent");
    }

    public static void sendEngageRequest(ServerPlayer sender, ServerPlayer target) {
        if (!BabyCooldownData.areDating(sender.server, sender.getUUID(), target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_dating")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (PlayerSaveData.get(sender).isMarried()
                || PlayerSaveData.get(target).isMarried()
                || BabyCooldownData.isEngagedAnyone(sender.server, sender.getUUID())
                || BabyCooldownData.isEngagedAnyone(sender.server, target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.already_engaged")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (BabyCooldownData.getRelationshipPoints(sender.server, sender.getUUID(), target.getUUID()) < BabyCooldownData.THRESHOLD_ENGAGE) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_bond_engage", BabyCooldownData.THRESHOLD_ENGAGE)
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasEngagementRing(sender) || !hasEngagementRing(target)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_engagement_ring")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        dispatchPendingRequest(sender, target, RequestType.ENGAGE, "message.mcaromanticinteraction.mca.engage_sent");
    }

    public static void sendMarriageRequest(ServerPlayer sender, ServerPlayer target) {
        if (!Config.getInstance().allowPlayerMarriage) {
            sender.sendSystemMessage(
                    Component.translatable("notify.playerMarriage.disabled")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!BabyCooldownData.areEngaged(sender.server, sender.getUUID(), target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_engaged")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (BabyCooldownData.getRelationshipPoints(sender.server, sender.getUUID(), target.getUUID()) < BabyCooldownData.THRESHOLD_MARRY) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_bond_marry", BabyCooldownData.THRESHOLD_MARRY)
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (PlayerSaveData.get(sender).isMarried()) {
            sender.sendSystemMessage(
                    Component.translatable("server.alreadyMarried")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (PlayerSaveData.get(target).isMarried()) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.target_already_married", target.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasWeddingRing(sender) || !hasWeddingRing(target)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_wedding_ring")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        dispatchPendingRequest(sender, target, RequestType.MARRIAGE, "message.mcaromanticinteraction.mca.proposal_sent");
    }

    public static void sendProcreateRequest(ServerPlayer sender, ServerPlayer target) {
        if (resolveParents(sender, target, true) == null) {
            return;
        }
        if (isOnBabyCooldown(sender, target)) {
            return;
        }

        dispatchPendingRequest(sender, target, RequestType.PROCREATE, "message.mcaromanticinteraction.mca.procreate_sent");
    }

    public static void sendAdoptRequest(ServerPlayer sender, ServerPlayer target, boolean female) {
        if (!PlayerSaveData.get(sender).isMarriedTo(target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target", target.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!isSameGender(sender, target.getUUID())) {
            return;
        }
        if (isOnBabyCooldown(sender, target)) {
            return;
        }

        dispatchPendingRequest(
                sender,
                target,
                female ? RequestType.ADOPT_GIRL : RequestType.ADOPT_BOY,
                "message.mcaromanticinteraction.mca.adopt_sent"
        );
    }

    public static void performDiamondGift(ServerPlayer sender, ServerPlayer target) {
        performDiamondGift(sender, target, target);
    }

    private static void performDiamondGift(ServerPlayer sender, ServerPlayer target, Entity visualTarget) {
        if (!areCoupled(sender, target.getUUID())) {
            return;
        }
        if (!hasDiamond(sender)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_diamond")
                            .withStyle(ChatFormatting.RED));
            return;
        }

        ContainerHelper.clearOrCountMatchingItems(sender.getInventory(), stack -> stack.is(Items.DIAMOND), 1, false);
        sender.inventoryMenu.broadcastChanges();

        if (!(target instanceof FakePlayer)) {
            ItemStack gift = new ItemStack(Items.DIAMOND, 1);
            if (!target.addItem(gift)) {
                target.drop(gift, false);
            }
            target.inventoryMenu.broadcastChanges();
        }

        int before = BabyCooldownData.getRelationshipPoints(sender.server, sender.getUUID(), target.getUUID());
        int after = addCouplePoints(sender, target.getUUID(), BabyCooldownData.POINTS_GIFT_DIAMOND);
        int gained = Math.max(0, after - before);

        if (visualTarget != null) {
            spawnKissHearts(visualTarget);
        }
        playWorldSound(sender, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.3f);
        playWorldSound(sender, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);

        String targetLabel = target instanceof FakePlayer
                ? visualTarget.getName().getString()
                : getResolvedName(target);
        sendMessageIfReal(
                sender,
                Component.translatable("message.mcaromanticinteraction.mca.gift_diamond_sender", targetLabel, gained)
                        .withStyle(ChatFormatting.AQUA)
        );
        sendMessageIfReal(
                target,
                Component.translatable("message.mcaromanticinteraction.mca.gift_diamond_target", sender.getDisplayName(), gained)
                        .withStyle(ChatFormatting.AQUA)
        );
    }

    public static void performBreakUp(ServerPlayer sender, ServerPlayer target) {
        if (PlayerSaveData.get(sender).isMarriedTo(target.getUUID())) {
            return;
        }
        boolean dating = BabyCooldownData.areDating(sender.server, sender.getUUID(), target.getUUID());
        boolean engaged = BabyCooldownData.areEngaged(sender.server, sender.getUUID(), target.getUUID());
        if (!dating && !engaged) {
            return;
        }

        PENDING_REQUESTS.remove(sender.getUUID());
        PENDING_REQUESTS.remove(target.getUUID());
        PENDING_SURNAME_CHOICE.remove(sender.getUUID());
        PENDING_SURNAME_CHOICE.remove(target.getUUID());
        PENDING_SURNAME_APPROVAL.remove(sender.getUUID());
        PENDING_SURNAME_APPROVAL.remove(target.getUUID());

        BabyCooldownData.clearDating(sender.server, sender.getUUID(), target.getUUID());
        BabyCooldownData.clearRelationshipPoints(sender.server, sender.getUUID(), target.getUUID());

        String targetLabel = target instanceof FakePlayer
                ? target.getName().getString()
                : getResolvedName(target);
        sendMessageIfReal(
                sender,
                Component.translatable("message.mcaromanticinteraction.mca.break_up_sender", targetLabel)
                        .withStyle(ChatFormatting.RED)
        );
        sendMessageIfReal(
                target,
                Component.translatable("message.mcaromanticinteraction.mca.break_up_target", sender.getDisplayName())
                        .withStyle(ChatFormatting.RED)
        );
        playPrivateSound(sender, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
        playPrivateSound(target, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
    }

    public static void performKiss(ServerPlayer sender, ServerPlayer target) {
        performKiss(sender, target, target);
    }

    private static void performKiss(ServerPlayer sender, ServerPlayer spouse, Entity visualTarget) {
        boolean married = PlayerSaveData.get(sender).isMarriedTo(spouse.getUUID());
        boolean dating = BabyCooldownData.areDating(sender.server, sender.getUUID(), spouse.getUUID());
        if (!married && !dating) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target", visualTarget.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        int remaining = BabyCooldownData.getKissRemainingSeconds(sender.server, sender.getUUID());
        if (remaining > 0) {
            sender.sendSystemMessage(
                    Component.translatable(
                            "message.mcaromanticinteraction.mca.kiss_cooldown",
                            BabyCooldownData.formatDuration(remaining)
                    ).withStyle(ChatFormatting.RED));
            return;
        }

        BabyCooldownData.setKissCooldown(sender.server, sender.getUUID());
        addCouplePoints(sender, spouse.getUUID(), BabyCooldownData.POINTS_KISS);
        sender.heal(4.0F);
        if (!(spouse instanceof FakePlayer)) {
            spouse.heal(4.0F);
        }

        spawnKissHearts(sender);
        if (visualTarget != null && visualTarget != sender) {
            spawnKissHearts(visualTarget);
        }
        playWorldSound(sender, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.35f);
        playWorldSound(sender, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.25f);

        Component msg = Component.translatable(
                "message.mcaromanticinteraction.mca.kiss_success",
                getResolvedName(sender),
                spouse instanceof FakePlayer ? visualTarget.getName().getString() : getResolvedName(spouse)
        ).withStyle(ChatFormatting.LIGHT_PURPLE);
        sendMessageIfReal(sender, msg);
        sendMessageIfReal(spouse, msg);
    }

    private static void spawnKissHearts(Entity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(
                ParticleTypes.HEART,
                target.getX(),
                target.getY() + target.getBbHeight() + 0.65,
                target.getZ(),
                4,
                0.22,
                0.10,
                0.22,
                0.02
        );
    }

    public static void sendDivorceRequest(ServerPlayer sender, ServerPlayer target) {
        if (!PlayerSaveData.get(sender).isMarriedTo(target.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target", target.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasDivorcePapers(sender) || !hasDivorcePapers(target)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.need_divorce_papers")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (PENDING_DIVORCE_OFFERS.containsKey(target.getUUID())
                || PENDING_DIVORCE_PAYMENTS.containsKey(sender.getUUID())) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_pending", target.getDisplayName())
                            .withStyle(ChatFormatting.YELLOW));
            return;
        }

        PENDING_DIVORCE_OFFERS.put(target.getUUID(), new PendingDivorceOffer(sender.getUUID(), target.getUUID()));
        PacketDistributor.sendToPlayer(target, new DivorceOfferPayload(sender.getUUID(), getResolvedName(sender)));

        sender.sendSystemMessage(
                Component.translatable("message.mcaromanticinteraction.mca.divorce_offer_sent", target.getDisplayName())
                        .withStyle(ChatFormatting.YELLOW));
        playPrivateSound(sender, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.1f);
        playPrivateSound(target, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.0f);
    }

    public static void handleDivorceOfferResponse(
            ServerPlayer responder,
            UUID requesterUuid,
            boolean accepted,
            int diamondAmount
    ) {
        PendingDivorceOffer offer = PENDING_DIVORCE_OFFERS.get(responder.getUUID());
        if (offer == null || !offer.requesterUuid().equals(requesterUuid)) {
            return;
        }
        PENDING_DIVORCE_OFFERS.remove(responder.getUUID());

        MinecraftServer server = responder.server;
        ServerPlayer requester = server.getPlayerList().getPlayer(requesterUuid);
        if (!accepted || requester == null) {
            responder.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_declined_self")
                            .withStyle(ChatFormatting.GRAY));
            playPrivateSound(responder, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            if (requester != null) {
                requester.sendSystemMessage(
                        Component.translatable("message.mcaromanticinteraction.mca.divorce_declined_other", responder.getDisplayName())
                                .withStyle(ChatFormatting.RED));
                playPrivateSound(requester, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            }
            return;
        }

        if (!PlayerSaveData.get(responder).isMarriedTo(requester.getUUID())) {
            return;
        }

        int clampedDiamonds = Mth.clamp(diamondAmount, 0, MAX_DIVORCE_DIAMONDS);
        if (clampedDiamonds == 0) {
            completeDivorce(requester, responder, 0);
            return;
        }

        int expiresAt = server.getTickCount() + DIVORCE_PAYMENT_TIMEOUT_TICKS;
        PENDING_DIVORCE_PAYMENTS.put(
                requester.getUUID(),
                new PendingDivorcePayment(requester.getUUID(), responder.getUUID(), clampedDiamonds, expiresAt)
        );
        PacketDistributor.sendToPlayer(
                requester,
                new DivorcePaymentPayload(
                        responder.getUUID(),
                        getResolvedName(responder),
                        clampedDiamonds,
                        DIVORCE_PAYMENT_TIMEOUT_SECONDS
                )
        );
        responder.sendSystemMessage(
                Component.translatable(
                        "message.mcaromanticinteraction.mca.divorce_demand_sent",
                        requester.getDisplayName(),
                        clampedDiamonds
                ).withStyle(ChatFormatting.AQUA));
        playPrivateSound(responder, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.1f);
        playPrivateSound(requester, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.0f);
    }

    public static void handleDivorcePaymentResponse(ServerPlayer payer, UUID spouseUuid, boolean accepted) {
        PendingDivorcePayment payment = PENDING_DIVORCE_PAYMENTS.get(payer.getUUID());
        if (payment == null || !payment.receiverUuid().equals(spouseUuid)) {
            return;
        }
        PENDING_DIVORCE_PAYMENTS.remove(payer.getUUID());

        MinecraftServer server = payer.server;
        ServerPlayer spouse = server.getPlayerList().getPlayer(spouseUuid);
        if (spouse == null) {
            Entity debugEntity = payer.serverLevel().getEntity(spouseUuid);
            if (InteractionTest.isDebugPlayer(debugEntity)) {
                spouse = FakePlayerFactory.get(
                        payer.serverLevel(),
                        new GameProfile(debugEntity.getUUID(), debugEntity.getName().getString())
                );
            }
        }
        if (server.getTickCount() > payment.expiresAtTick()) {
            payer.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_expired")
                            .withStyle(ChatFormatting.GRAY));
            playPrivateSound(payer, SoundEvents.VILLAGER_NO, 0.6f, 0.9f);
            return;
        }

        if (!accepted || spouse == null) {
            payer.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_cancelled_self")
                            .withStyle(ChatFormatting.GRAY));
            playPrivateSound(payer, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            if (spouse != null) {
                spouse.sendSystemMessage(
                        Component.translatable("message.mcaromanticinteraction.mca.divorce_cancelled_other", payer.getDisplayName())
                                .withStyle(ChatFormatting.RED));
                playPrivateSound(spouse, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            }
            return;
        }

        if (!PlayerSaveData.get(payer).isMarriedTo(spouse.getUUID())) {
            return;
        }

        int required = payment.diamondAmount();
        if (payer.getInventory().countItem(Items.DIAMOND) < required) {
            payer.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_not_enough_diamonds", required)
                            .withStyle(ChatFormatting.RED));
            spouse.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_other_not_enough", payer.getDisplayName(), required)
                            .withStyle(ChatFormatting.RED));
            playPrivateSound(payer, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
            playPrivateSound(spouse, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
            return;
        }

        ContainerHelper.clearOrCountMatchingItems(payer.getInventory(), stack -> stack.is(Items.DIAMOND), required, false);
        if (!(spouse instanceof FakePlayer)) {
            ItemStack reward = new ItemStack(Items.DIAMOND, required);
            if (!spouse.addItem(reward)) {
                spouse.drop(reward, false);
            }
        }

        completeDivorce(payer, spouse, required);
    }

    private static void completeDivorce(ServerPlayer initiator, ServerPlayer spouse, int paidDiamonds) {
        if (!hasDivorcePapers(initiator) || (!(spouse instanceof FakePlayer) && !hasDivorcePapers(spouse))) {
            Component paperMsg = Component.translatable("message.mcaromanticinteraction.mca.need_divorce_papers")
                    .withStyle(ChatFormatting.RED);
            sendMessageIfReal(initiator, paperMsg);
            sendMessageIfReal(spouse, paperMsg);
            return;
        }

        PENDING_REQUESTS.remove(initiator.getUUID());
        PENDING_REQUESTS.remove(spouse.getUUID());
        PENDING_DIVORCE_OFFERS.remove(initiator.getUUID());
        PENDING_DIVORCE_OFFERS.remove(spouse.getUUID());
        PENDING_DIVORCE_PAYMENTS.remove(initiator.getUUID());
        PENDING_DIVORCE_PAYMENTS.remove(spouse.getUUID());

        PlayerSaveData.get(initiator).endRelationShip(RelationshipState.SINGLE);
        PlayerSaveData.get(spouse).endRelationShip(RelationshipState.SINGLE);
        BabyCooldownData.clearDating(initiator.server, initiator.getUUID(), spouse.getUUID());
        BabyCooldownData.clearRelationshipPoints(initiator.server, initiator.getUUID(), spouse.getUUID());
        BabyCooldownData.clearCoupleSurname(initiator.server, initiator.getUUID(), spouse.getUUID());
        PENDING_SURNAME_CHOICE.remove(initiator.getUUID());
        PENDING_SURNAME_CHOICE.remove(spouse.getUUID());
        syncPartnerTagsIfNeeded(initiator.server, true);

        if (paidDiamonds > 0) {
            sendMessageIfReal(initiator,
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_paid_sender", spouse.getDisplayName(), paidDiamonds)
                            .withStyle(ChatFormatting.RED));
            sendMessageIfReal(spouse,
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_paid_target", initiator.getDisplayName(), paidDiamonds)
                            .withStyle(ChatFormatting.AQUA));
            playPrivateSound(initiator, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
            playPrivateSound(spouse, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.1f);
        } else {
            sendMessageIfReal(initiator,
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_sender", spouse.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            sendMessageIfReal(spouse,
                    Component.translatable("message.mcaromanticinteraction.mca.divorce_target", initiator.getDisplayName())
                            .withStyle(ChatFormatting.RED));
            playPrivateSound(initiator, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
            playPrivateSound(spouse, SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
        }

        PENDING_SIGNED_PAPERS.add(initiator.getUUID());
        PacketDistributor.sendToPlayer(initiator, new DivorceSignaturePayload(getResolvedName(spouse)));
        if (!(spouse instanceof FakePlayer)) {
            PENDING_SIGNED_PAPERS.add(spouse.getUUID());
            PacketDistributor.sendToPlayer(spouse, new DivorceSignaturePayload(getResolvedName(initiator)));
        }
    }

    public static void applyDivorceSignature(ServerPlayer player, String spouseName, byte[] compressedSignature) {
        if (!PENDING_SIGNED_PAPERS.remove(player.getUUID())) {
            return;
        }
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ItemsMCA.DIVORCE_PAPERS) && !isSignedDivorcePaper(stack)) {
                ItemStack signedPaper;
                if (stack.getCount() == 1) {
                    signedPaper = stack;
                } else {
                    stack.shrink(1);
                    signedPaper = new ItemStack(ItemsMCA.DIVORCE_PAPERS, 1);
                }

                signedPaper.set(
                        DataComponents.CUSTOM_NAME,
                        Component.translatable("item.mcaromanticinteraction.signed_divorce_papers")
                                .withStyle(style -> style.withItalic(false))
                );
                CompoundTag tag = new CompoundTag();
                CustomData existing = signedPaper.get(DataComponents.CUSTOM_DATA);
                if (existing != null) {
                    tag = existing.copyTag();
                }
                tag.putByteArray(TAG_DIVORCE_SIGNATURE, compressedSignature);
                tag.putString(TAG_DIVORCE_SPOUSE, spouseName);
                signedPaper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                if (signedPaper != stack && !player.addItem(signedPaper)) {
                    player.drop(signedPaper, false);
                }
                player.inventoryMenu.broadcastChanges();
                return;
            }
        }
    }

    private static void dispatchPendingRequest(
            ServerPlayer sender,
            ServerPlayer target,
            RequestType type,
            String sentTranslationKey
    ) {
        int currentTick = sender.server.getTickCount();
        PendingRequest existing = PENDING_REQUESTS.get(target.getUUID());
        if (existing != null && currentTick <= existing.expiresAtTick()) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_pending", target.getDisplayName())
                            .withStyle(ChatFormatting.YELLOW));
            return;
        }

        PENDING_REQUESTS.put(
                target.getUUID(),
                new PendingRequest(sender.getUUID(), target.getUUID(), type, currentTick + REQUEST_TIMEOUT_TICKS)
        );
        PacketDistributor.sendToPlayer(
                target,
                new PartnerRequestPayload(sender.getUUID(), getResolvedName(sender), type, REQUEST_TIMEOUT_SECONDS)
        );
        sender.sendSystemMessage(
                Component.translatable(sentTranslationKey, target.getDisplayName())
                        .withStyle(ChatFormatting.GREEN));
        playPrivateSound(sender, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.1f);
        playPrivateSound(target, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.2f);
    }

    public static void handleRequestResponse(
            ServerPlayer responder,
            UUID requesterUuid,
            RequestType type,
            boolean accepted
    ) {
        PendingRequest request = PENDING_REQUESTS.get(responder.getUUID());
        if (request == null || !request.requesterUuid().equals(requesterUuid) || request.type() != type) {
            return;
        }
        PENDING_REQUESTS.remove(responder.getUUID());

        MinecraftServer server = responder.server;
        ServerPlayer requester = server.getPlayerList().getPlayer(requesterUuid);
        if (server.getTickCount() > request.expiresAtTick()) {
            responder.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_expired")
                            .withStyle(ChatFormatting.GRAY));
            return;
        }

        if (!accepted) {
            responder.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_declined_self")
                            .withStyle(ChatFormatting.GRAY));
            playPrivateSound(responder, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            if (requester != null) {
                requester.sendSystemMessage(
                        Component.translatable("message.mcaromanticinteraction.mca.request_declined_other", responder.getDisplayName())
                                .withStyle(ChatFormatting.RED));
                playPrivateSound(requester, SoundEvents.VILLAGER_NO, 0.6f, 1.0f);
            }
            return;
        }

        if (requester == null) {
            responder.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.request_expired")
                            .withStyle(ChatFormatting.GRAY));
            return;
        }

        switch (type) {
            case DECLARE -> completeDeclare(requester, responder);
            case ENGAGE -> completeEngage(requester, responder);
            case MARRIAGE -> completeMarriage(requester, responder);
            case PROCREATE -> completeProcreation(requester, responder);
            case ADOPT_GIRL -> completeAdoption(requester, responder, Gender.FEMALE);
            case ADOPT_BOY -> completeAdoption(requester, responder, Gender.MALE);
        }
    }

    private static void completeDeclare(ServerPlayer requester, ServerPlayer responder) {
        if (PlayerSaveData.get(requester).isMarried()
                || PlayerSaveData.get(responder).isMarried()
                || BabyCooldownData.isDatingAnyone(requester.server, requester.getUUID())
                || BabyCooldownData.isDatingAnyone(requester.server, responder.getUUID())) {
            sendMessageIfReal(
                    responder,
                    Component.translatable("message.mcaromanticinteraction.mca.already_has_partner")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (!hasBouquet(requester)) {
            sendMessageIfReal(
                    requester,
                    Component.translatable("message.mcaromanticinteraction.mca.need_bouquet")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }

        BabyCooldownData.setDating(requester.server, requester.getUUID(), responder.getUUID());
        transferBouquet(requester, responder);
        Component msg = Component.translatable(
                "message.mcaromanticinteraction.mca.declare_success",
                requester.getDisplayName(),
                responder.getDisplayName()
        ).withStyle(ChatFormatting.LIGHT_PURPLE);
        sendMessageIfReal(requester, msg);
        sendMessageIfReal(responder, msg);

        CelebrationManager.startBabyHearts(requester, responder);
        playWorldSound(requester, SoundEvents.ARROW_HIT_PLAYER, 0.9f, 1.0f);
    }

    private static void transferBouquet(ServerPlayer requester, ServerPlayer responder) {
        int size = requester.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = requester.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(ItemsMCA.BOUQUET)) {
                ItemStack gift = stack.copyWithCount(1);
                stack.shrink(1);
                requester.inventoryMenu.broadcastChanges();
                if (!(responder instanceof FakePlayer)) {
                    if (!responder.addItem(gift)) {
                        responder.drop(gift, false);
                    }
                    responder.inventoryMenu.broadcastChanges();
                }
                return;
            }
        }
    }

    private static void completeEngage(ServerPlayer requester, ServerPlayer responder) {
        if (!BabyCooldownData.areDating(requester.server, requester.getUUID(), responder.getUUID())) {
            sendMessageIfReal(
                    requester,
                    Component.translatable("message.mcaromanticinteraction.mca.need_dating")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (PlayerSaveData.get(requester).isMarried()
                || PlayerSaveData.get(responder).isMarried()
                || BabyCooldownData.isEngagedAnyone(requester.server, requester.getUUID())
                || BabyCooldownData.isEngagedAnyone(requester.server, responder.getUUID())) {
            sendMessageIfReal(
                    responder,
                    Component.translatable("message.mcaromanticinteraction.mca.already_engaged")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (BabyCooldownData.getRelationshipPoints(requester.server, requester.getUUID(), responder.getUUID()) < BabyCooldownData.THRESHOLD_ENGAGE) {
            sendMessageIfReal(
                    requester,
                    Component.translatable("message.mcaromanticinteraction.mca.need_bond_engage", BabyCooldownData.THRESHOLD_ENGAGE)
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (!hasEngagementRing(requester) || (!(responder instanceof FakePlayer) && !hasEngagementRing(responder))) {
            Component ringMsg = Component.translatable("message.mcaromanticinteraction.mca.need_engagement_ring")
                    .withStyle(ChatFormatting.RED);
            sendMessageIfReal(requester, ringMsg);
            sendMessageIfReal(responder, ringMsg);
            return;
        }

        BabyCooldownData.setEngaged(requester.server, requester.getUUID(), responder.getUUID());
        BabyCooldownData.clearRelationshipPoints(requester.server, requester.getUUID(), responder.getUUID());
        Component msg = Component.translatable(
                "message.mcaromanticinteraction.mca.engage_success",
                requester.getDisplayName(),
                responder.getDisplayName()
        ).withStyle(ChatFormatting.LIGHT_PURPLE);
        sendMessageIfReal(requester, msg);
        sendMessageIfReal(responder, msg);

        CelebrationManager.startBabyHearts(requester, responder);
        playWorldSound(requester, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.15f);
        playWorldSound(requester, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
    }

    private static void completeMarriage(ServerPlayer proposer, ServerPlayer responder) {
        if (!BabyCooldownData.areEngaged(proposer.server, proposer.getUUID(), responder.getUUID())) {
            sendMessageIfReal(
                    proposer,
                    Component.translatable("message.mcaromanticinteraction.mca.need_engaged")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (BabyCooldownData.getRelationshipPoints(proposer.server, proposer.getUUID(), responder.getUUID()) < BabyCooldownData.THRESHOLD_MARRY) {
            sendMessageIfReal(
                    proposer,
                    Component.translatable("message.mcaromanticinteraction.mca.need_bond_marry", BabyCooldownData.THRESHOLD_MARRY)
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (PlayerSaveData.get(proposer).isMarried() || PlayerSaveData.get(responder).isMarried()) {
            responder.sendSystemMessage(
                    Component.translatable("server.alreadyMarried")
                            .withStyle(ChatFormatting.RED));
            return;
        }
        if (!hasWeddingRing(proposer) || (!(responder instanceof FakePlayer) && !hasWeddingRing(responder))) {
            Component ringMsg = Component.translatable("message.mcaromanticinteraction.mca.need_wedding_ring")
                    .withStyle(ChatFormatting.RED);
            sendMessageIfReal(proposer, ringMsg);
            sendMessageIfReal(responder, ringMsg);
            return;
        }

        PENDING_SURNAME_CHOICE.put(proposer.getUUID(), responder.getUUID());
        PacketDistributor.sendToPlayer(
                proposer,
                new MarriageSurnamePromptPayload(responder.getUUID(), getResolvedName(responder))
        );
        sendMessageIfReal(
                responder,
                Component.translatable("message.mcaromanticinteraction.mca.surname_choosing", proposer.getDisplayName())
                        .withStyle(ChatFormatting.YELLOW)
        );
    }

    public static void applyMarriageSurname(ServerPlayer sender, UUID spouseUuid, String rawSurname) {
        UUID expectedSpouse = PENDING_SURNAME_CHOICE.remove(sender.getUUID());
        if (expectedSpouse == null || !expectedSpouse.equals(spouseUuid)) {
            return;
        }
        String sanitized = rawSurname == null ? "" : rawSurname.trim().replaceAll("\\s+", " ");
        if (sanitized.isEmpty()) {
            return;
        }
        if (sanitized.length() > 20) {
            sanitized = sanitized.substring(0, 20);
        }

        ServerPlayer spouse = sender.server.getPlayerList().getPlayer(spouseUuid);
        if (spouse == null) {
            Entity debugEntity = sender.serverLevel().getEntity(spouseUuid);
            if (InteractionTest.isDebugPlayer(debugEntity)) {
                spouse = FakePlayerFactory.get(
                        sender.serverLevel(),
                        new GameProfile(debugEntity.getUUID(), debugEntity.getName().getString())
                );
            }
        }
        if (spouse == null) {
            return;
        }
        if (spouse instanceof FakePlayer) {
            finalizeMarriage(sender, spouse, sanitized);
            return;
        }

        PENDING_SURNAME_APPROVAL.put(
                spouse.getUUID(),
                new PendingSurnameApproval(sender.getUUID(), spouse.getUUID(), sanitized)
        );
        PacketDistributor.sendToPlayer(
                spouse,
                new MarriageSurnameConfirmPayload(sender.getUUID(), getResolvedName(sender), sanitized)
        );
        sendMessageIfReal(
                sender,
                Component.translatable("message.mcaromanticinteraction.mca.surname_waiting", spouse.getDisplayName(), sanitized)
                        .withStyle(ChatFormatting.YELLOW)
        );
    }

    public static void handleMarriageSurnameConfirmResponse(ServerPlayer responder, UUID proposerUuid, boolean accepted) {
        PendingSurnameApproval pending = PENDING_SURNAME_APPROVAL.remove(responder.getUUID());
        if (pending == null || !pending.proposerUuid().equals(proposerUuid)) {
            return;
        }
        ServerPlayer proposer = responder.server.getPlayerList().getPlayer(proposerUuid);
        if (!accepted) {
            sendMessageIfReal(
                    responder,
                    Component.translatable("message.mcaromanticinteraction.mca.surname_rejected_self")
                            .withStyle(ChatFormatting.GRAY)
            );
            playPrivateSound(responder, SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
            if (proposer != null) {
                sendMessageIfReal(
                        proposer,
                        Component.translatable("message.mcaromanticinteraction.mca.surname_rejected_other", responder.getDisplayName())
                                .withStyle(ChatFormatting.RED)
                );
                playPrivateSound(proposer, SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
            }
            return;
        }
        if (proposer == null) {
            sendMessageIfReal(
                    responder,
                    Component.translatable("message.mcaromanticinteraction.mca.request_expired")
                            .withStyle(ChatFormatting.GRAY)
            );
            return;
        }
        finalizeMarriage(proposer, responder, pending.surname());
    }

    private static void finalizeMarriage(ServerPlayer proposer, ServerPlayer responder, String surname) {
        if (!BabyCooldownData.areEngaged(proposer.server, proposer.getUUID(), responder.getUUID())) {
            sendMessageIfReal(
                    proposer,
                    Component.translatable("message.mcaromanticinteraction.mca.need_engaged")
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (BabyCooldownData.getRelationshipPoints(proposer.server, proposer.getUUID(), responder.getUUID()) < BabyCooldownData.THRESHOLD_MARRY) {
            sendMessageIfReal(
                    proposer,
                    Component.translatable("message.mcaromanticinteraction.mca.need_bond_marry", BabyCooldownData.THRESHOLD_MARRY)
                            .withStyle(ChatFormatting.RED)
            );
            return;
        }
        if (PlayerSaveData.get(proposer).isMarried() || PlayerSaveData.get(responder).isMarried()) {
            return;
        }
        if (!hasWeddingRing(proposer) || (!(responder instanceof FakePlayer) && !hasWeddingRing(responder))) {
            Component ringMsg = Component.translatable("message.mcaromanticinteraction.mca.need_wedding_ring")
                    .withStyle(ChatFormatting.RED);
            sendMessageIfReal(proposer, ringMsg);
            sendMessageIfReal(responder, ringMsg);
            return;
        }

        PlayerSaveData.get(responder).marry(proposer);
        PlayerSaveData.get(proposer).marry(responder);

        if (PlayerSaveData.get(responder).isMarriedTo(proposer.getUUID())) {
            BabyCooldownData.setCoupleSurname(proposer.server, proposer.getUUID(), responder.getUUID(), surname);
            String nameA = getResolvedName(proposer);
            String nameB = getResolvedName(responder);
            inscribeMarriageRing(proposer, nameA, nameB);
            if (!(responder instanceof FakePlayer)) {
                inscribeMarriageRing(responder, nameA, nameB);
            }

            Component marriedMsg = Component.translatable(
                    "message.mcaromanticinteraction.mca.married_success",
                    proposer.getDisplayName(),
                    responder.getDisplayName()
            ).withStyle(ChatFormatting.LIGHT_PURPLE);
            sendMessageIfReal(proposer, marriedMsg);
            sendMessageIfReal(responder, marriedMsg);

            Component surnameMsg = Component.translatable(
                    "message.mcaromanticinteraction.mca.surname_chosen",
                    proposer.getDisplayName(),
                    responder.getDisplayName(),
                    surname
            ).withStyle(ChatFormatting.GOLD);
            sendMessageIfReal(proposer, surnameMsg);
            sendMessageIfReal(responder, surnameMsg);

            CelebrationManager.startMarriageFireworks(proposer, responder);
            CelebrationManager.startMarriageMusic(proposer, responder);
            CelebrationManager.startBabyHearts(proposer, responder);
            BabyCooldownData.clearRelationshipPoints(proposer.server, proposer.getUUID(), responder.getUUID());
            playWorldSound(proposer, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
            syncPartnerTagsIfNeeded(proposer.server, true);
        }
    }

    private static String getPartnerDisplayName(ServerPlayer reference, UUID partnerUuid) {
        Entity entity = reference.serverLevel().getEntity(partnerUuid);
        return entity != null ? entity.getName().getString() : "Partner";
    }

    public static String getSurname(ServerPlayer player) {
        return BabyCooldownData.getSurname(player.server, player.getUUID());
    }

    private static void inscribeMarriageRing(ServerPlayer player, String nameA, String nameB) {
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && (stack.is(ItemsMCA.WEDDING_RING) || stack.is(ItemsMCA.WEDDING_RING_RG))) {
                ItemStack ring;
                if (stack.getCount() == 1) {
                    ring = stack;
                } else {
                    stack.shrink(1);
                    ring = new ItemStack(stack.getItem(), 1);
                }

                ring.set(
                        DataComponents.CUSTOM_NAME,
                        Component.translatable("item.mcaromanticinteraction.married_ring", nameA, nameB)
                                .withStyle(style -> style.withItalic(false))
                );
                CompoundTag tag = new CompoundTag();
                CustomData existing = ring.get(DataComponents.CUSTOM_DATA);
                if (existing != null) {
                    tag = existing.copyTag();
                }
                tag.putString(TAG_MARRIED_PARTNER_A, nameA);
                tag.putString(TAG_MARRIED_PARTNER_B, nameB);
                ring.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

                if (ring != stack && !player.addItem(ring)) {
                    player.drop(ring, false);
                }
                player.inventoryMenu.broadcastChanges();
                return;
            }
        }
    }

    private static void completeProcreation(ServerPlayer requester, ServerPlayer responder) {
        ServerPlayer[] parents = resolveParents(requester, responder, false);
        if (parents == null || isOnBabyCooldown(requester, responder)) {
            return;
        }
        deliverBaby(
                parents[0],
                parents[0],
                parents[1],
                null,
                "message.mcaromanticinteraction.mca.procreate_success"
        );
    }

    private static void completeAdoption(ServerPlayer requester, ServerPlayer responder, Gender chosenGender) {
        if (!PlayerSaveData.get(requester).isMarriedTo(responder.getUUID())
                || !isSameGender(requester, responder.getUUID())
                || isOnBabyCooldown(requester, responder)) {
            return;
        }
        deliverBaby(
                requester,
                requester,
                responder,
                chosenGender,
                "message.mcaromanticinteraction.mca.adopt_success"
        );
    }

    private static void deliverBaby(
            ServerPlayer receiver,
            ServerPlayer parentA,
            ServerPlayer parentB,
            Gender chosenGender,
            String successTranslationKey
    ) {
        FamilyTree tree = FamilyTree.get(receiver.serverLevel());
        ensureFamilyNodeName(tree.getOrCreate(parentA), parentA);
        ensureFamilyNodeName(tree.getOrCreate(parentB), parentB);
        ItemStack baby = createBabyItem(parentA, parentB, chosenGender, receiver.getRandom().nextLong());
        baby.set(
                DataComponentsMCA.BABY_PARENTS,
                new BabyParentsComponent(
                        parentA.getUUID(),
                        parentB.getUUID(),
                        formatParentLabel(parentA),
                        formatParentLabel(parentB)
                )
        );
        if (!receiver.addItem(baby)) {
            receiver.drop(baby, false);
        }
        BabyCooldownData.setCooldown(receiver.server, parentA.getUUID());
        if (!(parentB instanceof FakePlayer) && !parentB.getUUID().equals(parentA.getUUID())) {
            BabyCooldownData.setCooldown(receiver.server, parentB.getUUID());
        }
        addCouplePoints(parentA, parentB.getUUID(), BabyCooldownData.POINTS_BABY);
        CelebrationManager.startBabyHearts(parentA, parentB);
        playWorldSound(receiver, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.1f);
        playWorldSound(receiver, SoundEvents.PLAYER_LEVELUP, 0.6f, 1.3f);

        Component successMsg = Component.translatable(
                successTranslationKey,
                parentA.getDisplayName(),
                parentB.getDisplayName()
        ).withStyle(ChatFormatting.GREEN);
        parentA.sendSystemMessage(successMsg);
        parentB.sendSystemMessage(successMsg);
    }

    private static boolean isOnBabyCooldown(ServerPlayer actor, ServerPlayer partner) {
        int selfRemaining = BabyCooldownData.getRemainingSeconds(actor.server, actor.getUUID());
        int partnerRemaining = partner != null && !(partner instanceof FakePlayer)
                ? BabyCooldownData.getRemainingSeconds(actor.server, partner.getUUID())
                : 0;
        int remaining = Math.max(selfRemaining, partnerRemaining);
        if (remaining <= 0) {
            return false;
        }
        actor.sendSystemMessage(
                Component.translatable(
                        "message.mcaromanticinteraction.mca.baby_cooldown",
                        BabyCooldownData.formatDuration(remaining)
                ).withStyle(ChatFormatting.RED)
        );
        return true;
    }

    private static ItemStack createBabyItem(
            ServerPlayer parentA,
            ServerPlayer parentB,
            Gender chosenGender,
            long seed
    ) {
        if (chosenGender == null) {
            return BabyItem.createItem(parentA, parentB, seed);
        }
        ItemStack stack = (chosenGender.binary() == Gender.MALE ? ItemsMCA.BABY_BOY : ItemsMCA.BABY_GIRL).getDefaultInstance();
        VillagerLike<?> villagerA = VillagerLike.toVillager(parentA);
        VillagerLike<?> villagerB = VillagerLike.toVillager(parentB);
        VillagerEntityMCA child = VillagerFactory.newVillager(parentA.level())
                .withPosition(parentA.position())
                .withGender(chosenGender)
                .withAge(-AgeState.getMaxAge())
                .build();
        child.getGenetics().combine(villagerA.getGenetics(), villagerB.getGenetics(), seed);
        child.getTraits().inherit(villagerA.getTraits(), seed);
        child.getTraits().inherit(villagerB.getTraits(), seed);

        CompoundTag nbt = new CompoundTag();
        child.save(nbt);
        stack.set(DataComponentsMCA.BABY_NBT, CustomData.of(nbt));
        stack.set(DataComponentsMCA.BABY_AGE, 0);
        stack.set(
                DataComponentsMCA.BABY_PARENTS,
                new BabyParentsComponent(
                        parentA.getUUID(),
                        parentB.getUUID(),
                        parentA.getName().getString(),
                        parentB.getName().getString()
                )
        );
        FamilyTree tree = FamilyTree.get(parentA.serverLevel());
        ensureFamilyNodeName(tree.getOrCreate(parentA), parentA);
        ensureFamilyNodeName(tree.getOrCreate(parentB), parentB);
        return stack;
    }

    private static void ensureFamilyNodeName(net.conczin.mca.server.world.data.FamilyTreeNode node, ServerPlayer player) {
        if (node != null && isPlaceholderName(node.getName())) {
            node.setName(getResolvedName(player));
        }
    }

    /**
     * Returns {@code [mother, father]} when both are married to each other and form a FEMALE/MALE pair.
     */
    private static ServerPlayer[] resolveParents(ServerPlayer playerA, ServerPlayer playerB, boolean notifyA) {
        ServerPlayer feedbackTarget = notifyA ? playerA : playerB;
        if (!PlayerSaveData.get(playerA).isMarriedTo(playerB.getUUID())) {
            feedbackTarget.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.mca.not_married_to_target",
                                    (notifyA ? playerB : playerA).getDisplayName())
                            .withStyle(ChatFormatting.RED));
            return null;
        }

        Gender genderA = PlayerSaveData.get(playerA).getGender();
        Gender genderB = PlayerSaveData.get(playerB).getGender();
        if (genderA == Gender.FEMALE && genderB == Gender.MALE) {
            return new ServerPlayer[] { playerA, playerB };
        }
        if (genderB == Gender.FEMALE && genderA == Gender.MALE) {
            return new ServerPlayer[] { playerB, playerA };
        }

        feedbackTarget.sendSystemMessage(
                Component.translatable("message.mcaromanticinteraction.mca.need_male_female")
                        .withStyle(ChatFormatting.RED));
        return null;
    }

    public static String getPartnerInitial(ServerPlayer player) {
        PlayerSaveData data = PlayerSaveData.get(player);
        if (data.getRelationshipState() != RelationshipState.MARRIED_TO_PLAYER) {
            return "";
        }

        String surname = BabyCooldownData.getSurname(player.server, player.getUUID()).trim();
        if (!surname.isEmpty()) {
            return surname.substring(0, 1).toUpperCase(Locale.ROOT);
        }

        String partnerName = data.getPartnerUUID()
                .map(uuid -> player.server.getPlayerList().getPlayer(uuid))
                .map(ServerPlayer::getScoreboardName)
                .orElseGet(() -> data.getPartnerName().map(Component::getString).orElse(""));

        String trimmed = partnerName.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    public static String getResolvedName(ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return player.getName().getString();
        }
        PlayerSaveData data = PlayerSaveData.get(player);
        String chosenName = "";
        if (data.isEntityDataSet()) {
            chosenName = data.getEntityData().getString("villagerName").trim();
        }
        if (isPlaceholderName(chosenName)) {
            chosenName = data.getFamilyEntry().getName().trim();
        }
        String accountName = player.getGameProfile().getName().trim();
        if (isPlaceholderName(chosenName)) {
            chosenName = accountName;
        }
        if (isPlaceholderName(chosenName)) {
            chosenName = player.getScoreboardName();
        }
        return chosenName;
    }

    private static boolean isPlaceholderName(String name) {
        if (name == null) {
            return true;
        }
        String trimmed = name.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return trimmed.isEmpty()
                || "unknown".equals(lower)
                || "unknown username".equals(lower)
                || "unnamed adventurer".equals(lower)
                || lower.startsWith("unnamed");
    }

    private static String formatParentLabel(ServerPlayer player) {
        String chosenName = getResolvedName(player);
        String accountName = player.getGameProfile().getName().trim();
        if (accountName.isEmpty() || chosenName.equalsIgnoreCase(accountName)) {
            return chosenName;
        }
        return chosenName + " (" + accountName + ")";
    }

    public static void sendPartnerTagsTo(ServerPlayer player) {
        syncPartnerTagsIfNeeded(player.server, false);
        PacketDistributor.sendToPlayer(
                player,
                new PartnerTagsPayload(new HashMap<>(LAST_SYNCED_INITIALS), new HashMap<>(LAST_SYNCED_SURNAMES))
        );
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    public static void syncPartnerTagsIfNeeded(MinecraftServer server, boolean forceSendToAll) {
        Map<UUID, String> current = new HashMap<>();
        Map<UUID, String> currentSurnames = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String initial = getPartnerInitial(player);
            if (!initial.isEmpty()) {
                current.put(player.getUUID(), initial);
            }
            String surname = getSurname(player);
            if (!surname.isEmpty()) {
                currentSurnames.put(player.getUUID(), surname);
            }
        }

        if (!forceSendToAll && current.equals(LAST_SYNCED_INITIALS) && currentSurnames.equals(LAST_SYNCED_SURNAMES)) {
            return;
        }

        LAST_SYNCED_INITIALS.clear();
        LAST_SYNCED_INITIALS.putAll(current);
        LAST_SYNCED_SURNAMES.clear();
        LAST_SYNCED_SURNAMES.putAll(currentSurnames);
        PacketDistributor.sendToAllPlayers(new PartnerTagsPayload(current, currentSurnames));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.refreshDisplayName();
            player.refreshTabListName();
        }
    }

    private static final int PROXIMITY_HEARTS_INTERVAL_TICKS = 50; // 2.5 seconds
    private static final double PROXIMITY_HEARTS_DISTANCE_SQR = 16.0 * 16.0; // 16 blocks

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            syncPartnerTagsIfNeeded(server, false);
        }
        if (server.getTickCount() % PROXIMITY_HEARTS_INTERVAL_TICKS == 0) {
            spawnNearbyCoupleHearts(server);
        }

        int currentTick = server.getTickCount();
        if (!PENDING_REQUESTS.isEmpty()) {
            Iterator<Map.Entry<UUID, PendingRequest>> iterator = PENDING_REQUESTS.entrySet().iterator();
            while (iterator.hasNext()) {
                PendingRequest request = iterator.next().getValue();
                if (currentTick <= request.expiresAtTick()) {
                    continue;
                }
                iterator.remove();
                notifyExpired(server, request.requesterUuid(), request.targetUuid());
            }
        }

        if (!PENDING_DIVORCE_PAYMENTS.isEmpty()) {
            Iterator<Map.Entry<UUID, PendingDivorcePayment>> payIter = PENDING_DIVORCE_PAYMENTS.entrySet().iterator();
            while (payIter.hasNext()) {
                PendingDivorcePayment payment = payIter.next().getValue();
                if (currentTick <= payment.expiresAtTick()) {
                    continue;
                }
                payIter.remove();
                notifyExpired(server, payment.payerUuid(), payment.receiverUuid());
            }
        }
    }

    private static void notifyExpired(MinecraftServer server, UUID playerAUuid, UUID playerBUuid) {
        Component expiredMsg = Component.translatable("message.mcaromanticinteraction.mca.request_expired")
                .withStyle(ChatFormatting.GRAY);
        ServerPlayer playerA = server.getPlayerList().getPlayer(playerAUuid);
        ServerPlayer playerB = server.getPlayerList().getPlayer(playerBUuid);
        if (playerA != null) {
            playerA.sendSystemMessage(expiredMsg);
            playPrivateSound(playerA, SoundEvents.VILLAGER_NO, 0.6f, 0.9f);
        }
        if (playerB != null) {
            playerB.sendSystemMessage(expiredMsg);
            playPrivateSound(playerB, SoundEvents.VILLAGER_NO, 0.6f, 0.9f);
        }
    }

    private static void spawnNearbyCoupleHearts(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) {
                continue;
            }
            PlayerSaveData data = PlayerSaveData.get(player);
            if (data.getRelationshipState() != RelationshipState.MARRIED_TO_PLAYER) {
                continue;
            }
            UUID spouseUuid = data.getPartnerUUID().orElse(null);
            if (spouseUuid == null) {
                continue;
            }
            Entity spouse = server.getPlayerList().getPlayer(spouseUuid);
            if (spouse == null) {
                Entity debugEntity = player.serverLevel().getEntity(spouseUuid);
                if (InteractionTest.isDebugPlayer(debugEntity)) {
                    spouse = debugEntity;
                }
            }
            if (spouse == null || !spouse.isAlive() || spouse.level() != player.level()) {
                continue;
            }
            if (player.distanceToSqr(spouse) > PROXIMITY_HEARTS_DISTANCE_SQR) {
                continue;
            }
            spawnHeadHeart(player.serverLevel(), player);
            if (!(spouse instanceof ServerPlayer)) {
                spawnHeadHeart(player.serverLevel(), spouse);
            }
            if (server.getTickCount() % 200 == 0
                    && (!(spouse instanceof ServerPlayer) || player.getUUID().compareTo(spouse.getUUID()) < 0)) {
                addCouplePoints(player, spouse.getUUID(), BabyCooldownData.POINTS_PROXIMITY);
            }
        }
    }

    public static int getCoupleMaxPoints(ServerPlayer actor, UUID partnerUuid) {
        if (areMarriedToEntity(actor, partnerUuid)
                || BabyCooldownData.areEngaged(actor.server, actor.getUUID(), partnerUuid)
                || BabyCooldownData.areDating(actor.server, actor.getUUID(), partnerUuid)) {
            return BabyCooldownData.MAX_RELATIONSHIP_POINTS;
        }
        return 0;
    }

    public static int addCouplePoints(ServerPlayer actor, UUID partnerUuid, int delta) {
        int cap = getCoupleMaxPoints(actor, partnerUuid);
        if (cap <= 0) {
            return 0;
        }
        return BabyCooldownData.addRelationshipPoints(actor.server, actor.getUUID(), partnerUuid, delta, cap);
    }

    public static void onSleepFinished(ServerLevel level) {
        var players = level.players();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer playerA = players.get(i);
            if (!playerA.isSleeping()) {
                continue;
            }
            for (int j = i + 1; j < players.size(); j++) {
                ServerPlayer playerB = players.get(j);
                if (!playerB.isSleeping()) {
                    continue;
                }
                if (areCoupled(playerA, playerB.getUUID()) && playerA.distanceToSqr(playerB) <= 100.0) {
                    int before = BabyCooldownData.getRelationshipPoints(level.getServer(), playerA.getUUID(), playerB.getUUID());
                    int after = addCouplePoints(playerA, playerB.getUUID(), BabyCooldownData.POINTS_SLEEP_TOGETHER);
                    int gained = Math.max(0, after - before);
                    spawnKissHearts(playerA);
                    spawnKissHearts(playerB);
                    Component msg = Component.translatable(
                            "message.mcaromanticinteraction.mca.sleep_together",
                            gained
                    ).withStyle(ChatFormatting.LIGHT_PURPLE);
                    playerA.sendSystemMessage(msg);
                    playerB.sendSystemMessage(msg);
                }
            }
        }
    }

    private static void spawnHeadHeart(ServerLevel level, Entity target) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() + 0.55;
        double z = target.getZ();
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(target) > 1024.0) {
                continue;
            }
            level.sendParticles(
                    viewer,
                    ParticleTypes.HEART,
                    false,
                    x,
                    y,
                    z,
                    1,
                    0.12,
                    0.05,
                    0.12,
                    0.0
            );
        }
    }

    public static void clearPlayerStatus(ServerPlayer target) {
        UUID uuid = target.getUUID();
        PlayerSaveData data = PlayerSaveData.get(target);
        data.getPartnerUUID().ifPresent(partnerUuid -> {
            PlayerSaveData partnerData = PlayerSaveData.get(target.serverLevel(), partnerUuid);
            partnerData.endRelationShip(RelationshipState.SINGLE);
            BabyCooldownData.clearAllForPlayer(target.server, partnerUuid);
        });
        data.endRelationShip(RelationshipState.SINGLE);

        BabyCooldownData.clearAllForPlayer(target.server, uuid);
        PENDING_REQUESTS.remove(uuid);
        PENDING_DIVORCE_OFFERS.remove(uuid);
        PENDING_DIVORCE_PAYMENTS.remove(uuid);
        PENDING_SIGNED_PAPERS.remove(uuid);
        syncPartnerTagsIfNeeded(target.server, true);
    }

    public static void clearState() {
        PENDING_REQUESTS.clear();
        PENDING_DIVORCE_OFFERS.clear();
        PENDING_DIVORCE_PAYMENTS.clear();
        PENDING_SIGNED_PAPERS.clear();
        LAST_SYNCED_INITIALS.clear();
    }

    private static void sendMessageIfReal(ServerPlayer player, Component message) {
        if (player != null && !(player instanceof FakePlayer)) {
            player.sendSystemMessage(message);
        }
    }

    private static void playPrivateSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        if (player != null && !(player instanceof FakePlayer)) {
            player.playNotifySound(sound, SoundSource.PLAYERS, volume, pitch);
        }
    }

    private static void playWorldSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                sound,
                SoundSource.PLAYERS,
                volume,
                pitch
        );
    }
}
