package de.gioh.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

public class NumSetting extends Setting {
    public double value;
    public final double min, max, step;
    private final double def;

    public NumSetting(String name, double def, double min, double max, double step) {
        super(name);
        this.def = def;
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = def;
    }

    public void set(double v) {
        if (step > 0) v = Math.round((v - min) / step) * step + min;
        v = Math.max(min, Math.min(max, v));
        value = Math.round(v * 1000.0) / 1000.0;
    }

    public int i() { return (int) Math.round(value); }

    public float f() { return (float) value; }

    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override public void load(JsonElement e) {
        try { if (e != null && e.isJsonPrimitive()) set(e.getAsDouble()); } catch (Exception ignored) { }
    }

    @Override public void reset() { value = def; }

    @Override public String valueText() {
        if (step >= 1) return String.valueOf(i());
        if (step >= 0.1) return String.format(Locale.ROOT, "%.1f", value);
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
