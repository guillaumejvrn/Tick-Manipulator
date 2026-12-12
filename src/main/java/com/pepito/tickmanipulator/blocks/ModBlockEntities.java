package com.pepito.tickmanipulator.blocks;

import com.pepito.tickmanipulator.TickManipulator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TickManipulator.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TickAcceleratorBlockEntity>> TICK_ACCELERATOR_BE =
            BLOCK_ENTITIES.register("tick_accelerator_be", () ->
                    BlockEntityType.Builder.of(
                            TickAcceleratorBlockEntity::new,
                            TickBlock.TICK_ACCELERATOR_BLOCK.get()
                    ).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
