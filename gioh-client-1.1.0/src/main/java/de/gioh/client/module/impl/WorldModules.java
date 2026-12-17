package de.gioh.client.module.impl;

import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import de.gioh.client.render.EspSink;
import de.gioh.client.render.EspSource;
import de.gioh.client.util.BlockEntityIndex;
import de.gioh.client.util.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class WorldModules {
    private WorldModules() {}

    // ------------------------------------------------------------------ Sus Chunk Finder

    public static class SusChunkFinder extends Module implements EspSource {
        private final NumSetting threshold = num("Containers per chunk", 8, 2, 60, 1);
        private final BoolSetting countSpawners = bool("Count spawners", true);
        private final BoolSetting tracers = bool("Tracers", false);
        private final BoolSetting announce = bool("Chat alert", true);

        private final Set<Long> announced = new HashSet<>();
        private List<BlockEntityIndex.Entry> lastSource;
        private final Map<Long, int[]> chunks = new HashMap<>(); // {count, minX,minY,minZ, maxX,maxY,maxZ}

        public SusChunkFinder() {
            super("Sus Chunk Finder", Category.WORLD,
                    "Flags chunks with unusually many chests, barrels, shulkers, hoppers or spawners (likely bases/stashes).");
        }

        @Override
        protected void onEnable() {
            announced.clear();
        }

        private void recompute(List<BlockEntityIndex.Entry> src) {
            chunks.clear();
            for (BlockEntityIndex.Entry e : src) {
                if (e.type() == BlockEntityIndex.Type.SPAWNER && !countSpawners.value) continue;
                BlockPos p = e.pos();
                long key = ((long) (p.getX() >> 4) << 32) | ((p.getZ() >> 4) & 0xFFFFFFFFL);
                int[] c = chunks.get(key);
                if (c == null) {
                    c = new int[]{0, p.getX(), p.getY(), p.getZ(), p.getX(), p.getY(), p.getZ()};
                    chunks.put(key, c);
                }
                c[0]++;
                c[1] = Math.min(c[1], p.getX());
                c[2] = Math.min(c[2], p.getY());
                c[3] = Math.min(c[3], p.getZ());
                c[4] = Math.max(c[4], p.getX());
                c[5] = Math.max(c[5], p.getY());
                c[6] = Math.max(c[6], p.getZ());
            }
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            List<BlockEntityIndex.Entry> src = BlockEntityIndex.get(mc);
            if (src != lastSource) {
                lastSource = src;
                recompute(src);
            }
            for (Map.Entry<Long, int[]> en : chunks.entrySet()) {
                int[] c = en.getValue();
                if (c[0] < threshold.i()) continue;
                AABB box = new AABB(c[1] - 0.5, c[2] - 0.5, c[3] - 0.5, c[4] + 1.5, c[5] + 1.5, c[6] + 1.5);
                String label = "SUS " + c[0] + "x @ " + c[1] + " " + c[3];
                sink.box(box, 0xFFFFA043, label);
                if (tracers.value) sink.tracer(box.getCenter(), 0xFFFFA043);
                if (announce.value && announced.add(en.getKey())) {
                    Compat.chat(mc, "Sus chunk: " + c[0] + " containers near " + c[1] + " " + c[2] + " " + c[3]);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Player Detection

    public static class PlayerDetection extends Module implements EspSource {
        private final NumSetting range = num("Range", 128, 16, 256, 8);
        private final BoolSetting sound = bool("Sound", true);
        private final BoolSetting chat = bool("Chat alert", true);
        private final BoolSetting tracers = bool("Tracers", true);
        private final Set<UUID> known = new HashSet<>();

        public PlayerDetection() {
            super("Player Detection", Category.WORLD, "Alerts you when another player comes within range.");
        }

        @Override
        protected void onEnable() {
            known.clear();
        }

        @Override
        public void onTick(Minecraft mc) {
            Set<UUID> now = new HashSet<>();
            for (AbstractClientPlayer pl : mc.level.players()) {
                if (pl == mc.player || pl == mc.getCameraEntity()) continue;
                if (mc.player.distanceTo(pl) > range.value) continue;
                now.add(pl.getUUID());
                if (known.add(pl.getUUID())) {
                    if (chat.value) {
                        Compat.chat(mc, "Player nearby: " + pl.getName().getString() + " (" + Math.round(mc.player.distanceTo(pl))
                                + "m) at " + (int) pl.getX() + " " + (int) pl.getY() + " " + (int) pl.getZ());
                    }
                    if (sound.value) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.2f);
                }
            }
            known.retainAll(now);
        }

        @Override
        public void collect(EspSink sink, float pt) {
            Minecraft mc = mc();
            for (AbstractClientPlayer pl : mc.level.players()) {
                if (pl == mc.player || pl == mc.getCameraEntity() || !known.contains(pl.getUUID())) continue;
                Vec3 c = pl.getBoundingBox().getCenter();
                if (tracers.value) sink.tracer(c, 0xFFFF5555);
            }
        }
    }

    // ------------------------------------------------------------------ Spawner Protect

    public static class SpawnerProtect extends Module {
        private final NumSetting radius = num("Radius", 32, 8, 128, 4);
        private final BoolSetting disconnect = bool("Disconnect", true);

        public SpawnerProtect() {
            super("Spawner Protect", Category.WORLD, "Disconnects (or warns) when another player gets close to you.");
        }

        @Override
        public void onTick(Minecraft mc) {
            for (AbstractClientPlayer pl : mc.level.players()) {
                if (pl == mc.player || pl == mc.getCameraEntity()) continue;
                if (mc.player.distanceTo(pl) <= radius.value) {
                    String msg = "Spawner Protect: " + pl.getName().getString() + " came within " + radius.i() + " blocks";
                    if (disconnect.value) {
                        Compat.disconnect(mc, "[GIOH] " + msg);
                        enabled = false;
                    } else {
                        Compat.chat(mc, msg);
                    }
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ No Rain

    public static class NoRain extends Module {
        public NoRain() {
            super("No Rain", Category.WORLD, "Hides rain and thunderstorms on your client.");
        }

        @Override
        public void onTick(Minecraft mc) {
            mc.level.setRainLevel(0f);
            mc.level.setThunderLevel(0f);
        }
    }
}
