package com.pepito.tickmanipulator.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TickAcceleratorBlockEntity extends BlockEntity {

    // Limite de sécurité (35 ms par tick) pour éviter le crash Watchdog
    private static final long MAX_TICK_NANOS = 35_000_000L;

    private int multiplier = 1;
    private int radius = 1;

    public TickAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TICK_ACCELERATOR_BE.get(), pos, state);
    }

    public int getMultiplier() {
        return multiplier;
    }

    public int getRadius() {
        return radius;
    }

    public void setSettings(int multiplier, int radius) {
        this.multiplier = Math.clamp(multiplier, 1, 1_000_000);
        this.radius = Math.clamp(radius, 1, 16);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @SuppressWarnings("unchecked")
    public static void tick(Level level, BlockPos pos, BlockState state, TickAcceleratorBlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel) || blockEntity.multiplier <= 1) {
            return;
        }

        long deadline = System.nanoTime() + MAX_TICK_NANOS;
        int extraTicks = blockEntity.multiplier - 1;
        int r = blockEntity.radius;

        // =========================================================================
        // 1. ENTITÉS (mobs, animaux, villageois, items, projectiles, wagonnets...)
        // =========================================================================
        AABB area = new AABB(pos).inflate(r);
        List<Entity> entities = serverLevel.getEntitiesOfClass(
                Entity.class,
                area,
                entity -> !(entity instanceof Player) && entity.isAlive() && !entity.isPassenger()
        );

        for (Entity entity : entities) {
            for (int i = 0; i < extraTicks; i++) {
                if (!entity.isAlive()) {
                    break;
                }
                entity.tick();
                if ((i & 31) == 0 && System.nanoTime() > deadline) {
                    return;
                }
            }
        }

        // Files de propagation pour les fluides et la redstone
        ArrayDeque<BlockPos> fluidQueue = new ArrayDeque<>();
        Set<BlockPos> queuedFluids = new HashSet<>();

        ArrayDeque<BlockPos> scheduledBlockQueue = new ArrayDeque<>();
        Set<BlockPos> queuedBlocks = new HashSet<>();

        // =========================================================================
        // 2. SCAN DE LA ZONE (machines, plantes et détection des fluides/redstone)
        // =========================================================================
        for (BlockPos mutablePos : BlockPos.betweenClosed(
                pos.offset(-r, -r, -r),
                pos.offset(r, r, r))) {

            if (mutablePos.equals(pos)) {
                continue;
            }

            if (System.nanoTime() > deadline) {
                return;
            }

            BlockPos targetPos = mutablePos.immutable();
            BlockState targetState = serverLevel.getBlockState(targetPos);

            // Détecte les fluides actifs (eau, lave)
            FluidState fluidState = targetState.getFluidState();
            if (!fluidState.isEmpty() && serverLevel.getFluidTicks().hasScheduledTick(targetPos, fluidState.getType())) {
                if (queuedFluids.add(targetPos)) {
                    fluidQueue.add(targetPos);
                }
            }

            if (targetState.isAir()) {
                continue;
            }

            // A. Machines et inventaires actifs (fours, alambics, entonnoirs, mods...)
            BlockEntity targetBE = serverLevel.getBlockEntity(targetPos);
            if (targetBE != null && !(targetBE instanceof TickAcceleratorBlockEntity)) {
                BlockEntityTicker<BlockEntity> ticker =
                        (BlockEntityTicker<BlockEntity>) targetState.getTicker(serverLevel, targetBE.getType());
                if (ticker != null) {
                    for (int i = 0; i < extraTicks; i++) {
                        ticker.tick(serverLevel, targetPos, targetState, targetBE);
                        if ((i & 63) == 0 && System.nanoTime() > deadline) {
                            return;
                        }
                    }
                }
            }

            // B. Plantes, cultures, arbres, herbe, oxydation du cuivre, fonte de glace...
            if (targetState.isRandomlyTicking()) {
                for (int i = 0; i < extraTicks; i++) {
                    BlockState current = serverLevel.getBlockState(targetPos);
                    if (!current.isRandomlyTicking()) {
                        break;
                    }
                    current.randomTick(serverLevel, targetPos, serverLevel.random);
                    if ((i & 63) == 0 && System.nanoTime() > deadline) {
                        return;
                    }
                }
            }

            // C. Détecte les blocs à tick programmé (redstone, répéteurs, sable...)
            if (serverLevel.getBlockTicks().hasScheduledTick(targetPos, targetState.getBlock())) {
                if (queuedBlocks.add(targetPos)) {
                    scheduledBlockQueue.add(targetPos);
                }
            }
        }

        // =========================================================================
        // 3. PROPAGATION DES FLUIDES (eau et lave s'étalent en chaîne)
        // =========================================================================
        int maxFluidSteps = extraTicks * 16;
        int fluidSteps = 0;

        while (!fluidQueue.isEmpty() && fluidSteps < maxFluidSteps) {
            if ((fluidSteps & 31) == 0 && System.nanoTime() > deadline) {
                return;
            }

            BlockPos fPos = fluidQueue.poll();
            queuedFluids.remove(fPos);
            fluidSteps++;

            FluidState currentFluid = serverLevel.getFluidState(fPos);
            if (currentFluid.isEmpty()) {
                continue;
            }

            currentFluid.tick(serverLevel, fPos);

            // Ajoute les voisins où l'eau vient de se répandre (tant qu'on reste dans le rayon)
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = fPos.relative(dir);
                if (isWithinRadius(pos, neighbor, r)) {
                    FluidState neighborFluid = serverLevel.getFluidState(neighbor);
                    if (!neighborFluid.isEmpty()
                            && serverLevel.getFluidTicks().hasScheduledTick(neighbor, neighborFluid.getType())
                            && queuedFluids.add(neighbor)) {
                        fluidQueue.add(neighbor);
                    }
                }
            }
        }

        // =========================================================================
        // 4. PROPAGATION DES TICKS PROGRAMMÉS (chaînes de redstone, pistons, sable)
        // =========================================================================
        int maxBlockSteps = extraTicks * 16;
        int blockSteps = 0;

        while (!scheduledBlockQueue.isEmpty() && blockSteps < maxBlockSteps) {
            if ((blockSteps & 31) == 0 && System.nanoTime() > deadline) {
                return;
            }

            BlockPos bPos = scheduledBlockQueue.poll();
            queuedBlocks.remove(bPos);
            blockSteps++;

            BlockState current = serverLevel.getBlockState(bPos);
            if (current.isAir()) {
                continue;
            }

            current.tick(serverLevel, bPos, serverLevel.random);

            for (Direction dir : Direction.values()) {
                BlockPos neighbor = bPos.relative(dir);
                if (isWithinRadius(pos, neighbor, r)) {
                    BlockState neighborState = serverLevel.getBlockState(neighbor);
                    if (!neighborState.isAir()
                            && serverLevel.getBlockTicks().hasScheduledTick(neighbor, neighborState.getBlock())
                            && queuedBlocks.add(neighbor)) {
                        scheduledBlockQueue.add(neighbor);
                    }
                }
            }
        }
    }

    private static boolean isWithinRadius(BlockPos center, BlockPos target, int radius) {
        return Math.abs(target.getX() - center.getX()) <= radius
                && Math.abs(target.getY() - center.getY()) <= radius
                && Math.abs(target.getZ() - center.getZ()) <= radius;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Multiplier", multiplier);
        tag.putInt("Radius", radius);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Multiplier")) {
            multiplier = tag.getInt("Multiplier");
        }
        if (tag.contains("Radius")) {
            radius = tag.getInt("Radius");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
