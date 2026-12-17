package de.gioh.client.module.impl;

import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.NumSetting;
import de.gioh.client.util.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class MiscModules {
    private MiscModules() {}

    // ------------------------------------------------------------------ Name Protect

    public static class NameProtect extends Module {
        private static NameProtect instance;

        public NameProtect() {
            super("Name Protect", Category.MISC, "Replaces your username in game messages with \"Player\" (screenshots/streams).");
            instance = this;
        }

        /** Wird vom Fabric-Nachrichten-Event aufgerufen. */
        public static Component filter(Component message) {
            if (instance == null || !instance.enabled) return message;
            Minecraft mc = Minecraft.getInstance();
            String name = mc.getUser().getName();
            if (name == null || name.isEmpty()) return message;
            String text = message.getString();
            if (!text.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) return message;
            return Component.literal(text.replaceAll("(?i)" + java.util.regex.Pattern.quote(name), "Player"));
        }
    }

    // ------------------------------------------------------------------ Armor Warning

    public static class ArmorWarning extends Module {
        private final NumSetting percent = num("Warn below (%)", 15, 5, 50, 5);
        private int ticks;

        public ArmorWarning() {
            super("Armor Warning", Category.MISC, "Warns you when a piece of armor is almost broken.");
        }

        @Override
        public void onTick(Minecraft mc) {
            if (++ticks < 40) return;
            ticks = 0;
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot s : slots) {
                ItemStack st = mc.player.getItemBySlot(s);
                if (st.isEmpty() || !st.isDamageableItem()) continue;
                int max = st.getMaxDamage();
                int left = max - st.getDamageValue();
                if (max > 0 && left * 100 / max < percent.i()) {
                    mc.player.displayClientMessage(Component.literal("Armor almost broken: " + st.getHoverName().getString()
                            + " (" + (left * 100 / max) + "%)"), true);
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Copy Coords

    public static class CopyCoords extends Module {
        public CopyCoords() {
            super("Copy Coords", Category.MISC, "Copies your coordinates to the clipboard (click Run or bind a key).", true);
        }

        @Override
        protected void onTrigger() {
            Minecraft mc = mc();
            if (mc.player == null) return;
            String s = (int) Math.floor(mc.player.getX()) + " " + (int) Math.floor(mc.player.getY()) + " "
                    + (int) Math.floor(mc.player.getZ());
            mc.keyboardHandler.setClipboard(s);
            Compat.chat(mc, "Coordinates copied: " + s);
        }
    }
}
