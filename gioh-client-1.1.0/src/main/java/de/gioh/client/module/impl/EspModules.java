package de.gioh.client.module.impl;

import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.ModeSetting;
import de.gioh.client.module.NumSetting;
import de.gioh.client.render.EspSink;
import de.gioh.client.render.EspSource;
import de.gioh.client.util.BlockEntityIndex;
import de.gioh.client.util.Colors;
import de.gioh.client.util.Projector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class EspModules {
    private EspModules() {}

    private static AABB interpolated(Entity e, float pt) {
        double k = pt - 1.0;
        return e.getBoundingBox().move((e.getX() - e.xo) * k, (e.getY() - e.yo) * k, (e.getZ() - e.zo) * k);
    }

    // ------------------------------------------------------------------ Entity ESP

    public static class EntityEsp extends Module implements EspSource {
        private final NumSetting range = num("Range", 96, 16, 256, 8);
        private final BoolSetting players = bool("Players", true);
        private final BoolSetting hostile = bool("Hostile mobs", true);
        private final BoolSetting passive = bool("Animals", false);
        private final BoolSetting items = bool("Items", false);
        private final BoolSetting crystals = bool("End crystals", true);
        private final BoolSetting names = bool("Names", true);
        private final BoolSetting tracers = bool("Tracers (players)", false);
        private final ModeSetting color = mode("Player color", 0, Colors.NAMES);

        public EntityEsp() {
            super("ESP", Category.RENDER, "Draws boxes around players, mobs, items and crystals through walls.");
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == mc.player || e == mc.getCameraEntity()) continue;
                if (mc.player.distanceTo(e) > range.value) continue;
                int col;
                if (e instanceof Player) {
                    if (!players.value) continue;
                    col = Colors.get(color.index);
                } else if (e instanceof Enemy) {
                    if (!hostile.value) continue;
                    col = 0xFFFF5555;
                } else if (e instanceof Animal) {
                    if (!passive.value) continue;
                    col = 0xFF55FF77;
                } else if (e instanceof ItemEntity) {
                    if (!items.value) continue;
                    col = 0xFF22D3EE;
                } else if (e instanceof EndCrystal) {
                    if (!crystals.value) continue;
                    col = 0xFFFF77C8;
                } else {
                    continue;
                }
                String label = null;
                if (names.value) {
                    label = e.getName().getString();
                    if (e instanceof LivingEntity le) label += " " + Math.round(le.getHealth());
                }
                sink.box(interpolated(e, pt), col, label);
                if (tracers.value && e instanceof Player) sink.tracer(e.getBoundingBox().getCenter(), col);
            }
        }
    }

    // ------------------------------------------------------------------ Nametags

    public static class Nametags extends Module implements EspSource {
        private final NumSetting range = num("Range", 128, 16, 256, 8);
        private final BoolSetting health = bool("Health", true);
        private final BoolSetting distance = bool("Distance", true);

        public Nametags() {
            super("Nametags", Category.RENDER, "Shows name, health and distance above players, even far away.");
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            for (Player p : mc.level.players()) {
                if (p == mc.player || p == mc.getCameraEntity()) continue;
                double d = mc.player.distanceTo(p);
                if (d > range.value) continue;
                StringBuilder sb = new StringBuilder(p.getName().getString());
                if (health.value) sb.append(' ').append(Math.round(p.getHealth() + p.getAbsorptionAmount())).append(" HP");
                if (distance.value) sb.append("  ").append(Math.round(d)).append('m');
                AABB b = interpolated(p, pt);
                sink.label(new Vec3((b.minX + b.maxX) / 2, b.maxY + 0.45, (b.minZ + b.maxZ) / 2), sb.toString(), 0xFFFFFFFF);
            }
        }
    }

    // ------------------------------------------------------------------ Storage ESP

    public static class StorageEsp extends Module implements EspSource {
        private final NumSetting range = num("Range", 128, 16, 256, 8);
        private final BoolSetting chests = bool("Chests", true);
        private final BoolSetting barrels = bool("Barrels", true);
        private final BoolSetting shulkers = bool("Shulker boxes", true);
        private final BoolSetting ender = bool("Ender chests", true);
        private final BoolSetting hoppers = bool("Hoppers", false);
        private final BoolSetting furnaces = bool("Furnaces", false);
        private final BoolSetting dispensers = bool("Dispensers/Droppers", false);
        private final BoolSetting tracers = bool("Tracers", false);

        public StorageEsp() {
            super("Storage ESP", Category.RENDER, "Highlights chests, barrels, shulkers and more through walls.");
        }

        private boolean wants(BlockEntityIndex.Type t) {
            switch (t) {
                case CHEST: return chests.value;
                case BARREL: return barrels.value;
                case SHULKER: return shulkers.value;
                case ENDER_CHEST: return ender.value;
                case HOPPER: return hoppers.value;
                case FURNACE: return furnaces.value;
                case DISPENSER: return dispensers.value;
                default: return false;
            }
        }

        private static int colorOf(BlockEntityIndex.Type t) {
            switch (t) {
                case CHEST: return 0xFFFFA043;
                case BARREL: return 0xFFD98A4B;
                case SHULKER: return 0xFFFF77C8;
                case ENDER_CHEST: return 0xFFA855F7;
                default: return 0xFFBBBBBB;
            }
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            for (BlockEntityIndex.Entry e : BlockEntityIndex.get(mc)) {
                if (!wants(e.type())) continue;
                BlockPos p = e.pos();
                if (Projector.distance(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) > range.value) continue;
                int col = colorOf(e.type());
                sink.box(new AABB(p), col, null);
                if (tracers.value) sink.tracer(Vec3.atCenterOf(p), col);
            }
        }
    }

    // ------------------------------------------------------------------ Spawner ESP

    public static class SpawnerEsp extends Module implements EspSource {
        private final NumSetting range = num("Range", 192, 16, 256, 8);
        private final BoolSetting tracers = bool("Tracers", true);
        private final ModeSetting color = mode("Color", 0, Colors.NAMES);
        private final java.util.Set<BlockPos> announced = new java.util.HashSet<>();

        public SpawnerEsp() {
            super("Spawner ESP", Category.RENDER, "Highlights mob spawners through walls.");
        }

        @Override
        protected void onEnable() {
            announced.clear();
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            int col = Colors.get(color.index);
            for (BlockEntityIndex.Entry e : BlockEntityIndex.get(mc)) {
                if (e.type() != BlockEntityIndex.Type.SPAWNER) continue;
                BlockPos p = e.pos();
                double d = Projector.distance(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5);
                if (d > range.value) continue;
                sink.box(new AABB(p), col, "Spawner " + Math.round(d) + "m");
                if (tracers.value) sink.tracer(Vec3.atCenterOf(p), col);
                if (announced.add(p)) {
                    de.gioh.client.util.Compat.chat(mc, "Spawner: " + p.getX() + " " + p.getY() + " " + p.getZ());
                }
            }
        }
    }

    // ------------------------------------------------------------------ Block-Scan-Basis

    record Hit(BlockPos pos, int color) {}

    /** Scannt reihum einen Wuerfel um den Spieler (mehrere Ticks pro Durchlauf) und zeichnet die Treffer. */
    abstract static class ScanEsp extends Module implements EspSource {
        private static final int BUDGET = 20000;
        protected final NumSetting radius;
        protected final NumSetting range;
        private BlockPos origin;
        private int idx, total, side, scanR;
        private List<Hit> building = new ArrayList<>();
        private volatile List<Hit> results = new ArrayList<>();

        ScanEsp(String name, String desc, double defRadius) {
            super(name, Category.RENDER, desc);
            radius = num("Scan radius", defRadius, 8, 64, 4);
            range = num("Draw range", 64, 8, 128, 4);
        }

        protected abstract int test(ClientLevel level, BlockPos pos, BlockState state);

        protected AABB box(BlockPos pos) {
            return new AABB(pos);
        }

        @Override
        public void onTick(Minecraft mc) {
            ClientLevel level = mc.level;
            if (idx >= total) {
                if (origin != null) results = building;
                building = new ArrayList<>();
                origin = mc.player.blockPosition();
                scanR = radius.i();
                side = 2 * scanR + 1;
                total = side * side * side;
                idx = 0;
            }
            int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            int budget = BUDGET;
            while (budget-- > 0 && idx < total) {
                int i = idx++;
                int dx = i % side - scanR;
                int dz = (i / side) % side - scanR;
                int dy = i / (side * side) - scanR;
                mp.set(ox + dx, oy + dy, oz + dz);
                BlockState st = level.getBlockState(mp);
                int col = test(level, mp, st);
                if (col != 0) building.add(new Hit(mp.immutable(), col));
            }
        }

        @Override
        protected void onDisable() {
            results = new ArrayList<>();
            building = new ArrayList<>();
            idx = 0;
            total = 0;
            origin = null;
        }

        @Override
        public void collect(EspSink sink, float pt) {
            for (Hit h : results) {
                BlockPos p = h.pos();
                if (Projector.distance(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) > range.value) continue;
                sink.box(box(p), h.color(), null);
            }
        }
    }

    // ------------------------------------------------------------------ Block ESP

    public static class BlockEsp extends ScanEsp {
        private final BoolSetting diamond = bool("Diamond", true);
        private final BoolSetting debris = bool("Ancient Debris", true);
        private final BoolSetting emerald = bool("Emerald", false);
        private final BoolSetting gold = bool("Gold", false);
        private final BoolSetting iron = bool("Iron", false);
        private final BoolSetting redstone = bool("Redstone", false);
        private final BoolSetting lapis = bool("Lapis", false);
        private final BoolSetting coal = bool("Coal", false);

        public BlockEsp() {
            super("Block ESP", "Highlights chosen ores (incl. deepslate and Ancient Debris) through walls.", 24);
        }

        @Override
        protected int test(ClientLevel level, BlockPos pos, BlockState state) {
            Block b = state.getBlock();
            if (diamond.value && (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE)) return 0xFF22D3EE;
            if (debris.value && b == Blocks.ANCIENT_DEBRIS) return 0xFFA855F7;
            if (emerald.value && (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE)) return 0xFF55FF77;
            if (gold.value && (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE)) return 0xFFFFE155;
            if (iron.value && (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE)) return 0xFFFFA043;
            if (redstone.value && (b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE)) return 0xFFFF5555;
            if (lapis.value && (b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE)) return 0xFF5588FF;
            if (coal.value && (b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE)) return 0xFF999999;
            return 0;
        }
    }

    // ------------------------------------------------------------------ Hole ESP

    public static class HoleEsp extends ScanEsp {
        public HoleEsp() {
            super("Hole ESP", "Marks safe 1x1 holes (bedrock = green, obsidian = yellow).", 16);
        }

        private static boolean bedrock(BlockState s) {
            return s.is(Blocks.BEDROCK);
        }

        private static boolean safe(BlockState s) {
            return s.is(Blocks.BEDROCK) || s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN)
                    || s.is(Blocks.RESPAWN_ANCHOR) || s.is(Blocks.NETHERITE_BLOCK);
        }

        @Override
        protected int test(ClientLevel level, BlockPos pos, BlockState state) {
            if (!state.isAir()) return 0;
            BlockState below = level.getBlockState(pos.below());
            if (!safe(below)) return 0;
            if (!level.getBlockState(pos.above()).isAir()) return 0;
            boolean allBedrock = bedrock(below);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState s = level.getBlockState(pos.relative(d));
                if (!safe(s)) return 0;
                if (!bedrock(s)) allBedrock = false;
            }
            return allBedrock ? 0xFF55FF77 : 0xFFFFE155;
        }

        @Override
        protected AABB box(BlockPos pos) {
            return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 0.15, pos.getZ() + 1);
        }
    }

    // ------------------------------------------------------------------ Nether Portal ESP

    public static class PortalEsp extends ScanEsp {
        public PortalEsp() {
            super("Nether Portal ESP", "Highlights nether portals through walls.", 32);
        }

        @Override
        protected int test(ClientLevel level, BlockPos pos, BlockState state) {
            return state.is(Blocks.NETHER_PORTAL) ? 0xFFA855F7 : 0;
        }
    }
}
