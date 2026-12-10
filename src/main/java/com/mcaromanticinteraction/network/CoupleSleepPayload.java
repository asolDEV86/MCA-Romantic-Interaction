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
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CoupleSleepPayload(
        UUID player1Uuid,
        UUID player2Uuid,
        BlockPos bedPos,
        Direction bedFacing,
        boolean active,
        int sleepTicks,
        int maxSleepTicks
) implements CustomPacketPayload {
    public static final Type<CoupleSleepPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "couple_sleep"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CoupleSleepPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public CoupleSleepPayload decode(RegistryFriendlyByteBuf buf) {
                    UUID p1 = UUIDUtil.STREAM_CODEC.decode(buf);
                    UUID p2 = UUIDUtil.STREAM_CODEC.decode(buf);
                    BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                    Direction facing = Direction.from2DDataValue(buf.readVarInt());
                    boolean active = buf.readBoolean();
                    int ticks = buf.readVarInt();
                    int maxTicks = buf.readVarInt();
                    return new CoupleSleepPayload(p1, p2, pos, facing, active, ticks, maxTicks);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, CoupleSleepPayload payload) {
                    UUIDUtil.STREAM_CODEC.encode(buf, payload.player1Uuid());
                    UUIDUtil.STREAM_CODEC.encode(buf, payload.player2Uuid());
                    BlockPos.STREAM_CODEC.encode(buf, payload.bedPos());
                    buf.writeVarInt(payload.bedFacing().get2DDataValue());
                    buf.writeBoolean(payload.active());
                    buf.writeVarInt(payload.sleepTicks());
                    buf.writeVarInt(payload.maxSleepTicks());
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CoupleSleepPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleCoupleSleepClient(payload));
    }
}
