package com.pepito.tickmanipulator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class ClientHooks {
    public static void openAcceleratorScreen(BlockPos pos, int currentMultiplier, int currentRadius) {
        Minecraft.getInstance().setScreen(new TickAcceleratorScreen(pos, currentMultiplier, currentRadius));
    }
}
