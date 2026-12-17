package de.gioh.client.module.impl;

import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Freecam: Die Kamera loest sich von deiner Figur und fliegt frei. Deine Figur bleibt stehen.
 * Gesteuert wird mit W/A/S/D, Leertaste (hoch) und Shift (runter); die Mausdrehung bestimmt die Blickrichtung.
 */
public class FreecamModule extends Module {
    private final NumSetting speed = num("Speed", 1.0, 0.2, 5.0, 0.1);
    private RemotePlayer cam;
    private double x, y, z;

    public FreecamModule() {
        super("Freecam", Category.RENDER, "Detaches the camera so you can fly around freely while your character stays put.");
    }

    private void start(Minecraft mc) {
        LocalPlayer p = mc.player;
        cam = new RemotePlayer(mc.level, p.getGameProfile());
        cam.copyPosition(p);
        x = p.getX();
        y = p.getY();
        z = p.getZ();
        mc.setCameraEntity(cam);
    }

    @Override
    protected void onEnable() {
        Minecraft mc = mc();
        if (mc.player == null || mc.level == null) {
            enabled = false;
            return;
        }
        start(mc);
    }

    @Override
    protected void onDisable() {
        Minecraft mc = mc();
        if (mc.player != null) mc.setCameraEntity(mc.player);
        cam = null;
    }

    private static boolean down(long win, int key) {
        return win != 0 && GLFW.glfwGetKey(win, key) == GLFW.GLFW_PRESS;
    }

    @Override
    public void onStartTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (cam == null || cam.level() != mc.level) start(mc);
        if (mc.getCameraEntity() != cam) mc.setCameraEntity(cam);

        double f = 0, r = 0, u = 0;
        if (mc.screen == null) {
            long win = GLFW.glfwGetCurrentContext();
            f = (down(win, GLFW.GLFW_KEY_W) ? 1 : 0) - (down(win, GLFW.GLFW_KEY_S) ? 1 : 0);
            r = (down(win, GLFW.GLFW_KEY_D) ? 1 : 0) - (down(win, GLFW.GLFW_KEY_A) ? 1 : 0);
            u = (down(win, GLFW.GLFW_KEY_SPACE) ? 1 : 0) - (down(win, GLFW.GLFW_KEY_LEFT_SHIFT) ? 1 : 0);
            // Die echte Figur soll sich nicht bewegen
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyRight.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.keyShift.setDown(false);
            mc.options.keySprint.setDown(false);
        }

        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = p.getLookAngle();
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 move = fwd.scale(f).add(right.scale(r)).add(0, u, 0).scale(speed.value * 0.5);

        cam.xo = x;
        cam.yo = y;
        cam.zo = z;
        x += move.x;
        y += move.y;
        z += move.z;
        cam.setPos(x, y, z);
        cam.yRotO = p.yRotO;
        cam.xRotO = p.xRotO;
        cam.setYRot(p.getYRot());
        cam.setXRot(p.getXRot());
    }
}
