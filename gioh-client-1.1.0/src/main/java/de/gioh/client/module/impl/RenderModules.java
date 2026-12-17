package de.gioh.client.module.impl;

import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class RenderModules {
    private RenderModules() {}

    // ------------------------------------------------------------------ Fullbright

    public static class Fullbright extends Module {
        private boolean ours;

        public Fullbright() {
            super("Fullbright", Category.RENDER, "Makes everything bright (night vision on your client only).");
        }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            MobEffectInstance cur = p.getEffect(MobEffects.NIGHT_VISION);
            if (cur == null || (ours && cur.getDuration() < 260)) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 800, 0, false, false, false));
                ours = true;
            }
        }

        @Override
        protected void onDisable() {
            Minecraft mc = mc();
            if (ours && mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
            ours = false;
        }
    }

    // ------------------------------------------------------------------ FOV-Module (Zoom / Custom FOV)

    abstract static class FovModule extends Module {
        protected final NumSetting fov;
        private boolean applied;
        private int saved = 70;

        FovModule(String name, String desc, double def, double min, double max) {
            super(name, Category.RENDER, desc);
            fov = num("FOV", def, min, max, 1);
        }

        @Override
        public void onTick(Minecraft mc) {
            int target = fov.i();
            if (!applied) {
                saved = mc.options.fov().get();
                applied = true;
            }
            if (mc.options.fov().get() != target) mc.options.fov().set(target);
        }

        @Override
        protected void onDisable() {
            if (applied) {
                mc().options.fov().set(saved);
                applied = false;
            }
        }
    }

    public static class Zoom extends FovModule {
        public Zoom() {
            super("Zoom", "Zooms in. Bind a key to switch it quickly.", 30, 30, 70);
        }
    }

    public static class CustomFov extends FovModule {
        public CustomFov() {
            super("Custom FOV", "Sets a fixed field of view; your old value returns when disabled.", 90, 30, 110);
        }
    }
}
