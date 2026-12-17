package de.gioh.client.module;

import com.google.gson.JsonElement;

public abstract class Setting {
    public final String name;

    protected Setting(String name) {
        this.name = name;
    }

    public abstract JsonElement save();

    public abstract void load(JsonElement e);

    public abstract void reset();

    /** Kurzer Anzeigetext des aktuellen Werts. */
    public abstract String valueText();
}
