package de.gioh.client.module.impl;

import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import de.gioh.client.util.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class MovementModules {
    private MovementModules() {}

    private static boolean moving(Minecraft mc) {
        return mc.options.keyUp.isDown() || mc.options.keyDown.isDown()
                || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown();
    }

    // ------------------------------------------------------------------ Toggle Sprint

    public static class ToggleSprint extends Module {
        private final BoolSetting keepHunger = bool("Not when hungry", true);

        public ToggleSprint() {
            super("Toggle Sprint", Category.MOVEMENT, "Sprints automatically as soon as you walk forward.");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (!mc.options.keyUp.isDown() || p.isShiftKeyDown() || p.isUsingItem()) return;
            if (keepHunger.value && p.getFoodData().getFoodLevel() <= 6) return;
            if (!p.isSprinting()) p.setSprinting(true);
        }
    }

    // ------------------------------------------------------------------ Fly

    public static class Fly extends Module {
        private final NumSetting speed = num("Speed", 2.0, 0.5, 8.0, 0.5);
        private boolean applied;

        public Fly() {
            super("Fly", Category.MOVEMENT, "Lets you fly like in creative mode (many servers block this).");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().setFlyingSpeed(speed.f() * 0.05f);
            applied = true;
        }

        @Override
        protected void onDisable() {
            Minecraft mc = mc();
            if (applied && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator()) {
                mc.player.getAbilities().mayfly = false;
                mc.player.getAbilities().flying = false;
                mc.player.getAbilities().setFlyingSpeed(0.05f);
            }
            applied = false;
        }
    }

    // ------------------------------------------------------------------ Speed

    public static class Speed extends Module {
        private final NumSetting speed = num("Speed", 1.4, 1.0, 3.0, 0.1);
        private final BoolSetting onlyGround = bool("Only on ground", false);

        public Speed() {
            super("Speed", Category.MOVEMENT, "Moves you faster horizontally while you press movement keys.");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (mc.screen != null || !moving(mc)) return;
            if (onlyGround.value && !p.onGround()) return;
            double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
            double strafe = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
            double len = Math.sqrt(forward * forward + strafe * strafe);
            if (len == 0) return;
            forward /= len;
            strafe /= len;
            double yaw = Math.toRadians(p.getYRot());
            double base = 0.2873 * speed.value;
            double vx = (-Math.sin(yaw) * forward + Math.cos(yaw) * strafe) * base;
            double vz = (Math.cos(yaw) * forward + Math.sin(yaw) * strafe) * base;
            Vec3 m = p.getDeltaMovement();
            p.setDeltaMovement(vx, m.y, vz);
        }
    }

    // ------------------------------------------------------------------ Auto Walk

    public static class AutoWalk extends Module {
        public AutoWalk() {
            super("Auto Walk", Category.MOVEMENT, "Walks forward automatically until you turn it off.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen == null) mc.options.keyUp.setDown(true);
        }

        @Override
        protected void onDisable() {
            mc().options.keyUp.setDown(false);
        }
    }

    // ------------------------------------------------------------------ Auto Jump

    public static class AutoJump extends Module {
        private int hold;

        public AutoJump() {
            super("Auto Jump", Category.MOVEMENT, "Jumps automatically while you are moving on the ground.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (hold > 0) {
                if (--hold == 0) mc.options.keyJump.setDown(false);
                return;
            }
            if (mc.screen == null && mc.player.onGround() && moving(mc)) {
                mc.options.keyJump.setDown(true);
                hold = 2;
            }
        }

        @Override
        protected void onDisable() {
            hold = 0;
            mc().options.keyJump.setDown(false);
        }
    }

    // ------------------------------------------------------------------ Sneak

    public static class Sneak extends Module {
        public Sneak() {
            super("Sneak", Category.MOVEMENT, "Keeps you sneaking.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.screen == null) mc.options.keyShift.setDown(true);
        }

        @Override
        protected void onDisable() {
            mc().options.keyShift.setDown(false);
        }
    }

    // ------------------------------------------------------------------ Spider

    public static class Spider extends Module {
        private final NumSetting climb = num("Climb speed", 0.2, 0.1, 0.5, 0.05);

        public Spider() {
            super("Spider", Category.MOVEMENT, "Climb walls by walking into them.");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p.horizontalCollision && mc.options.keyUp.isDown()) {
                Vec3 m = p.getDeltaMovement();
                p.setDeltaMovement(m.x, climb.value, m.z);
            }
        }
    }

    // ------------------------------------------------------------------ Step

    public static class Step extends Module {
        private final NumSetting height = num("Height", 1.0, 0.6, 2.5, 0.1);
        private boolean applied;

        public Step() {
            super("Step", Category.MOVEMENT, "Lets you walk up taller blocks without jumping.");
        }

        @Override
        public void onTick(Minecraft mc) {
            AttributeInstance a = mc.player.getAttribute(Attributes.STEP_HEIGHT);
            if (a == null) return;
            if (a.getBaseValue() != height.value) a.setBaseValue(height.value);
            applied = true;
        }

        @Override
        protected void onDisable() {
            Minecraft mc = mc();
            if (applied && mc.player != null) {
                AttributeInstance a = mc.player.getAttribute(Attributes.STEP_HEIGHT);
                if (a != null) a.setBaseValue(0.6);
            }
            applied = false;
        }
    }

    // ------------------------------------------------------------------ No Fall

    public static class NoFall extends Module {
        private final NumSetting minFall = num("Fall distance", 2.5, 1.5, 10.0, 0.5);

        public NoFall() {
            super("No Fall", Category.MOVEMENT, "Tells the server you are on the ground to avoid fall damage.");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p.fallDistance > minFall.value && !p.isFallFlying() && !p.getAbilities().flying) {
                Compat.sendOnGround(mc);
            }
        }
    }
}
