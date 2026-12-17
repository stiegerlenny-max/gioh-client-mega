package de.gioh.client.util;

public final class Colors {
    private Colors() {}

    public static final String[] NAMES = {"Violet", "Cyan", "Red", "Green", "Yellow", "Orange", "Pink", "White"};
    public static final int[] VALUES = {0xFFA855F7, 0xFF22D3EE, 0xFFFF5555, 0xFF55FF77, 0xFFFFE155, 0xFFFFA043, 0xFFFF77C8, 0xFFFFFFFF};

    public static int get(int index) {
        return VALUES[Math.max(0, Math.min(VALUES.length - 1, index))];
    }
}
