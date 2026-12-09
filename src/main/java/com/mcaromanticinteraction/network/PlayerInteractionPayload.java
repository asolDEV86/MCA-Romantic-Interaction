package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from client to server when a player picks an option in the player interaction screen.
 */
public record PlayerInteractionPayload(UUID targetUuid, Action action) {
    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    public static void encode(PlayerInteractionPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.targetUuid());
        buf.writeVarInt(msg.action().ordinal());
    }

    public static PlayerInteractionPayload decode(FriendlyByteBuf buf) {
        return new PlayerInteractionPayload(buf.readUUID(), Action.fromId(buf.readVarInt()));
    }

    public static void handle(PlayerInteractionPayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer sender = context.getSender();
        if (sender == null || !ModList.get().isLoaded("mca")) {
            context.setPacketHandled(true);
            return;
        }
        InteractionTest.endInteractionSession(sender.getUUID(), payload.targetUuid());
        ServerPlayer target = sender.server.getPlayerList().getPlayer(payload.targetUuid());
        if (target != null) {
            if (target == sender || target.level() != sender.level()
                    || sender.distanceToSqr(target) > MAX_INTERACT_DISTANCE_SQR) {
                context.setPacketHandled(true);
                return;
            }
            switch (payload.action()) {
                case MCA_DECLARE -> McaCompat.sendDeclareRequest(sender, target);
                case MCA_ENGAGE -> McaCompat.sendEngageRequest(sender, target);
                case MCA_MARRY -> McaCompat.sendMarriageRequest(sender, target);
                case MCA_PROCREATE -> McaCompat.sendProcreateRequest(sender, target);
                case MCA_ADOPT_GIRL -> McaCompat.sendAdoptRequest(sender, target, true);
                case MCA_ADOPT_BOY -> McaCompat.sendAdoptRequest(sender, target, false);
                case MCA_KISS -> McaCompat.performKiss(sender, target);
                case MCA_GIFT_DIAMOND -> McaCompat.performDiamondGift(sender, target);
                case MCA_DIVORCE -> McaCompat.sendDivorceRequest(sender, target);
                case MCA_BREAK_UP -> McaCompat.performBreakUp(sender, target);
            }
            context.setPacketHandled(true);
            return;
        }

        Entity entity = sender.serverLevel().getEntity(payload.targetUuid());
        if (InteractionTest.isDebugPlayer(entity) && sender.distanceToSqr(entity) <= MAX_INTERACT_DISTANCE_SQR) {
            McaCompat.handleDebugMannequinAction(sender, entity, payload.action());
        }
        context.setPacketHandled(true);
    }

    public enum Action {
        MCA_DECLARE,
        MCA_ENGAGE,
        MCA_MARRY,
        MCA_PROCREATE,
        MCA_ADOPT_GIRL,
        MCA_ADOPT_BOY,
        MCA_KISS,
        MCA_GIFT_DIAMOND,
        MCA_DIVORCE,
        MCA_BREAK_UP;

        public static Action fromId(int id) {
            Action[] values = values();
            if (id < 0 || id >= values.length) {
                return MCA_MARRY;
            }
            return values[id];
        }
    }
}
