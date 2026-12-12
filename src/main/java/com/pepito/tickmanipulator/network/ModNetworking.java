package com.pepito.tickmanipulator.network;

import com.pepito.tickmanipulator.blocks.TickAcceleratorBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(
                SetMultiplierPayload.TYPE,
                SetMultiplierPayload.STREAM_CODEC,
                ModNetworking::handleSetMultiplier
        );
    }

    private static void handleSetMultiplier(SetMultiplierPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.distanceToSqr(payload.pos().getCenter()) <= 64.0) {
                    if (player.level().getBlockEntity(payload.pos()) instanceof TickAcceleratorBlockEntity be) {
                        be.setSettings(payload.multiplier(), payload.radius());
                    }
                }
            }
        });
    }
}
