package de.gioh.client.render;

import de.gioh.client.GiohModules;
import de.gioh.client.module.Module;
import de.gioh.client.util.Projector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet alle ESP-Formen als 2D-Overlay (durch Waende sichtbar). */
public final class EspRenderer implements EspSink {
    private static final EspRenderer INSTANCE = new EspRenderer();
    private GuiGraphics g;
    private Minecraft mc;
    private int boxes;
    private int tracers;

    private EspRenderer() {}

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if (!Projector.begin(mc, pt)) return;
        INSTANCE.g = graphics;
        INSTANCE.mc = mc;
        INSTANCE.boxes = 0;
        INSTANCE.tracers = 0;
        for (Module m : GiohModules.ALL) {
            if (m.enabled && m instanceof EspSource) {
                try {
                    ((EspSource) m).collect(INSTANCE, pt);
                } catch (Throwable t) {
                    m.fail(t);
                }
            }
        }
        INSTANCE.g = null;
    }

    private static int alpha(int argb, int a) {
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    @Override
    public void box(AABB box, int color, String label) {
        if (g == null || boxes >= 500) return;
        int[] r = Projector.rect(box);
        if (r == null) return;
        boxes++;
        int x0 = r[0], y0 = r[1], x1 = Math.max(r[2], r[0] + 2), y1 = Math.max(r[3], r[1] + 2);
        g.fill(x0, y0, x1, y1, alpha(color, 0x26));
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
        if (label != null) {
            int w = mc.font.width(label);
            int lx = (x0 + x1) / 2 - w / 2;
            g.fill(lx - 2, y0 - 12, lx + w + 2, y0 - 1, 0x99000000);
            g.drawString(mc.font, label, lx, y0 - 10, color, false);
        }
    }

    @Override
    public void label(Vec3 pos, String text, int color) {
        if (g == null || boxes >= 500) return;
        double[] p = Projector.project(pos);
        if (p == null) return;
        boxes++;
        int w = mc.font.width(text);
        int lx = (int) p[0] - w / 2, ly = (int) p[1] - 5;
        g.fill(lx - 2, ly - 2, lx + w + 2, ly + 10, 0x99000000);
        g.drawString(mc.font, text, lx, ly, color, false);
    }

    @Override
    public void tracer(Vec3 to, int color) {
        if (g == null || tracers >= 24) return;
        double[] p = Projector.project(to);
        if (p == null) return;
        tracers++;
        int x1 = (int) Math.max(-200, Math.min(Projector.width + 200, p[0]));
        int y1 = (int) Math.max(-200, Math.min(Projector.height + 200, p[1]));
        int x0 = Projector.width / 2, y0 = Projector.height;
        int dx = x1 - x0, dy = y1 - y0;
        int steps = Math.min(1500, Math.max(Math.abs(dx), Math.abs(dy)));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i += 2) {
            int x = x0 + dx * i / steps, y = y0 + dy * i / steps;
            g.fill(x, y, x + 2, y + 2, alpha(color, 0xB0));
        }
    }
}
