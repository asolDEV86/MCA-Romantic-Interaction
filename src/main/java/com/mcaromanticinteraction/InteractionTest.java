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

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class InteractionTest implements ModInitializer {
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
    private static Runnable closeInteractionMenuHandler = () -> {};
    private static Function<UUID, String> clientPartnerInitialLookup = uuid -> "";
    private static Function<UUID, String> clientSurnameLookup = uuid -> "";

    public static final double MAX_INTERACT_DISTANCE_SQR = 64.0;
    private static final int TEST_POSE_DURATION_TICKS = 15 * 20;
    private static final Map<UUID, UUID> ACTIVE_INTERACTION_BY_INITIATOR = new HashMap<>();
    private static final Map<UUID, UUID> ACTIVE_INTERACTION_BY_TARGET = new HashMap<>();
    private static final Map<UUID, Integer> ACTIVE_TEST_POSES = new HashMap<>();

    @Override
    public void onInitialize() {
        ModRegistry.register();
        registerPayloads();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                registerCommands(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.sendPartnerTagsTo(handler.getPlayer());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                clearSessionsInvolving(server, handler.getPlayer().getUUID()));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::allowLivingDamage);
        AttackEntityCallback.EVENT.register(this::onAttackEntity);
        UseEntityCallback.EVENT.register(this::onUseEntity);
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

    public static void setCloseInteractionMenuHandler(Runnable handler) {
        closeInteractionMenuHandler = handler;
    }

    public static void handleCloseInteractionMenuClient() {
        closeInteractionMenuHandler.run();
    }

    private void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(PlayerInteractionPayload.TYPE, PlayerInteractionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(PartnerRequestResponsePayload.TYPE, PartnerRequestResponsePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DivorceOfferResponsePayload.TYPE, DivorceOfferResponsePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DivorcePaymentResponsePayload.TYPE, DivorcePaymentResponsePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(DivorceSignatureSubmitPayload.TYPE, DivorceSignatureSubmitPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(RequestPlayerMenuPayload.TYPE, RequestPlayerMenuPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(EndPlayerInteractionPayload.TYPE, EndPlayerInteractionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(MarriageSurnameSubmitPayload.TYPE, MarriageSurnameSubmitPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(MarriageSurnameConfirmResponsePayload.TYPE, MarriageSurnameConfirmResponsePayload.STREAM_CODEC);

        PayloadTypeRegistry.playS2C().register(CloseInteractionMenuPayload.TYPE, CloseInteractionMenuPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPlayerMenuPayload.TYPE, OpenPlayerMenuPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(PartnerRequestPayload.TYPE, PartnerRequestPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DivorceOfferPayload.TYPE, DivorceOfferPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DivorcePaymentPayload.TYPE, DivorcePaymentPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(DivorceSignaturePayload.TYPE, DivorceSignaturePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(PartnerTagsPayload.TYPE, PartnerTagsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(MarriageSurnamePromptPayload.TYPE, MarriageSurnamePromptPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(MarriageSurnameConfirmPayload.TYPE, MarriageSurnameConfirmPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ProposalAnimationPayload.TYPE, ProposalAnimationPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(PlayerInteractionPayload.TYPE, PlayerInteractionPayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(PartnerRequestResponsePayload.TYPE, PartnerRequestResponsePayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(DivorceOfferResponsePayload.TYPE, DivorceOfferResponsePayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(DivorcePaymentResponsePayload.TYPE, DivorcePaymentResponsePayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(DivorceSignatureSubmitPayload.TYPE, DivorceSignatureSubmitPayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(RequestPlayerMenuPayload.TYPE, RequestPlayerMenuPayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(EndPlayerInteractionPayload.TYPE, EndPlayerInteractionPayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(MarriageSurnameSubmitPayload.TYPE, MarriageSurnameSubmitPayload::handleOnServer);
        ServerPlayNetworking.registerGlobalReceiver(MarriageSurnameConfirmResponsePayload.TYPE, MarriageSurnameConfirmResponsePayload::handleOnServer);
    }

    private void onServerTick(MinecraftServer server) {
        CelebrationManager.tick(server);
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.tick(server);
        }
        tickTestPoses(server);
        if (server.getTickCount() % 5 == 0) {
            tickInteractionSessions(server);
        }
    }

    public static Component applyPartnerPrefix(Player player, Component baseName) {
        if (player == null || baseName == null) {
            return baseName;
        }
        String initial = resolvePartnerInitial(player);
        String surname = resolveSurname(player);
        if (initial.isEmpty() && surname.isEmpty()) {
            return baseName;
        }
        return formatNameWithInitialAndSurname(baseName, initial, surname);
    }

    private static String resolveSurname(Player player) {
        if (!FabricLoader.getInstance().isModLoaded("mca")) {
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
        net.minecraft.network.chat.MutableComponent result = Component.empty();
        if (!surname.isEmpty()) {
            String surnameInitial = surname.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
            result.append(Component.literal("[" + surnameInitial + "] ").withStyle(ChatFormatting.GOLD));
        }
        if (!initial.isEmpty()) {
            result.append(Component.literal("[" + initial + "] ").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        result.append(baseName);
        return result;
    }

    private static String resolvePartnerInitial(Player player) {
        if (!FabricLoader.getInstance().isModLoaded("mca")) {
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

    private static Component formatNameWithInitial(Component baseName, String initial) {
        return Component.empty()
                .append(Component.literal("[" + initial + "] ").withStyle(ChatFormatting.LIGHT_PURPLE))
                .append(baseName);
    }

    private static void registerCommands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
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
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            ring = McaCompat.findWeddingRing(player);
            if (ring.isEmpty()) {
                ring = McaCompat.createWeddingRingIcon();
            }
        }
        ACTIVE_TEST_POSES.put(player.getUUID(), player.server.getTickCount() + TEST_POSE_DURATION_TICKS);
        ProposalAnimationPayload payload =
                new ProposalAnimationPayload(player.getUUID(), true, player.getYRot(), ring);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer tracker : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(tracker, payload);
        }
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
                ProposalAnimationPayload payload =
                        new ProposalAnimationPayload(player.getUUID(), false, player.getYRot(), ItemStack.EMPTY);
                ServerPlayNetworking.send(player, payload);
                for (ServerPlayer tracker : PlayerLookup.tracking(player)) {
                    ServerPlayNetworking.send(tracker, payload);
                }
            }
        }
    }

    private static int clearTargetStatus(CommandSourceStack source, ServerPlayer target) {
        clearSessionsInvolving(target.server, target.getUUID());
        if (FabricLoader.getInstance().isModLoaded("mca")) {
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
        mannequin.addTag(DEBUG_PLAYER_TAG);

        level.addFreshEntity(mannequin);
        if (FabricLoader.getInstance().isModLoaded("mca")) {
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
        return entity.getTags().contains(DEBUG_PLAYER_TAG) || entity.getTags().contains(LEGACY_DEBUG_PLAYER_TAG);
    }

    private void onServerStopping(MinecraftServer server) {
        ACTIVE_INTERACTION_BY_INITIATOR.clear();
        ACTIVE_INTERACTION_BY_TARGET.clear();
        CelebrationManager.clear();
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.clearState();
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
                ServerPlayNetworking.send(initiatorPlayer, CloseInteractionMenuPayload.INSTANCE);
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
                    ServerPlayNetworking.send(initiator, CloseInteractionMenuPayload.INSTANCE);
                }
            }
        }
    }

    private boolean allowLivingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (isDebugPlayer(entity)
                && (source.getDirectEntity() instanceof FireworkRocketEntity
                || source.is(DamageTypes.FIREWORKS))) {
            return false;
        }
        if (entity instanceof ServerPlayer victim
                && source.getEntity() instanceof ServerPlayer attacker
                && attacker != victim
                && arePlayersCoupled(victim, attacker)) {
            return false;
        }
        return true;
    }

    private InteractionResult onAttackEntity(
            Player player,
            Level level,
            InteractionHand hand,
            Entity target,
            EntityHitResult hitResult
    ) {
        if (player instanceof ServerPlayer attacker
                && target instanceof ServerPlayer victim
                && attacker != victim
                && arePlayersCoupled(attacker, victim)) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static boolean arePlayersCoupled(ServerPlayer playerA, ServerPlayer playerB) {
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            return McaCompat.areCoupled(playerA, playerB.getUUID());
        }
        return BabyCooldownData.areDating(playerA.server, playerA.getUUID(), playerB.getUUID());
    }

    private InteractionResult onUseEntity(
            Player player,
            Level level,
            InteractionHand hand,
            Entity target,
            EntityHitResult hitResult
    ) {
        if (((target instanceof Player && target != player) || isDebugPlayer(target))
                && !player.isShiftKeyDown()
                && player.getMainHandItem().isEmpty()
                && player.getOffhandItem().isEmpty()) {
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    public static void sendPlayerMenuTo(ServerPlayer serverPlayer, Entity target) {
        startInteractionSession(serverPlayer.getUUID(), target.getUUID());
        boolean mcaLoaded = FabricLoader.getInstance().isModLoaded("mca");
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
        ServerPlayNetworking.send(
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
