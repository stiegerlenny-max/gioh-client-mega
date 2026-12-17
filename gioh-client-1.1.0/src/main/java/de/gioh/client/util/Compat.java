package de.gioh.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * Alle versionsempfindlichen Minecraft-Aufrufe (Slots, Angriff, Block benutzen, Pakete, Disconnect)
 * liegen gebuendelt in dieser Datei. Wenn Minecraft einen Namen aendert, muss nur sie angepasst werden.
 */
public final class Compat {
    private Compat() {}

    public static int selectedSlot(LocalPlayer p) {
        return p.getInventory().getSelectedSlot();
    }

    public static void selectSlot(LocalPlayer p, int slot) {
        if (slot >= 0 && slot < 9) p.getInventory().setSelectedSlot(slot);
    }

    /** Sucht in der Hotbar (0-8) den ersten passenden Slot, sonst -1. */
    public static int findHotbar(LocalPlayer p, Predicate<ItemStack> test) {
        for (int i = 0; i < 9; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (!st.isEmpty() && test.test(st)) return i;
        }
        return -1;
    }

    public static void attack(Minecraft mc, Entity e) {
        if (mc.gameMode == null || mc.player == null) return;
        mc.gameMode.attack(mc.player, e);
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    public static InteractionResult useBlock(Minecraft mc, BlockPos pos, Direction dir, Vec3 hit, InteractionHand hand) {
        if (mc.gameMode == null || mc.player == null) return InteractionResult.PASS;
        BlockHitResult r = new BlockHitResult(hit, dir, pos, false);
        return mc.gameMode.useItemOn(mc.player, hand, r);
    }

    public static InteractionResult useBlock(Minecraft mc, BlockHitResult r, InteractionHand hand) {
        if (mc.gameMode == null || mc.player == null) return InteractionResult.PASS;
        return mc.gameMode.useItemOn(mc.player, hand, r);
    }

    public static void disconnect(Minecraft mc, String reason) {
        if (mc.getConnection() != null) mc.getConnection().getConnection().disconnect(Component.literal(reason));
    }

    /** Teilt dem Server mit, dass wir auf dem Boden sind (fuer NoFall). */
    public static void sendOnGround(Minecraft mc) {
        if (mc.getConnection() == null || mc.player == null) return;
        mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
    }

    public static float yawTo(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float pitchTo(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    public static void lookAt(LocalPlayer p, Vec3 target) {
        Vec3 eye = p.getEyePosition();
        p.setYRot(yawTo(eye, target));
        p.setXRot(Mth.clamp(pitchTo(eye, target), -90f, 90f));
    }

    public static void chat(Minecraft mc, String msg) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[GIOH] " + msg), false);
    }
}
