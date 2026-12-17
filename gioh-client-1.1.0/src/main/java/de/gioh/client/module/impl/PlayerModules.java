package de.gioh.client.module.impl;

import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import de.gioh.client.util.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class PlayerModules {
    private PlayerModules() {}

    // ------------------------------------------------------------------ Auto Respawn

    public static class AutoRespawn extends Module {
        private final NumSetting delay = num("Delay (ticks)", 10, 0, 60, 1);
        private int ticks;

        public AutoRespawn() {
            super("Auto Respawn", Category.PLAYER, "Respawns automatically when you die.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen instanceof DeathScreen) {
                if (++ticks >= delay.i()) {
                    mc.player.respawn();
                    ticks = 0;
                }
            } else {
                ticks = 0;
            }
        }
    }

    // ------------------------------------------------------------------ Auto Eat

    public static class AutoEat extends Module {
        private final NumSetting hunger = num("Eat below (food points)", 14, 2, 19, 1);
        private boolean eating;
        private int prevSlot = -1;

        public AutoEat() {
            super("Auto Eat", Category.PLAYER, "Eats food from your hotbar when you get hungry.");
        }

        private static boolean goodFood(ItemStack st) {
            return st.has(DataComponents.FOOD) && !st.is(Items.ROTTEN_FLESH) && !st.is(Items.SPIDER_EYE)
                    && !st.is(Items.PUFFERFISH) && !st.is(Items.POISONOUS_POTATO) && !st.is(Items.CHORUS_FRUIT);
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (mc.screen != null) return;
            if (eating) {
                if (!p.isUsingItem()) {
                    mc.options.keyUse.setDown(false);
                    if (prevSlot >= 0) Compat.selectSlot(p, prevSlot);
                    prevSlot = -1;
                    eating = false;
                } else {
                    mc.options.keyUse.setDown(true);
                }
                return;
            }
            if (p.getFoodData().getFoodLevel() > hunger.i() || !p.canEat(false)) return;
            int slot = Compat.findHotbar(p, AutoEat::goodFood);
            if (slot < 0) return;
            prevSlot = Compat.selectedSlot(p);
            Compat.selectSlot(p, slot);
            mc.options.keyUse.setDown(true);
            eating = true;
        }

        @Override
        protected void onDisable() {
            if (eating) {
                Minecraft mc = mc();
                mc.options.keyUse.setDown(false);
                if (mc.player != null && prevSlot >= 0) Compat.selectSlot(mc.player, prevSlot);
            }
            eating = false;
            prevSlot = -1;
        }
    }

    // ------------------------------------------------------------------ Auto Tool

    public static class AutoTool extends Module {
        private final BoolSetting switchBack = bool("Switch back", true);
        private int prev = -1;

        public AutoTool() {
            super("Auto Tool", Category.PLAYER, "Selects the fastest tool in your hotbar while you mine.");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            boolean mining = mc.screen == null && mc.options.keyAttack.isDown()
                    && mc.hitResult instanceof BlockHitResult && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if (mining) {
                BlockState st = mc.level.getBlockState(((BlockHitResult) mc.hitResult).getBlockPos());
                int cur = Compat.selectedSlot(p);
                float bestSpeed = p.getInventory().getItem(cur).getDestroySpeed(st);
                int best = -1;
                for (int i = 0; i < 9; i++) {
                    float s = p.getInventory().getItem(i).getDestroySpeed(st);
                    if (s > bestSpeed + 0.01f) {
                        bestSpeed = s;
                        best = i;
                    }
                }
                if (best >= 0) {
                    if (prev < 0) prev = cur;
                    Compat.selectSlot(p, best);
                }
            } else if (prev >= 0) {
                if (switchBack.value) Compat.selectSlot(p, prev);
                prev = -1;
            }
        }
    }

    // ------------------------------------------------------------------ Auto Replenish

    public static class AutoReplenish extends Module {
        private final NumSetting below = num("Refill below", 8, 1, 32, 1);
        private final NumSetting delay = num("Delay (ticks)", 5, 1, 20, 1);
        private int cooldown;

        public AutoReplenish() {
            super("Auto Replenish", Category.PLAYER, "Refills hotbar stacks from your inventory when they run low.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            LocalPlayer p = mc.player;
            if (mc.gameMode == null || p.containerMenu != p.inventoryMenu) return;
            for (int h = 0; h < 9; h++) {
                ItemStack hot = p.getInventory().getItem(h);
                if (hot.isEmpty() || !hot.isStackable() || hot.getCount() >= hot.getMaxStackSize() || hot.getCount() > below.i()) continue;
                for (int i = 9; i < 36; i++) {
                    ItemStack st = p.getInventory().getItem(i);
                    if (!st.isEmpty() && ItemStack.isSameItemSameComponents(hot, st)) {
                        mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, i, 0, ClickType.QUICK_MOVE, p);
                        cooldown = delay.i();
                        return;
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Anti AFK

    public static class AntiAfk extends Module {
        private final NumSetting interval = num("Interval (seconds)", 30, 5, 120, 5);
        private int ticks;
        private int jumpTicks;
        private boolean flip;

        public AntiAfk() {
            super("Anti AFK", Category.PLAYER, "Jumps and turns regularly so you are not flagged as AFK.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen != null) return;
            if (jumpTicks > 0) {
                mc.options.keyJump.setDown(true);
                if (--jumpTicks == 0) mc.options.keyJump.setDown(false);
                return;
            }
            if (++ticks >= interval.i() * 20) {
                ticks = 0;
                jumpTicks = 3;
                flip = !flip;
                mc.player.setYRot(mc.player.getYRot() + (flip ? 20f : -20f));
            }
        }

        @Override
        protected void onDisable() {
            jumpTicks = 0;
            ticks = 0;
            mc().options.keyJump.setDown(false);
        }
    }
}
