package com.pepito.tickmanipulator;

import com.mojang.logging.LogUtils;
import com.pepito.tickmanipulator.blocks.ModBlockEntities;
import com.pepito.tickmanipulator.blocks.TickBlock;
import com.pepito.tickmanipulator.items.TickItem;
import com.pepito.tickmanipulator.network.ModNetworking;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(TickManipulator.MODID)
public class TickManipulator {
    public static final String MODID = "tickmanipulator";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TickManipulator(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetworking::register);

        TickItem.register(modEventBus);
        TickBlock.register(modEventBus);
        ModBlockEntities.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        modEventBus.addListener(this::addCreative);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(TickBlock.TICK_ACCELERATOR_BLOCK);
            event.accept(TickItem.TICKCLOCK);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }
}
