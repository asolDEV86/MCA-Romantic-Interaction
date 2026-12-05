package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Sent from client to server after holding crouch + right-click for 2 seconds on a valid target.
 */
public record RequestPlayerMenuPayload(UUID targetUuid) implements CustomPacketPayload {
    public static final Type<RequestPlayerMenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "request_player_menu"));

    public static final StreamCodec<ByteBuf, RequestPlayerMenuPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            RequestPlayerMenuPayload::targetUuid,
            RequestPlayerMenuPayload::new
    );

    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(RequestPlayerMenuPayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            if (!(context.player() instanceof ServerPlayer sender)
                    || sender.isShiftKeyDown()
                    || !sender.getMainHandItem().isEmpty()
                    || !sender.getOffhandItem().isEmpty()) {
                return;
            }
            Entity target = sender.server.getPlayerList().getPlayer(payload.targetUuid());
            if (target == null) {
                target = sender.serverLevel().getEntity(payload.targetUuid());
            }
            if (target == null || target == sender || target.level() != sender.level()) {
                return;
            }
            if (!(target instanceof Player) && !InteractionTest.isDebugPlayer(target)) {
                return;
            }
            if (sender.distanceToSqr(target) > MAX_INTERACT_DISTANCE_SQR) {
                return;
            }
            if (!InteractionTest.canStartInteraction(sender, target)) {
                return;
            }

            InteractionTest.sendPlayerMenuTo(sender, target);
        });
    }
}
