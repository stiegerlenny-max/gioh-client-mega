package de.gioh.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

/** Sammelt alle Block-Entities (Kisten, Spawner ...) der geladenen Chunks; wird alle 10 Ticks erneuert. */
public final class BlockEntityIndex {
    private BlockEntityIndex() {}

    public enum Type { CHEST, BARREL, SHULKER, ENDER_CHEST, HOPPER, FURNACE, DISPENSER, SPAWNER }

    public record Entry(BlockPos pos, Type type) {}

    private static long stamp = Long.MIN_VALUE;
    private static List<Entry> entries = List.of();

    public static List<Entry> get(Minecraft mc) {
        if (mc.level == null || mc.player == null) return List.of();
        long t = mc.level.getGameTime();
        if (t < stamp || t - stamp >= 10) {
            rebuild(mc);
            stamp = t;
        }
        return entries;
    }

    private static Type classify(BlockEntity be) {
        if (be instanceof ChestBlockEntity) return Type.CHEST;
        if (be instanceof BarrelBlockEntity) return Type.BARREL;
        if (be instanceof ShulkerBoxBlockEntity) return Type.SHULKER;
        if (be instanceof EnderChestBlockEntity) return Type.ENDER_CHEST;
        if (be instanceof HopperBlockEntity) return Type.HOPPER;
        if (be instanceof AbstractFurnaceBlockEntity) return Type.FURNACE;
        if (be instanceof DispenserBlockEntity) return Type.DISPENSER;
        if (be instanceof SpawnerBlockEntity) return Type.SPAWNER;
        return null;
    }

    private static void rebuild(Minecraft mc) {
        List<Entry> out = new ArrayList<>();
        int rd = Math.max(2, Math.min(24, mc.options.getEffectiveRenderDistance()));
        BlockPos pp = mc.player.blockPosition();
        int pcx = pp.getX() >> 4, pcz = pp.getZ() >> 4;
        for (int cx = pcx - rd; cx <= pcx + rd; cx++) {
            for (int cz = pcz - rd; cz <= pcz + rd; cz++) {
                LevelChunk ch = mc.level.getChunk(cx, cz);
                if (ch == null || ch.isEmpty()) continue;
                for (BlockEntity be : ch.getBlockEntities().values()) {
                    Type t = classify(be);
                    if (t != null) out.add(new Entry(be.getBlockPos(), t));
                }
            }
        }
        entries = out;
    }
}
