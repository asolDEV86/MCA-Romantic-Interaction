package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Sent from client to server after holding crouch + right-click for 2 seconds on a valid target.
 */
public record RequestPlayerMenuPayload(UUID targetUuid) implements FabricPacket {
    public static final PacketType<RequestPlayerMenuPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "request_player_menu"),
            RequestPlayerMenuPayload::read
    );

    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.targetUuid);
    }

    public static RequestPlayerMenuPayload read(FriendlyByteBuf buf) {
        return new RequestPlayerMenuPayload(buf.readUUID());
    }

    public void handleOnServer(ServerPlayer sender) {
        if (sender.isShiftKeyDown()
                || !sender.getMainHandItem().isEmpty()
                || !sender.getOffhandItem().isEmpty()) {
            return;
        }
        Entity target = sender.server.getPlayerList().getPlayer(this.targetUuid);
        if (target == null) {
            target = sender.serverLevel().getEntity(this.targetUuid);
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
    }
}
