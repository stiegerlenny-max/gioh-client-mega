package de.gioh.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Rechnet Weltkoordinaten selbst in Bildschirmkoordinaten um (Kamera aus Position, Blickrichtung und FOV).
 * So brauchen die ESP-Module keine internen Render-APIs, die sich zwischen Versionen aendern.
 */
public final class Projector {
    private Projector() {}

    private static double cx, cy, cz;
    private static double fx, fy, fz, rx, ry, rz, ux, uy, uz;
    private static double tanHalf, aspect;
    public static int width, height;
    private static final double NEAR = 0.05;

    public static boolean begin(Minecraft mc, float pt) {
        Entity cam = mc.getCameraEntity();
        if (cam == null) return false;
        Vec3 eye = cam.getEyePosition(pt);
        cx = eye.x;
        cy = eye.y;
        cz = eye.z;
        double yaw = Math.toRadians(cam.getViewYRot(pt));
        double pitch = Math.toRadians(cam.getViewXRot(pt));
        double sy = Math.sin(yaw), cyw = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
        fx = -sy * cp;
        fy = -sp;
        fz = cyw * cp;
        rx = -cyw;
        ry = 0;
        rz = -sy;
        ux = -sy * sp;
        uy = cp;
        uz = cyw * sp;
        width = mc.getWindow().getGuiScaledWidth();
        height = mc.getWindow().getGuiScaledHeight();
        tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        aspect = (double) width / Math.max(1, height);
        return true;
    }

    public static double distance(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Liefert {screenX, screenY} oder null, wenn der Punkt hinter der Kamera liegt. */
    public static double[] project(double x, double y, double z) {
        double dx = x - cx, dy = y - cy, dz = z - cz;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < NEAR) return null;
        double xc = dx * rx + dy * ry + dz * rz;
        double yc = dy * uy + dx * ux + dz * uz;
        double sx = width / 2.0 + (xc / (zc * tanHalf * aspect)) * (width / 2.0);
        double sy = height / 2.0 - (yc / (zc * tanHalf)) * (height / 2.0);
        return new double[]{sx, sy};
    }

    public static double[] project(Vec3 v) {
        return project(v.x, v.y, v.z);
    }

    private static final int[][] EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    /** Bildschirm-Rechteck {minX, minY, maxX, maxY} um eine Box oder null, wenn sie nicht sichtbar ist. */
    public static int[] rect(AABB b) {
        double[][] c = new double[8][3];
        double[] xs = {b.minX, b.maxX};
        double[] ys = {b.minY, b.maxY};
        double[] zs = {b.minZ, b.maxZ};
        int n = 0;
        for (int yi = 0; yi < 2; yi++) {
            for (int i = 0; i < 4; i++) {
                int xi = (i == 0 || i == 3) ? 0 : 1;
                int zi = (i < 2) ? 0 : 1;
                double dx = xs[xi] - cx, dy = ys[yi] - cy, dz = zs[zi] - cz;
                c[n][0] = dx * rx + dy * ry + dz * rz;
                c[n][1] = dy * uy + dx * ux + dz * uz;
                c[n][2] = dx * fx + dy * fy + dz * fz;
                n++;
            }
        }
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        boolean any = false;
        for (int[] e : EDGES) {
            double[] a = c[e[0]], bb = c[e[1]];
            double az = a[2], bz = bb[2];
            if (az < NEAR && bz < NEAR) continue;
            double ax = a[0], ay = a[1], bx = bb[0], by = bb[1];
            if (az < NEAR) {
                double t = (NEAR - az) / (bz - az);
                ax = ax + (bx - ax) * t;
                ay = ay + (by - ay) * t;
                az = NEAR;
            } else if (bz < NEAR) {
                double t = (NEAR - bz) / (az - bz);
                bx = bx + (ax - bx) * t;
                by = by + (ay - by) * t;
                bz = NEAR;
            }
            double[] pts = {
                    width / 2.0 + (ax / (az * tanHalf * aspect)) * (width / 2.0), height / 2.0 - (ay / (az * tanHalf)) * (height / 2.0),
                    width / 2.0 + (bx / (bz * tanHalf * aspect)) * (width / 2.0), height / 2.0 - (by / (bz * tanHalf)) * (height / 2.0)};
            for (int i = 0; i < 4; i += 2) {
                minX = Math.min(minX, pts[i]);
                maxX = Math.max(maxX, pts[i]);
                minY = Math.min(minY, pts[i + 1]);
                maxY = Math.max(maxY, pts[i + 1]);
            }
            any = true;
        }
        if (!any) return null;
        if (maxX < -50 || minX > width + 50 || maxY < -50 || minY > height + 50) return null;
        if (maxX - minX > width * 6 || maxY - minY > height * 6) return null;
        return new int[]{(int) minX, (int) minY, (int) maxX, (int) maxY};
    }
}
