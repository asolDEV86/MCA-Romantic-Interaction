package com.mcaromanticinteraction;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import org.slf4j.Logger;

import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.network.CloseInteractionMenuPayload;
import com.mcaromanticinteraction.network.CoupleSleepPayload;
import com.mcaromanticinteraction.network.DivorceOfferPayload;
import com.mcaromanticinteraction.network.DivorceOfferResponsePayload;
import com.mcaromanticinteraction.network.DivorcePaymentPayload;
import com.mcaromanticinteraction.network.DivorcePaymentResponsePayload;
import com.mcaromanticinteraction.network.DivorceSignaturePayload;
import com.mcaromanticinteraction.network.DivorceSignatureSubmitPayload;
import com.mcaromanticinteraction.network.EndPlayerInteractionPayload;
import com.mcaromanticinteraction.network.MarriageSurnameConfirmPayload;
import com.mcaromanticinteraction.network.MarriageSurnameConfirmResponsePayload;
import com.mcaromanticinteraction.network.MarriageSurnamePromptPayload;
import com.mcaromanticinteraction.network.MarriageSurnameSubmitPayload;
import com.mcaromanticinteraction.network.OpenPlayerMenuPayload;
import com.mcaromanticinteraction.network.PartnerRequestPayload;
import com.mcaromanticinteraction.network.PartnerRequestResponsePayload;
import com.mcaromanticinteraction.network.PartnerTagsPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mcaromanticinteraction.network.ProposalAnimationPayload;
import com.mcaromanticinteraction.network.RequestPlayerMenuPayload;
import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(InteractionTest.MODID)
public class InteractionTest {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "mcaromanticinteraction";
    public static final String DEBUG_PLAYER_TAG = "mcaromanticinteraction:debug_player";
    private static final String LEGACY_DEBUG_PLAYER_TAG = "interactiontest:debug_player";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    private static Consumer<OpenPlayerMenuPayload> openPlayerMenuHandler = payload -> {};
    private static Consumer<PartnerRequestPayload> partnerRequestHandler = payload -> {};
    private static Consumer<DivorceOfferPayload> divorceOfferHandler = payload -> {};
    private static Consumer<DivorcePaymentPayload> divorcePaymentHandler = payload -> {};
    private static Consumer<DivorceSignaturePayload> divorceSignatureHandler = payload -> {};
    private static Consumer<PartnerTagsPayload> partnerTagsHandler = payload -> {};
    private static Consumer<MarriageSurnamePromptPayload> marriageSurnamePromptHandler = payload -> {};
    private static Consumer<MarriageSurnameConfirmPayload> marriageSurnameConfirmHandler = payload -> {};
    private static Consumer<ProposalAnimationPayload> proposalAnimationHandler = payload -> {};
    private static Consumer<CoupleSleepPayload> coupleSleepHandler = payload -> {};
    private static Runnable closeInteractionMenuHandler = () -> {};
    private static Function<UUID, String> clientPartnerInitialLookup = uuid -> "";
    private static Function<UUID, String> clientSurnameLookup = uuid -> "";

    public static final double MAX_INTERACT_DISTANCE_SQR = 64.0;
    private static final int TEST_POSE_DURATION_TICKS = 15 * 20;
    private static final Map<UUID, UUID> ACTIVE_INTERACTION_BY_INITIATOR = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE_INTERACTION_BY_TARGET = new HashMap<>();
    private static final Map<UUID, Integer> ACTIVE_TEST_POSES = new HashMap<>();

