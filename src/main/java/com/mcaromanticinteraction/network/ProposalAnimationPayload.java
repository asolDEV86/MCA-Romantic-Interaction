package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record ProposalAnimationPayload(
        UUID playerUuid,
        boolean active,
        float bodyYaw,
        ItemStack ringStack
) implements FabricPacket {
    public static final PacketType<ProposalAnimationPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "proposal_animation"),
            ProposalAnimationPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerUuid);
        buf.writeBoolean(this.active);
        buf.writeFloat(this.bodyYaw);
        buf.writeItem(this.ringStack);
    }

    public static ProposalAnimationPayload read(FriendlyByteBuf buf) {
        return new ProposalAnimationPayload(buf.readUUID(), buf.readBoolean(), buf.readFloat(), buf.readItem());
    }

    public void handleOnClient() {
        InteractionTest.handleProposalAnimationClient(this);
    }
}
