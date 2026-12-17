package de.gioh.client.module;

/** Reihenfolge entspricht den Seiten im Menue (COMBAT ... MISC). */
public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), RENDER("Render"), PLAYER("Player"),
    WORLD("World"), HUD("HUD"), MISC("Misc");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
