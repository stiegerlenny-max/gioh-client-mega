package de.gioh.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ModeSetting extends Setting {
    public int index;
    public final String[] options;
    private final int def;

    public ModeSetting(String name, int def, String... options) {
        super(name);
        this.options = options;
        this.def = def;
        this.index = def;
    }

    public String get() { return options[index]; }

    public boolean is(String o) { return options[index].equals(o); }

    public void next() { index = (index + 1) % options.length; }

    public void prev() { index = (index - 1 + options.length) % options.length; }

    @Override public JsonElement save() { return new JsonPrimitive(index); }

    @Override public void load(JsonElement e) {
        try {
            if (e != null && e.isJsonPrimitive()) {
                int i = e.getAsInt();
                if (i >= 0 && i < options.length) index = i;
            }
        } catch (Exception ignored) { }
    }

    @Override public void reset() { index = def; }

    @Override public String valueText() { return get(); }
}
