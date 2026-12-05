package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from client to server after holding crouch + right-click for 2 seconds on a valid target.
 */
public record RequestPlayerMenuPayload(UUID targetUuid) {
    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    public static void encode(RequestPlayerMenuPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.targetUuid());
    }

    public static RequestPlayerMenuPayload decode(FriendlyByteBuf buf) {
        return new RequestPlayerMenuPayload(buf.readUUID());
    }

    public static void handle(RequestPlayerMenuPayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer sender = context.getSender();
        if (sender == null
                || sender.isShiftKeyDown()
                || !sender.getMainHandItem().isEmpty()
                || !sender.getOffhandItem().isEmpty()) {
            context.setPacketHandled(true);
            return;
        }
        Entity target = sender.server.getPlayerList().getPlayer(payload.targetUuid());
        if (target == null) {
            target = sender.serverLevel().getEntity(payload.targetUuid());
        }
        if (target == null || target == sender || target.level() != sender.level()) {
            context.setPacketHandled(true);
            return;
        }
        if (!(target instanceof Player) && !InteractionTest.isDebugPlayer(target)) {
            context.setPacketHandled(true);
            return;
        }
        if (sender.distanceToSqr(target) > MAX_INTERACT_DISTANCE_SQR) {
            context.setPacketHandled(true);
            return;
        }
        if (!InteractionTest.canStartInteraction(sender, target)) {
            context.setPacketHandled(true);
            return;
        }

        InteractionTest.sendPlayerMenuTo(sender, target);
        context.setPacketHandled(true);
    }
}
