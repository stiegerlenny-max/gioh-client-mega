package de.gioh.client.gui;

import com.mojang.blaze3d.platform.InputConstants;

public final class KeyNames {
    private KeyNames() {}

    public static String of(int key) {
        if (key <= 0) return "NONE";
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
        } catch (Throwable t) {
            return "KEY " + key;
        }
    }
}
