package de.gioh.client.module;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Basis aller Module. Unterklassen ueberschreiben onTick/onEnable/onDisable. */
public class Module {
    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    /** Aktionsmodule schalten sich nicht dauerhaft ein, sondern fuehren onTrigger() aus. */
    public final boolean action;

    public boolean enabled;
    public int key = -1;
    public boolean keyDown;
    public final List<Setting> settings = new ArrayList<>();

    protected Module(String name, Category category, String description) {
        this(name, category, description, false);
    }

    protected Module(String name, Category category, String description, boolean action) {
        this.name = name;
        this.id = name.toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        this.category = category;
        this.description = description;
        this.action = action;
    }

    protected static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean v) {
        if (action) {
            if (v) {
                try { onTrigger(); } catch (Throwable t) { fail(t); }
            }
            return;
        }
        if (v == enabled) return;
        enabled = v;
        try {
            if (v) onEnable(); else onDisable();
        } catch (Throwable t) {
            fail(t);
        }
        de.gioh.client.GiohModules.markDirty();
    }

    /** Fehler im Modul: Modul abschalten statt das Spiel abstuerzen zu lassen. */
    public void fail(Throwable t) {
        System.err.println("[GIOH] Fehler im Modul " + name + ": " + t);
        t.printStackTrace();
        enabled = false;
        Minecraft m = mc();
        if (m.player != null) {
            m.player.displayClientMessage(Component.literal("[GIOH] " + name + ": error, module disabled"), false);
        }
    }

    protected void onEnable() { }

    protected void onDisable() { }

    protected void onTrigger() { }

    /** Wird jeden Client-Tick aufgerufen, solange das Modul an ist und eine Welt geladen ist. */
    public void onTick(Minecraft mc) { }

    /** Wird vor dem Tick aufgerufen (nur fuer Module, die Eingaben abfangen, z.B. Freecam). */
    public void onStartTick(Minecraft mc) { }

    /** Eigener Angriff auf eine Entity (Client-seitig). */
    public void onAttack(Entity target) { }

    // ------------------------------------------------------------ Einstellungen

    protected BoolSetting bool(String name, boolean def) {
        BoolSetting s = new BoolSetting(name, def);
        settings.add(s);
        return s;
    }

    protected NumSetting num(String name, double def, double min, double max, double step) {
        NumSetting s = new NumSetting(name, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected ModeSetting mode(String name, int def, String... options) {
        ModeSetting s = new ModeSetting(name, def, options);
        settings.add(s);
        return s;
    }

    // ------------------------------------------------------------ Speichern

    public JsonObject save() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        o.addProperty("key", key);
        JsonObject s = new JsonObject();
        for (Setting st : settings) s.add(st.name, st.save());
        o.add("settings", s);
        return o;
    }

    public void load(JsonObject o) {
        if (!action && o.has("enabled")) enabled = o.get("enabled").getAsBoolean();
        if (o.has("key")) key = o.get("key").getAsInt();
        if (o.has("settings") && o.get("settings").isJsonObject()) {
            JsonObject s = o.getAsJsonObject("settings");
            for (Setting st : settings) if (s.has(st.name)) st.load(s.get(st.name));
        }
    }

    public void resetToDefaults() {
        boolean was = enabled;
        enabled = false;
        if (was) {
            try { onDisable(); } catch (Throwable ignored) { }
        }
        key = -1;
        for (Setting st : settings) st.reset();
    }
}
