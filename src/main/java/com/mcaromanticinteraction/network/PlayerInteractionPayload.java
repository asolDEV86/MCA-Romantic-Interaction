package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Sent from client to server when a player picks an option in the player interaction screen.
 */
public record PlayerInteractionPayload(UUID targetUuid, Action action) implements FabricPacket {
    public static final PacketType<PlayerInteractionPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "player_interaction"),
            PlayerInteractionPayload::read
    );

    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.targetUuid);
        buf.writeVarInt(this.action.ordinal());
    }

    public static PlayerInteractionPayload read(FriendlyByteBuf buf) {
        return new PlayerInteractionPayload(buf.readUUID(), Action.fromId(buf.readVarInt()));
    }

    public void handleOnServer(ServerPlayer sender) {
        if (!FabricLoader.getInstance().isModLoaded("mca")) {
            return;
        }
        InteractionTest.endInteractionSession(sender.getUUID(), this.targetUuid);
        ServerPlayer target = sender.server.getPlayerList().getPlayer(this.targetUuid);
        if (target != null) {
            if (target == sender || target.level() != sender.level()
                    || sender.distanceToSqr(target) > MAX_INTERACT_DISTANCE_SQR) {
                return;
            }
            switch (this.action) {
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
            return;
        }

        Entity entity = sender.serverLevel().getEntity(this.targetUuid);
        if (InteractionTest.isDebugPlayer(entity) && sender.distanceToSqr(entity) <= MAX_INTERACT_DISTANCE_SQR) {
            McaCompat.handleDebugMannequinAction(sender, entity, this.action);
        }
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
