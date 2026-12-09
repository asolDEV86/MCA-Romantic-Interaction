/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Syncs whether a player is currently performing the kneeling marriage proposal pose.
 */
public record ProposalAnimationPayload(UUID playerUuid, boolean active) implements CustomPacketPayload {
    public static final Type<ProposalAnimationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "proposal_animation"));

    public static final StreamCodec<ByteBuf, ProposalAnimationPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            ProposalAnimationPayload::playerUuid,
            ByteBufCodecs.BOOL,
            ProposalAnimationPayload::active,
            ProposalAnimationPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(ProposalAnimationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleProposalAnimationClient(payload));
    }
}
