package de.gioh.client;

import de.gioh.client.gui.KeyNames;
import de.gioh.client.module.BoolSetting;
import de.gioh.client.module.Module;
import de.gioh.client.module.ModeSetting;
import de.gioh.client.module.NumSetting;
import de.gioh.client.module.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Einstellungen und Tastenbelegung eines einzelnen Moduls. */
public final class ModuleSettingsScreen extends Screen {
    private static final int ROWS = 6;
    private final Module module;
    private final Screen parent;
    private int scroll;
    private boolean capturing;
    private boolean armed; // erst Taste loslassen, dann neue Taste erfassen
    private final boolean[] prev = new boolean[GLFW.GLFW_KEY_LAST + 1];

    public ModuleSettingsScreen(Module module, Screen parent) {
        super(Component.literal(module.name));
        this.module = module;
        this.parent = parent;
    }

    private int left() { return Math.max(8, (width - 420) / 2); }
    private int top() { return Math.max(8, (height - 330) / 2); }

    @Override protected void init() { rebuild(); }

    private void rebuild() {
        clearWidgets();
        int l = left(), t = top();
        int y = t + 70;
        int n = module.settings.size();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, n - ROWS)));
        for (int i = scroll; i < Math.min(n, scroll + ROWS); i++) {
            Setting s = module.settings.get(i);
            int yy = y + (i - scroll) * 30;
            if (s instanceof BoolSetting b) {
                addRenderableWidget(Button.builder(Component.literal(b.value ? "ON" : "OFF"), x -> { b.value = !b.value; changed(); })
                        .bounds(l + 290, yy, 110, 22).build());
            } else if (s instanceof NumSetting ns) {
                addRenderableWidget(Button.builder(Component.literal("−"), x -> { ns.set(ns.value - ns.step); changed(); })
                        .bounds(l + 290, yy, 28, 22).build());
                addRenderableWidget(Button.builder(Component.literal("+"), x -> { ns.set(ns.value + ns.step); changed(); })
                        .bounds(l + 372, yy, 28, 22).build());
            } else if (s instanceof ModeSetting ms) {
                addRenderableWidget(Button.builder(Component.literal("◀"), x -> { ms.prev(); changed(); })
                        .bounds(l + 290, yy, 28, 22).build());
                addRenderableWidget(Button.builder(Component.literal("▶"), x -> { ms.next(); changed(); })
                        .bounds(l + 372, yy, 28, 22).build());
            }
        }
        if (n > ROWS) {
            addRenderableWidget(Button.builder(Component.literal("▲"), x -> { scroll--; rebuild(); }).bounds(l + 404, y, 12, 22).build());
            addRenderableWidget(Button.builder(Component.literal("▼"), x -> { scroll++; rebuild(); }).bounds(l + 404, y + 30, 12, 22).build());
        }
        addRenderableWidget(Button.builder(Component.literal(capturing ? "Press a key... (Esc = cancel)" : "Keybind: " + KeyNames.of(module.key)),
                x -> { capturing = true; armed = false; rebuild(); }).bounds(l + 20, t + 270, 230, 24).build());
        addRenderableWidget(Button.builder(Component.literal("Clear"), x -> { module.key = -1; capturing = false; changed(); })
                .bounds(l + 256, t + 270, 60, 24).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), x -> { boolean e = module.enabled; module.resetToDefaults(); if (e) module.setEnabled(false); changed(); })
                .bounds(l + 322, t + 270, 78, 24).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), x -> onClose()).bounds(l + 20, t + 300, 100, 22).build());
    }

    private void changed() {
        GiohModules.markDirty();
        rebuild();
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (module.settings.size() > ROWS) { scroll -= (int) Math.signum(sy); rebuild(); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override public void tick() {
        if (!capturing) return;
        long win = GLFW.glfwGetCurrentContext();
        if (win == 0) return;
        if (!armed) { // alle Tasten muessen einmal losgelassen sein
            boolean any = false;
            for (int k = 32; k <= GLFW.GLFW_KEY_LAST; k++) if (GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS) { any = true; break; }
            armed = !any;
            return;
        }
        for (int k = 32; k <= GLFW.GLFW_KEY_LAST; k++) {
            if (GLFW.glfwGetKey(win, k) != GLFW.GLFW_PRESS) continue;
            capturing = false;
            if (k == GLFW.GLFW_KEY_ESCAPE) { rebuild(); return; }
            if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) module.key = -1;
            else if (k == GLFW.GLFW_KEY_LEFT_BRACKET) { rebuild(); return; } // GUI-Taste ist reserviert
            else module.key = k;
            changed();
            return;
        }
    }

    @Override public boolean shouldCloseOnEsc() { return !capturing; }

    @Override public void onClose() {
        GiohModules.markDirty();
        minecraft.setScreen(parent);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        int l = left(), t = top(), accent = GiohClient.SETTINGS.accentColor;
        g.fill(l - 3, t - 3, l + 423, t + 333, 0x99000000);
        g.fill(l, t, l + 420, t + 330, 0xF20C0B12);
        g.fill(l, t, l + 420, t + 3, accent);
        g.drawString(font, module.name.toUpperCase(Locale.ROOT), l + 20, t + 18, accent, false);
        String d = module.description;
        while (font.width(d) > 380 && d.length() > 4) d = d.substring(0, d.length() - 4) + "...";
        g.drawString(font, d, l + 20, t + 36, 0xFF918A9E, false);
        g.fill(l + 20, t + 58, l + 400, t + 59, 0xFF30283A);
        if (module.settings.isEmpty()) g.drawString(font, "This module has no settings.", l + 20, t + 80, 0xFFBDB6C9, false);
        int y = t + 70;
        for (int i = scroll; i < Math.min(module.settings.size(), scroll + ROWS); i++) {
            Setting s = module.settings.get(i);
            int yy = y + (i - scroll) * 30;
            g.drawString(font, s.name, l + 20, yy + 7, 0xFFF1EDF8, false);
            if (!(s instanceof BoolSetting)) {
                String v = s.valueText();
                g.drawString(font, v, l + 345 - font.width(v) / 2, yy + 7, 0xFFFFFFFF, false);
            }
        }
        super.render(g, mouseX, mouseY, delta);
    }
}
