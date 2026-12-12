package com.pepito.tickmanipulator.network;

import com.pepito.tickmanipulator.TickManipulator;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SetMultiplierPayload(BlockPos pos, int multiplier, int radius) implements CustomPacketPayload {

    public static final Type<SetMultiplierPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TickManipulator.MODID, "set_multiplier"));

    public static final StreamCodec<ByteBuf, SetMultiplierPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetMultiplierPayload::pos,
            ByteBufCodecs.VAR_INT, SetMultiplierPayload::multiplier,
            ByteBufCodecs.VAR_INT, SetMultiplierPayload::radius,
            SetMultiplierPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