    public InteractionTest(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistry.register(modEventBus);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new CelebrationManager());
        modEventBus.addListener(this::registerPayloads);
    }

    public static void setOpenPlayerMenuHandler(Consumer<OpenPlayerMenuPayload> handler) {
        openPlayerMenuHandler = handler;
    }

    public static void handleOpenPlayerMenuClient(OpenPlayerMenuPayload payload) {
        openPlayerMenuHandler.accept(payload);
    }

    public static void setPartnerRequestHandler(Consumer<PartnerRequestPayload> handler) {
        partnerRequestHandler = handler;
    }

    public static void handlePartnerRequestClient(PartnerRequestPayload payload) {
        partnerRequestHandler.accept(payload);
    }

    public static void setDivorceOfferHandler(Consumer<DivorceOfferPayload> handler) {
        divorceOfferHandler = handler;
    }

    public static void handleDivorceOfferClient(DivorceOfferPayload payload) {
        divorceOfferHandler.accept(payload);
    }

    public static void setDivorcePaymentHandler(Consumer<DivorcePaymentPayload> handler) {
        divorcePaymentHandler = handler;
    }

    public static void handleDivorcePaymentClient(DivorcePaymentPayload payload) {
        divorcePaymentHandler.accept(payload);
    }

    public static void setDivorceSignatureHandler(Consumer<DivorceSignaturePayload> handler) {
        divorceSignatureHandler = handler;
    }

    public static void handleDivorceSignatureClient(DivorceSignaturePayload payload) {
        divorceSignatureHandler.accept(payload);
    }

    public static void setPartnerTagsHandler(Consumer<PartnerTagsPayload> handler) {
        partnerTagsHandler = handler;
    }

    public static void handlePartnerTagsClient(PartnerTagsPayload payload) {
        partnerTagsHandler.accept(payload);
    }

    public static void setClientPartnerInitialLookup(Function<UUID, String> lookup) {
        clientPartnerInitialLookup = lookup;
    }

    public static void setClientSurnameLookup(Function<UUID, String> lookup) {
        clientSurnameLookup = lookup;
    }

    public static void setMarriageSurnamePromptHandler(Consumer<MarriageSurnamePromptPayload> handler) {
        marriageSurnamePromptHandler = handler;
    }

    public static void handleMarriageSurnamePromptClient(MarriageSurnamePromptPayload payload) {
        marriageSurnamePromptHandler.accept(payload);
    }

    public static void setMarriageSurnameConfirmHandler(Consumer<MarriageSurnameConfirmPayload> handler) {
        marriageSurnameConfirmHandler = handler;
    }

    public static void handleMarriageSurnameConfirmClient(MarriageSurnameConfirmPayload payload) {
        marriageSurnameConfirmHandler.accept(payload);
    }

    public static void setProposalAnimationHandler(Consumer<ProposalAnimationPayload> handler) {
        proposalAnimationHandler = handler;
    }

    public static void handleProposalAnimationClient(ProposalAnimationPayload payload) {
        proposalAnimationHandler.accept(payload);
    }

    public static void setCoupleSleepHandler(Consumer<CoupleSleepPayload> handler) {
        coupleSleepHandler = handler;
    }

    public static void handleCoupleSleepClient(CoupleSleepPayload payload) {
        coupleSleepHandler.accept(payload);
    }

    public static void setCloseInteractionMenuHandler(Runnable handler) {
        closeInteractionMenuHandler = handler;
    }

    public static void handleCloseInteractionMenuClient() {
        closeInteractionMenuHandler.run();
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                PlayerInteractionPayload.TYPE,
                PlayerInteractionPayload.STREAM_CODEC,
                PlayerInteractionPayload::handleOnServer
        );
        registrar.playToServer(
                PartnerRequestResponsePayload.TYPE,
                PartnerRequestResponsePayload.STREAM_CODEC,
                PartnerRequestResponsePayload::handleOnServer
        );
        registrar.playToServer(
                DivorceOfferResponsePayload.TYPE,
                DivorceOfferResponsePayload.STREAM_CODEC,
                DivorceOfferResponsePayload::handleOnServer
        );
        registrar.playToServer(
                DivorcePaymentResponsePayload.TYPE,
                DivorcePaymentResponsePayload.STREAM_CODEC,
                DivorcePaymentResponsePayload::handleOnServer
        );
        registrar.playToServer(
                DivorceSignatureSubmitPayload.TYPE,
                DivorceSignatureSubmitPayload.STREAM_CODEC,
                DivorceSignatureSubmitPayload::handleOnServer
        );
        registrar.playToServer(
                RequestPlayerMenuPayload.TYPE,
                RequestPlayerMenuPayload.STREAM_CODEC,
                RequestPlayerMenuPayload::handleOnServer
        );
        registrar.playToServer(
                EndPlayerInteractionPayload.TYPE,
                EndPlayerInteractionPayload.STREAM_CODEC,
                EndPlayerInteractionPayload::handleOnServer
        );
        registrar.playToServer(
                MarriageSurnameSubmitPayload.TYPE,
                MarriageSurnameSubmitPayload.STREAM_CODEC,
                MarriageSurnameSubmitPayload::handleOnServer
        );
        registrar.playToServer(
                MarriageSurnameConfirmResponsePayload.TYPE,
                MarriageSurnameConfirmResponsePayload.STREAM_CODEC,
                MarriageSurnameConfirmResponsePayload::handleOnServer
        );
        registrar.playToClient(
                CloseInteractionMenuPayload.TYPE,
                CloseInteractionMenuPayload.STREAM_CODEC,
                CloseInteractionMenuPayload::handleOnClient
        );
        registrar.playToClient(
                OpenPlayerMenuPayload.TYPE,
                OpenPlayerMenuPayload.STREAM_CODEC,
                OpenPlayerMenuPayload::handleOnClient
        );
        registrar.playToClient(
                PartnerRequestPayload.TYPE,
                PartnerRequestPayload.STREAM_CODEC,
                PartnerRequestPayload::handleOnClient
        );
        registrar.playToClient(
                DivorceOfferPayload.TYPE,
                DivorceOfferPayload.STREAM_CODEC,
                DivorceOfferPayload::handleOnClient
        );
        registrar.playToClient(
                DivorcePaymentPayload.TYPE,
                DivorcePaymentPayload.STREAM_CODEC,
                DivorcePaymentPayload::handleOnClient
        );
        registrar.playToClient(
                DivorceSignaturePayload.TYPE,
                DivorceSignaturePayload.STREAM_CODEC,
                DivorceSignaturePayload::handleOnClient
        );
        registrar.playToClient(
                PartnerTagsPayload.TYPE,
                PartnerTagsPayload.STREAM_CODEC,
                PartnerTagsPayload::handleOnClient
        );
        registrar.playToClient(
                MarriageSurnamePromptPayload.TYPE,
                MarriageSurnamePromptPayload.STREAM_CODEC,
                MarriageSurnamePromptPayload::handleOnClient
        );
        registrar.playToClient(
                MarriageSurnameConfirmPayload.TYPE,
                MarriageSurnameConfirmPayload.STREAM_CODEC,
                MarriageSurnameConfirmPayload::handleOnClient
        );
        registrar.playToClient(
                ProposalAnimationPayload.TYPE,
                ProposalAnimationPayload.STREAM_CODEC,
                ProposalAnimationPayload::handleOnClient
        );
        registrar.playToClient(
                CoupleSleepPayload.TYPE,
                CoupleSleepPayload.STREAM_CODEC,
                CoupleSleepPayload::handle
        );
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (ModList.get().isLoaded("mca")) {
            McaCompat.tick(server);
        }
        CoupleSleepManager.tick(server);
        tickTestPoses(server);
        if (server.getTickCount() % 5 == 0) {
            tickInteractionSessions(server);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (ModList.get().isLoaded("mca") && event.getEntity() instanceof ServerPlayer player) {
            McaCompat.sendPartnerTagsTo(player);
        }
    }

    @SubscribeEvent
    public void onNameFormat(PlayerEvent.NameFormat event) {
        String initial = resolvePartnerInitial(event.getEntity());
        String surname = resolveSurname(event.getEntity());
        if (!initial.isEmpty() || !surname.isEmpty()) {
            event.setDisplayname(formatNameWithInitialAndSurname(event.getDisplayname(), initial, surname));
        }
    }

    @SubscribeEvent
    public void onTabListNameFormat(PlayerEvent.TabListNameFormat event) {
        String initial = resolvePartnerInitial(event.getEntity());
        String surname = resolveSurname(event.getEntity());
        if (!initial.isEmpty() || !surname.isEmpty()) {
            Component base = event.getDisplayName() != null ? event.getDisplayName() : event.getEntity().getName();
            event.setDisplayName(formatNameWithInitialAndSurname(base, initial, surname));
        }
    }

    private static String resolvePartnerInitial(Player player) {
        if (!ModList.get().isLoaded("mca")) {
            return "";
        }
        if (player.level().isClientSide()) {
            return clientPartnerInitialLookup.apply(player.getUUID());
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return McaCompat.getPartnerInitial(serverPlayer);
        }
        return "";
    }

    private static String resolveSurname(Player player) {
        if (!ModList.get().isLoaded("mca")) {
            return "";
        }
        if (player.level().isClientSide()) {
            return clientSurnameLookup.apply(player.getUUID());
        }
        if (player instanceof ServerPlayer serverPlayer) {
            return McaCompat.getSurname(serverPlayer);
        }
        return "";
    }

    private static Component formatNameWithInitialAndSurname(Component baseName, String initial, String surname) {
        var result = Component.empty();
        if (!initial.isEmpty()) {
            result.append(Component.literal("[" + initial + "] ").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        result.append(baseName);
        return result;
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("interactive")
                        .then(Commands.literal("playerf")
                                .executes(ctx -> spawnDebugPlayer(ctx.getSource(), true)))
                        .then(Commands.literal("playerm")
                                .executes(ctx -> spawnDebugPlayer(ctx.getSource(), false)))
                        .then(Commands.literal("testpose")
                                .executes(ctx -> triggerTestPose(ctx.getSource())))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.literal("cleartstatus")
                                        .executes(ctx -> clearTargetStatus(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))))
        );
    }

    private static int triggerTestPose(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }
        ItemStack ring = ItemStack.EMPTY;
        if (ModList.get().isLoaded("mca")) {
            ring = McaCompat.findWeddingRing(player);
            if (ring.isEmpty()) {
                ring = McaCompat.createWeddingRingIcon();
            }
        }
        ACTIVE_TEST_POSES.put(player.getUUID(), player.server.getTickCount() + TEST_POSE_DURATION_TICKS);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player,
                new ProposalAnimationPayload(player.getUUID(), true, player.getYRot(), ring)
        );
        source.sendSuccess(
                () -> Component.literal("Proposal pose active for 15 seconds.").withStyle(ChatFormatting.GREEN),
                false
        );
        return 1;
    }

    private static void tickTestPoses(MinecraftServer server) {
        if (ACTIVE_TEST_POSES.isEmpty()) {
            return;
        }
        int currentTick = server.getTickCount();
        Iterator<Map.Entry<UUID, Integer>> iterator = ACTIVE_TEST_POSES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            if (currentTick < entry.getValue()) {
                continue;
            }
            iterator.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        player,
                        new ProposalAnimationPayload(player.getUUID(), false, player.getYRot(), ItemStack.EMPTY)
                );
            }
        }
    }

    private static int clearTargetStatus(CommandSourceStack source, ServerPlayer target) {
        clearSessionsInvolving(target.server, target.getUUID());
        if (ModList.get().isLoaded("mca")) {
            McaCompat.clearPlayerStatus(target);
        } else {
            BabyCooldownData.clearAllForPlayer(target.server, target.getUUID());
        }
        source.sendSuccess(
                () -> Component.translatable("message.mcaromanticinteraction.cleartstatus.success", target.getDisplayName()),
                true
        );
        return 1;
    }

    private static int spawnDebugPlayer(CommandSourceStack source, boolean female)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        Vec3 forward = Vec3.directionFromRotation(0.0f, player.getYRot());
        Vec3 spawnPos = player.position().add(forward.scale(1.2));

        ArmorStand mannequin = new ArmorStand(level, spawnPos.x, spawnPos.y, spawnPos.z);
        mannequin.setYRot((player.getYRot() + 180.0f) % 360.0f);
        mannequin.setNoBasePlate(true);
        mannequin.setShowArms(true);
        mannequin.setCustomName(Component.literal(female ? "PlayerF" : "PlayerM"));
        mannequin.setCustomNameVisible(true);
        mannequin.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
        mannequin.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        mannequin.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        mannequin.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        mannequin.getPersistentData().putBoolean(DEBUG_PLAYER_TAG, true);

        level.addFreshEntity(mannequin);
        if (ModList.get().isLoaded("mca")) {
            McaCompat.setDebugPlayerGender(level, mannequin.getUUID(), female);
        }
        String msgKey = female
                ? "message.mcaromanticinteraction.playerf.spawned"
                : "message.mcaromanticinteraction.playerm.spawned";
        source.sendSuccess(() -> Component.translatable(msgKey), false);
        return 1;
    }

    public static boolean isDebugPlayer(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.level().isClientSide()) {
            if (!(entity instanceof ArmorStand) || !entity.hasCustomName()) {
                return false;
            }
            String name = entity.getCustomName().getString();
            return "PlayerF".equals(name) || "PlayerM".equals(name) || "Maniqui".equals(name);
        }
        var data = entity.getPersistentData();
        return data.getBoolean(DEBUG_PLAYER_TAG) || data.getBoolean(LEGACY_DEBUG_PLAYER_TAG);
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        ACTIVE_INTERACTION_BY_INITIATOR.clear();
        ACTIVE_INTERACTION_BY_TARGET.clear();
        if (ModList.get().isLoaded("mca")) {
            McaCompat.clearState();
        }
        CoupleSleepManager.clear();
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player
                && CoupleSleepManager.tryJoinOccupiedBed(player, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearSessionsInvolving(player.server, player.getUUID());
        }
    }

    public static boolean canStartInteraction(ServerPlayer sender, Entity target) {
        UUID senderUuid = sender.getUUID();
        UUID targetUuid = target.getUUID();

        UUID currentTargetInitiator = ACTIVE_INTERACTION_BY_TARGET.get(targetUuid);
        if (currentTargetInitiator != null && !currentTargetInitiator.equals(senderUuid)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.target_busy")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        UUID senderBusyWith = ACTIVE_INTERACTION_BY_TARGET.get(senderUuid);
        if (senderBusyWith != null && senderBusyWith.equals(targetUuid)) {
            sender.sendSystemMessage(
                    Component.translatable("message.mcaromanticinteraction.target_interacting_with_you")
                            .withStyle(ChatFormatting.RED));
            return false;
        }
        return true;
    }

    private static void startInteractionSession(UUID initiatorUuid, UUID targetUuid) {
        UUID previousTarget = ACTIVE_INTERACTION_BY_INITIATOR.put(initiatorUuid, targetUuid);
        if (previousTarget != null && !previousTarget.equals(targetUuid)) {
            ACTIVE_INTERACTION_BY_TARGET.remove(previousTarget, initiatorUuid);
        }
        ACTIVE_INTERACTION_BY_TARGET.put(targetUuid, initiatorUuid);
    }

    public static void endInteractionSession(UUID initiatorUuid, UUID targetUuid) {
        UUID currentTarget = ACTIVE_INTERACTION_BY_INITIATOR.get(initiatorUuid);
        if (currentTarget != null && (targetUuid == null || currentTarget.equals(targetUuid))) {
            ACTIVE_INTERACTION_BY_INITIATOR.remove(initiatorUuid);
            ACTIVE_INTERACTION_BY_TARGET.remove(currentTarget, initiatorUuid);
        }
    }

    private static void clearSessionsInvolving(MinecraftServer server, UUID playerUuid) {
        endInteractionSession(playerUuid, null);
        UUID initiator = ACTIVE_INTERACTION_BY_TARGET.remove(playerUuid);
        if (initiator != null) {
            ACTIVE_INTERACTION_BY_INITIATOR.remove(initiator, playerUuid);
            ServerPlayer initiatorPlayer = server.getPlayerList().getPlayer(initiator);
            if (initiatorPlayer != null) {
                PacketDistributor.sendToPlayer(initiatorPlayer, CloseInteractionMenuPayload.INSTANCE);
            }
        }
    }

    private static void tickInteractionSessions(MinecraftServer server) {
        if (ACTIVE_INTERACTION_BY_INITIATOR.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, UUID>> iterator = ACTIVE_INTERACTION_BY_INITIATOR.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, UUID> entry = iterator.next();
            UUID initiatorUuid = entry.getKey();
            UUID targetUuid = entry.getValue();
            ServerPlayer initiator = server.getPlayerList().getPlayer(initiatorUuid);
            Entity target = server.getPlayerList().getPlayer(targetUuid);
            if (target == null && initiator != null) {
                target = initiator.serverLevel().getEntity(targetUuid);
            }
            boolean valid = initiator != null
                    && initiator.isAlive()
                    && target != null
                    && target.isAlive()
                    && target.level() == initiator.level()
                    && initiator.distanceToSqr(target) <= MAX_INTERACT_DISTANCE_SQR;
            if (!valid) {
                iterator.remove();
                ACTIVE_INTERACTION_BY_TARGET.remove(targetUuid, initiatorUuid);
                if (initiator != null) {
                    PacketDistributor.sendToPlayer(initiator, CloseInteractionMenuPayload.INSTANCE);
                }
            }
        }
    }

    @SubscribeEvent
    public void onDebugMannequinFireworkDamage(LivingIncomingDamageEvent event) {
        if (isDebugPlayer(event.getEntity())
                && (event.getSource().getDirectEntity() instanceof FireworkRocketEntity
                || event.getSource().is(DamageTypes.FIREWORKS))) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer victim
                && event.getSource().getEntity() instanceof ServerPlayer attacker
                && attacker != victim
                && arePlayersCoupled(victim, attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onCoupleAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer attacker
                && event.getTarget() instanceof ServerPlayer victim
                && attacker != victim
                && arePlayersCoupled(attacker, victim)) {
            event.setCanceled(true);
        }
    }

    private static boolean arePlayersCoupled(ServerPlayer playerA, ServerPlayer playerB) {
        if (ModList.get().isLoaded("mca")) {
            return McaCompat.areCoupled(playerA, playerB.getUUID());
        }
        return BabyCooldownData.areDating(playerA.server, playerA.getUUID(), playerB.getUUID());
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player entity = event.getEntity();
        if (event.getTarget() instanceof Player target
                && target != entity
                && !entity.isShiftKeyDown()
                && entity.getMainHandItem().isEmpty()
                && entity.getOffhandItem().isEmpty()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @SubscribeEvent
    public void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        Player entity = event.getEntity();
        if (isDebugPlayer(event.getTarget())
                && !entity.isShiftKeyDown()
                && entity.getMainHandItem().isEmpty()
                && entity.getOffhandItem().isEmpty()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    public static void sendPlayerMenuTo(ServerPlayer serverPlayer, Entity target) {
        startInteractionSession(serverPlayer.getUUID(), target.getUUID());
        boolean mcaLoaded = ModList.get().isLoaded("mca");
        boolean marriedTogether = mcaLoaded && McaCompat.areMarriedToEntity(serverPlayer, target.getUUID());
        boolean datingTogether = mcaLoaded && BabyCooldownData.areDating(serverPlayer.server, serverPlayer.getUUID(), target.getUUID());
        boolean engagedTogether = mcaLoaded && BabyCooldownData.areEngaged(serverPlayer.server, serverPlayer.getUUID(), target.getUUID());
        boolean senderMarried = mcaLoaded && McaCompat.isEntityMarried(serverPlayer, serverPlayer.getUUID());
        boolean targetMarried = mcaLoaded && McaCompat.isEntityMarried(serverPlayer, target.getUUID());
        boolean senderDating = mcaLoaded && BabyCooldownData.isDatingAnyone(serverPlayer.server, serverPlayer.getUUID());
        boolean targetDating = mcaLoaded && BabyCooldownData.isDatingAnyone(serverPlayer.server, target.getUUID());

        boolean showDeclare = mcaLoaded && !marriedTogether && !datingTogether && !engagedTogether;
        boolean selfHasBouquet = mcaLoaded && McaCompat.hasBouquet(serverPlayer);
        boolean declareEnabled = showDeclare && !senderMarried && !targetMarried && !senderDating && !targetDating && selfHasBouquet;
        String declareDisabledKey = "";
        if (showDeclare && !declareEnabled) {
            if (senderMarried || senderDating) {
                declareDisabledKey = "screen.mcaromanticinteraction.reason.self_has_partner";
            } else if (targetMarried || targetDating) {
                declareDisabledKey = "screen.mcaromanticinteraction.reason.target_has_partner";
            } else {
                declareDisabledKey = "screen.mcaromanticinteraction.reason.need_bouquet";
            }
        }

        boolean showEngage = mcaLoaded && datingTogether && !engagedTogether && !marriedTogether;
        boolean selfHasEngagementRing = mcaLoaded && McaCompat.hasEngagementRing(serverPlayer);
        boolean targetHasEngagementRing = mcaLoaded && (!(target instanceof ServerPlayer targetPlayer)
                || McaCompat.hasEngagementRing(targetPlayer));
        boolean engageEnabled = showEngage && !senderMarried && !targetMarried && selfHasEngagementRing && targetHasEngagementRing;
        String engageDisabledKey = "";
        if (showEngage && !engageEnabled) {
            if (senderMarried) {
                engageDisabledKey = "screen.mcaromanticinteraction.reason.self_married";
            } else if (targetMarried) {
                engageDisabledKey = "screen.mcaromanticinteraction.reason.target_married";
            } else {
                engageDisabledKey = "screen.mcaromanticinteraction.reason.need_engagement_ring";
            }
        }

        boolean showMarry = mcaLoaded && engagedTogether && !marriedTogether;
        boolean selfHasRing = mcaLoaded && McaCompat.hasWeddingRing(serverPlayer);
        boolean targetHasRing = mcaLoaded && (!(target instanceof ServerPlayer targetPlayer)
                || McaCompat.hasWeddingRing(targetPlayer));
        boolean marryEnabled = showMarry && !senderMarried && !targetMarried && selfHasRing && targetHasRing;
        String marryDisabledKey = "";
        if (showMarry && !marryEnabled) {
            if (senderMarried) {
                marryDisabledKey = "screen.mcaromanticinteraction.reason.self_married";
            } else if (targetMarried) {
                marryDisabledKey = "screen.mcaromanticinteraction.reason.target_married";
            } else {
                marryDisabledKey = "screen.mcaromanticinteraction.reason.need_wedding_ring";
            }
        }
        int selfCooldown = BabyCooldownData.getRemainingSeconds(serverPlayer.server, serverPlayer.getUUID());
        int targetCooldown = target instanceof ServerPlayer
                ? BabyCooldownData.getRemainingSeconds(serverPlayer.server, target.getUUID())
                : 0;
        int babyCooldownSeconds = Math.max(selfCooldown, targetCooldown);
        int kissCooldownSeconds = BabyCooldownData.getKissRemainingSeconds(serverPlayer.server, serverPlayer.getUUID());
        boolean showCoupleActions = mcaLoaded && (datingTogether || engagedTogether || marriedTogether);
        boolean secondActionEnabled = showCoupleActions && marriedTogether && babyCooldownSeconds == 0;
        boolean sameGender = mcaLoaded && McaCompat.isSameGender(serverPlayer, target.getUUID());
        boolean selfHasDivorcePapers = mcaLoaded && McaCompat.hasDivorcePapers(serverPlayer);
        boolean targetHasDivorcePapers = mcaLoaded && (!(target instanceof ServerPlayer targetPlayer)
                || McaCompat.hasDivorcePapers(targetPlayer));
        boolean selfHasDiamond = mcaLoaded && McaCompat.hasDiamond(serverPlayer);
        String targetName = mcaLoaded && target instanceof ServerPlayer targetPlayer
                ? McaCompat.getResolvedName(targetPlayer)
                : target.getName().getString();
        PacketDistributor.sendToPlayer(
                serverPlayer,
                new OpenPlayerMenuPayload(
                        target.getUUID(),
                        targetName,
                        showDeclare,
                        declareEnabled,
                        declareDisabledKey,
                        selfHasBouquet,
                        showEngage,
                        engageEnabled,
                        engageDisabledKey,
                        selfHasEngagementRing,
                        targetHasEngagementRing,
                        showMarry,
                        marryEnabled,
                        marryDisabledKey,
                        selfHasRing,
                        targetHasRing,
                        showCoupleActions,
                        secondActionEnabled,
                        babyCooldownSeconds,
                        kissCooldownSeconds,
                        sameGender,
                        marriedTogether,
                        selfHasDivorcePapers,
                        targetHasDivorcePapers,
                        selfHasDiamond
                )
        );
    }
}
