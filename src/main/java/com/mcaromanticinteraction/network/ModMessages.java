package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Forge 1.20.1 SimpleChannel networking registry and send helpers.
 */
public final class ModMessages {
    private static final String PROTOCOL_VERSION = "1";
    private static int packetId = 0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(InteractionTest.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private ModMessages() {}

    public static void register() {
        // C2S
        CHANNEL.messageBuilder(PlayerInteractionPayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PlayerInteractionPayload::encode)
                .decoder(PlayerInteractionPayload::decode)
                .consumerMainThread(PlayerInteractionPayload::handle)
                .add();
        CHANNEL.messageBuilder(PartnerRequestResponsePayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PartnerRequestResponsePayload::encode)
                .decoder(PartnerRequestResponsePayload::decode)
                .consumerMainThread(PartnerRequestResponsePayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorceOfferResponsePayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DivorceOfferResponsePayload::encode)
                .decoder(DivorceOfferResponsePayload::decode)
                .consumerMainThread(DivorceOfferResponsePayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorcePaymentResponsePayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DivorcePaymentResponsePayload::encode)
                .decoder(DivorcePaymentResponsePayload::decode)
                .consumerMainThread(DivorcePaymentResponsePayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorceSignatureSubmitPayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DivorceSignatureSubmitPayload::encode)
                .decoder(DivorceSignatureSubmitPayload::decode)
                .consumerMainThread(DivorceSignatureSubmitPayload::handle)
                .add();
        CHANNEL.messageBuilder(RequestPlayerMenuPayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestPlayerMenuPayload::encode)
                .decoder(RequestPlayerMenuPayload::decode)
                .consumerMainThread(RequestPlayerMenuPayload::handle)
                .add();
        CHANNEL.messageBuilder(EndPlayerInteractionPayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(EndPlayerInteractionPayload::encode)
                .decoder(EndPlayerInteractionPayload::decode)
                .consumerMainThread(EndPlayerInteractionPayload::handle)
                .add();
        CHANNEL.messageBuilder(MarriageSurnameSubmitPayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MarriageSurnameSubmitPayload::encode)
                .decoder(MarriageSurnameSubmitPayload::decode)
                .consumerMainThread(MarriageSurnameSubmitPayload::handle)
                .add();
        CHANNEL.messageBuilder(MarriageSurnameConfirmResponsePayload.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MarriageSurnameConfirmResponsePayload::encode)
                .decoder(MarriageSurnameConfirmResponsePayload::decode)
                .consumerMainThread(MarriageSurnameConfirmResponsePayload::handle)
                .add();

        // S2C
        CHANNEL.messageBuilder(CloseInteractionMenuPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CloseInteractionMenuPayload::encode)
                .decoder(CloseInteractionMenuPayload::decode)
                .consumerMainThread(CloseInteractionMenuPayload::handle)
                .add();
        CHANNEL.messageBuilder(OpenPlayerMenuPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenPlayerMenuPayload::encode)
                .decoder(OpenPlayerMenuPayload::decode)
                .consumerMainThread(OpenPlayerMenuPayload::handle)
                .add();
        CHANNEL.messageBuilder(PartnerRequestPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PartnerRequestPayload::encode)
                .decoder(PartnerRequestPayload::decode)
                .consumerMainThread(PartnerRequestPayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorceOfferPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DivorceOfferPayload::encode)
                .decoder(DivorceOfferPayload::decode)
                .consumerMainThread(DivorceOfferPayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorcePaymentPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DivorcePaymentPayload::encode)
                .decoder(DivorcePaymentPayload::decode)
                .consumerMainThread(DivorcePaymentPayload::handle)
                .add();
        CHANNEL.messageBuilder(DivorceSignaturePayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DivorceSignaturePayload::encode)
                .decoder(DivorceSignaturePayload::decode)
                .consumerMainThread(DivorceSignaturePayload::handle)
                .add();
        CHANNEL.messageBuilder(PartnerTagsPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PartnerTagsPayload::encode)
                .decoder(PartnerTagsPayload::decode)
                .consumerMainThread(PartnerTagsPayload::handle)
                .add();
        CHANNEL.messageBuilder(MarriageSurnamePromptPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MarriageSurnamePromptPayload::encode)
                .decoder(MarriageSurnamePromptPayload::decode)
                .consumerMainThread(MarriageSurnamePromptPayload::handle)
                .add();
        CHANNEL.messageBuilder(MarriageSurnameConfirmPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MarriageSurnameConfirmPayload::encode)
                .decoder(MarriageSurnameConfirmPayload::decode)
                .consumerMainThread(MarriageSurnameConfirmPayload::handle)
                .add();
        CHANNEL.messageBuilder(ProposalAnimationPayload.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ProposalAnimationPayload::encode)
                .decoder(ProposalAnimationPayload::decode)
                .consumerMainThread(ProposalAnimationPayload::handle)
                .add();
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToAllPlayers(Object message) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), message);
    }

    public static void sendToTrackingAndSelf(Entity entity, Object message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), message);
    }
}
