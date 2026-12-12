package com.pepito.tickmanipulator.items;

import com.pepito.tickmanipulator.TickManipulator;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class TickItem {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TickManipulator.MODID);

    public static final DeferredItem<Item> TICKCLOCK = ITEMS.register("tickclock",
            () -> new Item(new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
