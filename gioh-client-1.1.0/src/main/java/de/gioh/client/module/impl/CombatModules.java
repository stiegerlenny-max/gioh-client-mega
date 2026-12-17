package de.gioh.client.module.impl;

import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.ModeSetting;
import de.gioh.client.module.NumSetting;
import de.gioh.client.util.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class CombatModules {
    private CombatModules() {}

    // ------------------------------------------------------------------ Hilfsfunktionen

    static boolean validTarget(Minecraft mc, Entity e, boolean players, boolean mobs) {
        if (!(e instanceof LivingEntity) || e == mc.player || !e.isAlive() || e instanceof ArmorStand) return false;
        if (e instanceof Player) return players;
        return mobs;
    }

    static LivingEntity nearest(Minecraft mc, double range, boolean players, boolean mobs) {
        LocalPlayer p = mc.player;
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        AABB area = p.getBoundingBox().inflate(range);
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!validTarget(mc, e, players, mobs)) continue;
            double d = p.distanceTo(e);
            if (d <= range && d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    static int countTotems(LocalPlayer p) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(Items.TOTEM_OF_UNDYING)) n += st.getCount();
        }
        if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) n += p.getOffhandItem().getCount();
        return n;
    }

    // ------------------------------------------------------------------ Auto Totem

    public static class AutoTotem extends Module {
        private final NumSetting delay = num("Delay (ticks)", 2, 0, 10, 1);
        private int cooldown;

        public AutoTotem() {
            super("Auto Totem", Category.COMBAT, "Moves a totem from your inventory into the offhand automatically.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            LocalPlayer p = mc.player;
            if (mc.gameMode == null || p.containerMenu != p.inventoryMenu) return;
            if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
            Inventory inv = p.getInventory();
            for (int i = 0; i < 36; i++) {
                if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    int menuSlot = i < 9 ? 36 + i : i;
                    mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, menuSlot, 40, ClickType.SWAP, p);
                    cooldown = delay.i();
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Auto Inventory Totem

    public static class AutoInventoryTotem extends Module {
        private final NumSetting delay = num("Delay (ticks)", 1, 0, 10, 1);
        private int cooldown;

        public AutoInventoryTotem() {
            super("Auto Inventory Totem", Category.COMBAT, "Fills the offhand with a totem while your inventory is open.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (!(mc.screen instanceof InventoryScreen)) return;
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            LocalPlayer p = mc.player;
            if (mc.gameMode == null || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 0; i < 36; i++) {
                if (p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    int menuSlot = i < 9 ? 36 + i : i;
                    mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, menuSlot, 40, ClickType.SWAP, p);
                    cooldown = delay.i();
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Auto Clicker

    public static class AutoClicker extends Module {
        private final NumSetting cps = num("CPS", 10, 1, 20, 1);
        private final BoolSetting cooldownOnly = bool("Wait for cooldown", true);
        private long last;

        public AutoClicker() {
            super("Auto Clicker", Category.COMBAT, "Attacks repeatedly while you hold the attack key and aim at an entity.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null || !mc.options.keyAttack.isDown()) return;
            if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
            long now = System.currentTimeMillis();
            if (now - last < 1000.0 / cps.value) return;
            if (cooldownOnly.value && mc.player.getAttackStrengthScale(0.5f) < 0.95f) return;
            last = now;
            Compat.attack(mc, ehr.getEntity());
        }
    }

    // ------------------------------------------------------------------ Triggerbot

    public static class Triggerbot extends Module {
        private final BoolSetting playersOnly = bool("Players only", true);
        private final NumSetting minCharge = num("Min charge", 0.95, 0.5, 1.0, 0.05);

        public Triggerbot() {
            super("Triggerbot", Category.COMBAT, "Attacks automatically when your crosshair is on a target and the weapon is charged.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
            Entity e = ehr.getEntity();
            if (!validTarget(mc, e, true, !playersOnly.value)) return;
            if (mc.player.getAttackStrengthScale(0.5f) < minCharge.f()) return;
            Compat.attack(mc, e);
        }
    }

    // ------------------------------------------------------------------ Kill Aura

    public static class KillAura extends Module {
        private final NumSetting range = num("Range", 4.0, 2.0, 6.0, 0.1);
        private final BoolSetting players = bool("Players", true);
        private final BoolSetting mobs = bool("Mobs", false);
        private final BoolSetting rotate = bool("Rotate", true);
        private final BoolSetting needLos = bool("Line of sight", true);
        private final NumSetting minCharge = num("Min charge", 0.95, 0.5, 1.0, 0.05);

        public KillAura() {
            super("Kill Aura", Category.COMBAT, "Attacks the nearest target in range automatically.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            LocalPlayer p = mc.player;
            LivingEntity t = nearest(mc, range.value, players.value, mobs.value);
            if (t == null) return;
            if (needLos.value && !p.hasLineOfSight(t)) return;
            if (rotate.value) Compat.lookAt(p, t.getBoundingBox().getCenter());
            if (p.getAttackStrengthScale(0.5f) < minCharge.f()) return;
            Compat.attack(mc, t);
        }
    }

    // ------------------------------------------------------------------ Aim Assist

    public static class AimAssist extends Module {
        private final NumSetting range = num("Range", 5.0, 2.0, 8.0, 0.5);
        private final NumSetting fov = num("FOV", 90, 20, 180, 5);
        private final NumSetting speed = num("Speed", 6, 1, 20, 1);
        private final BoolSetting players = bool("Players only", true);
        private final BoolSetting needClick = bool("Only while attacking", true);

        public AimAssist() {
            super("Aim Assist", Category.COMBAT, "Smoothly turns your view toward the nearest target in your field of view.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            if (needClick.value && !mc.options.keyAttack.isDown()) return;
            LocalPlayer p = mc.player;
            LivingEntity best = null;
            float bestDiff = Float.MAX_VALUE;
            for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range.value))) {
                if (!validTarget(mc, e, true, !players.value) || p.distanceTo(e) > range.value) continue;
                Vec3 c = e.getBoundingBox().getCenter();
                float yawDiff = Mth.wrapDegrees(Compat.yawTo(p.getEyePosition(), c) - p.getYRot());
                if (Math.abs(yawDiff) > fov.value / 2.0 || Math.abs(yawDiff) >= bestDiff) continue;
                bestDiff = Math.abs(yawDiff);
                best = e;
            }
            if (best == null) return;
            Vec3 c = best.getBoundingBox().getCenter();
            Vec3 eye = p.getEyePosition();
            float yawDiff = Mth.wrapDegrees(Compat.yawTo(eye, c) - p.getYRot());
            float pitchDiff = Compat.pitchTo(eye, c) - p.getXRot();
            float s = speed.f();
            p.setYRot(p.getYRot() + Mth.clamp(yawDiff, -s, s));
            p.setXRot(Mth.clamp(p.getXRot() + Mth.clamp(pitchDiff, -s, s), -90f, 90f));
        }
    }

    // ------------------------------------------------------------------ Reach

    public static class Reach extends Module {
        private final NumSetting dist = num("Distance", 3.5, 3.0, 6.0, 0.1);
        private boolean applied;

        public Reach() {
            super("Reach", Category.COMBAT, "Extends your attack reach client-side (servers may reject far hits).");
        }

        @Override
        public void onTick(Minecraft mc) {
            AttributeInstance a = mc.player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
            if (a == null) return;
            if (a.getBaseValue() != dist.value) a.setBaseValue(dist.value);
            applied = true;
        }

        @Override
        protected void onDisable() {
            Minecraft mc = mc();
            if (applied && mc.player != null) {
                AttributeInstance a = mc.player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
                if (a != null) a.setBaseValue(3.0);
            }
            applied = false;
        }
    }

    // ------------------------------------------------------------------ W-Tap

    public static class WTap extends Module {
        public WTap() {
            super("W-Tap", Category.COMBAT, "Resets your sprint after each hit for extra knockback.");
        }

        @Override
        public void onAttack(Entity target) {
            Minecraft mc = mc();
            if (mc.player != null && mc.player.isSprinting()) mc.player.setSprinting(false);
        }
    }

    // ------------------------------------------------------------------ Auto Crystal

    public static class AutoCrystal extends Module {
        private final NumSetting targetRange = num("Target range", 8, 3, 12, 1);
        private final NumSetting placeDelay = num("Place delay", 3, 0, 10, 1);
        private final NumSetting breakDelay = num("Break delay", 2, 0, 10, 1);
        private final BoolSetting autoSwitch = bool("Auto switch", true);
        private int placeCd, breakCd;

        public AutoCrystal() {
            super("Auto Crystal", Category.COMBAT, "Places end crystals on obsidian next to the nearest player and breaks them.");
        }

        private static boolean base(BlockState s) {
            return s.is(Blocks.OBSIDIAN) || s.is(Blocks.BEDROCK);
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            LocalPlayer p = mc.player;
            if (placeCd > 0) placeCd--;
            if (breakCd > 0) breakCd--;

            LivingEntity target = nearest(mc, targetRange.value, true, false);
            if (target == null) return;

            // 1) Kristalle in der Naehe des Ziels zerstoeren
            if (breakCd == 0) {
                for (EndCrystal c : mc.level.getEntitiesOfClass(EndCrystal.class, p.getBoundingBox().inflate(4.5))) {
                    if (p.distanceTo(c) <= 4.5 && c.distanceTo(target) <= 7.0) {
                        Compat.attack(mc, c);
                        breakCd = breakDelay.i();
                        return;
                    }
                }
            }

            // 2) Neuen Kristall setzen
            if (placeCd > 0) return;
            InteractionHand hand = null;
            if (p.getOffhandItem().is(Items.END_CRYSTAL)) hand = InteractionHand.OFF_HAND;
            else if (p.getMainHandItem().is(Items.END_CRYSTAL)) hand = InteractionHand.MAIN_HAND;
            else if (autoSwitch.value) {
                int slot = Compat.findHotbar(p, s -> s.is(Items.END_CRYSTAL));
                if (slot >= 0) {
                    Compat.selectSlot(p, slot);
                    hand = InteractionHand.MAIN_HAND;
                }
            }
            if (hand == null) return;

            BlockPos tp = target.blockPosition();
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -2; dy <= 0; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        BlockPos pos = tp.offset(dx, dy, dz);
                        if (!base(mc.level.getBlockState(pos))) continue;
                        if (!mc.level.isEmptyBlock(pos.above()) || !mc.level.isEmptyBlock(pos.above(2))) continue;
                        Vec3 c = Vec3.atCenterOf(pos);
                        if (p.getEyePosition().distanceTo(c) > 4.5) continue;
                        double dTarget = c.distanceTo(target.position());
                        if (dTarget > 5.0 || c.distanceTo(p.position()) < 2.0) continue;
                        boolean blocked = false;
                        for (Entity e : mc.level.getEntities((Entity) null, new AABB(pos.above()))) {
                            if (!(e instanceof ItemEntity)) {
                                blocked = true;
                                break;
                            }
                        }
                        if (blocked) continue;
                        if (dTarget < bestD) {
                            bestD = dTarget;
                            best = pos;
                        }
                    }
                }
            }
            if (best == null) return;
            Compat.useBlock(mc, best, Direction.UP, Vec3.atCenterOf(best).add(0, 0.5, 0), hand);
            placeCd = placeDelay.i();
        }
    }

    // ------------------------------------------------------------------ Anchor Macro

    public static class AnchorMacro extends Module {
        private final NumSetting delay = num("Delay (ticks)", 2, 0, 10, 1);
        private final NumSetting explodeSlot = num("Explode slot", 1, 1, 9, 1);
        private int cooldown;

        public AnchorMacro() {
            super("Anchor Macro", Category.COMBAT, "Charges the anchor you look at with glowstone, then detonates it with your chosen slot.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (!(mc.hitResult instanceof BlockHitResult bhr) || mc.hitResult.getType() != HitResult.Type.BLOCK) return;
            BlockState st = mc.level.getBlockState(bhr.getBlockPos());
            if (!st.is(Blocks.RESPAWN_ANCHOR)) return;
            LocalPlayer p = mc.player;
            int charge = st.getValue(RespawnAnchorBlock.CHARGE);
            if (charge == 0) {
                int slot = Compat.findHotbar(p, s -> s.is(Items.GLOWSTONE));
                if (slot < 0) return;
                Compat.selectSlot(p, slot);
                Compat.useBlock(mc, bhr, InteractionHand.MAIN_HAND);
            } else {
                Compat.selectSlot(p, explodeSlot.i() - 1);
                Compat.useBlock(mc, bhr, InteractionHand.MAIN_HAND);
            }
            cooldown = delay.i();
        }
    }

    // ------------------------------------------------------------------ Totem Pop Quit

    public static class TotemPopQuit extends Module {
        private final NumSetting minTotems = num("Quit at totems left", 0, 0, 5, 1);
        private int last = -1;

        public TotemPopQuit() {
            super("Totem Pop Quit", Category.COMBAT, "Disconnects when you pop a totem and only few totems remain.");
        }

        @Override
        protected void onEnable() {
            last = -1;
        }

        @Override
        public void onTick(Minecraft mc) {
            int now = countTotems(mc.player);
            if (last >= 0 && now < last && now <= minTotems.i()) {
                Compat.disconnect(mc, "[GIOH] Totem Pop Quit - totems left: " + now);
                last = -1;
                return;
            }
            last = now;
        }
    }
}
