package de.gioh.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BoolSetting extends Setting {
    public boolean value;
    private final boolean def;

    public BoolSetting(String name, boolean def) {
        super(name);
        this.def = def;
        this.value = def;
    }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        try { if (e != null && e.isJsonPrimitive()) value = e.getAsBoolean(); } catch (Exception ignored) { }
    }

    @Override public void reset() { value = def; }

    @Override public String valueText() { return value ? "ON" : "OFF"; }
}
