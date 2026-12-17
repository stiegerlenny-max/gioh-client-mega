package de.gioh.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.gioh.client.module.Category;
import de.gioh.client.module.Module;
import de.gioh.client.module.impl.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Register aller Module inkl. Tastenbelegung, Tick und Speichern (config/gioh-modules.json). */
public final class GiohModules {
    private GiohModules() {}

    public static final List<Module> ALL = new ArrayList<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean dirty;
    private static long lastSave;

    // ---- HUD (von GiohClient.renderHud gelesen)
    public static final Module HUD = add(new HudModules.Simple("HUD", "Master switch for the GIOH overlay", true));
    public static final Module FPS = add(new HudModules.Simple("FPS Counter", "Displays the current frame rate", true));
    public static final Module COORDS = add(new HudModules.Simple("Coordinates", "Displays your current XYZ position", true));
    public static final Module PING = add(new HudModules.Simple("Ping", "Displays connection latency", true));
    public static final Module KEYSTROKES = add(new HudModules.Simple("Keystrokes", "Shows WASD key activity", true));
    public static final Module ARMOR = add(new HudModules.Simple("Armor Status", "Displays current armor points", true));
    public static final Module SPRINT = add(new HudModules.Simple("Sprint Status", "Shows whether sprinting is active", true));
    public static final Module ARRAYLIST = add(new HudModules.Simple("Arraylist", "Lists your enabled modules at the top right", false));

    static {
        // ---- Combat
        add(new CombatModules.AutoTotem());
        add(new CombatModules.AutoInventoryTotem());
        add(new CombatModules.AutoClicker());
        add(new CombatModules.Triggerbot());
        add(new CombatModules.KillAura());
        add(new CombatModules.AimAssist());
        add(new CombatModules.Reach());
        add(new CombatModules.WTap());
        add(new CombatModules.AutoCrystal());
        add(new CombatModules.AnchorMacro());
        add(new CombatModules.TotemPopQuit());
        // ---- Movement
        add(new MovementModules.ToggleSprint());
        add(new MovementModules.Fly());
        add(new MovementModules.Speed());
        add(new MovementModules.AutoWalk());
        add(new MovementModules.AutoJump());
        add(new MovementModules.Sneak());
        add(new MovementModules.Spider());
        add(new MovementModules.Step());
        add(new MovementModules.NoFall());
        // ---- Render
        add(new RenderModules.Fullbright());
        add(new RenderModules.Zoom());
        add(new RenderModules.CustomFov());
        add(new FreecamModule());
        add(new EspModules.EntityEsp());
        add(new EspModules.Nametags());
        add(new EspModules.StorageEsp());
        add(new EspModules.SpawnerEsp());
        add(new EspModules.BlockEsp());
        add(new EspModules.HoleEsp());
        add(new EspModules.PortalEsp());
        // ---- Player
        add(new PlayerModules.AutoRespawn());
        add(new PlayerModules.AutoEat());
        add(new PlayerModules.AutoTool());
        add(new PlayerModules.AutoReplenish());
        add(new PlayerModules.AntiAfk());
        // ---- World
        add(new WorldModules.SusChunkFinder());
        add(new WorldModules.PlayerDetection());
        add(new WorldModules.SpawnerProtect());
        add(new WorldModules.NoRain());
        // ---- Misc
        add(new MiscModules.NameProtect());
        add(new MiscModules.ArmorWarning());
        add(new MiscModules.CopyCoords());
    }

    private static Module add(Module m) {
        ALL.add(m);
        return m;
    }

    public static List<Module> in(Category c) {
        List<Module> l = new ArrayList<>();
        for (Module m : ALL) if (m.category == c) l.add(m);
        return l;
    }

    public static Module byId(String id) {
        for (Module m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    public static void init() {
        // HUD-Module sind standardmaessig an (ausser Arraylist)
        for (Module m : List.of(HUD, FPS, COORDS, PING, KEYSTROKES, ARMOR, SPRINT)) m.enabled = true;
        load();
    }

    // ------------------------------------------------------------------ Ticks

    public static void startTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        for (Module m : ALL) {
            if (!m.enabled || m.action) continue;
            try {
                m.onStartTick(mc);
            } catch (Throwable t) {
                m.fail(t);
            }
        }
    }

    public static void tick(Minecraft mc) {
        long win = GLFW.glfwGetCurrentContext();
        boolean canUse = win != 0 && mc.screen == null && mc.player != null;
        for (Module m : ALL) {
            if (m.key <= 0) continue;
            boolean down = win != 0 && GLFW.glfwGetKey(win, m.key) == GLFW.GLFW_PRESS;
            if (canUse && down && !m.keyDown) m.toggle();
            m.keyDown = down;
        }

        if (mc.player != null && mc.level != null) {
            for (Module m : ALL) {
                if (!m.enabled || m.action) continue;
                try {
                    m.onTick(mc);
                } catch (Throwable t) {
                    m.fail(t);
                }
            }
        }
        tickSave();
    }

    public static void onAttack(Entity target) {
        for (Module m : ALL) {
            if (!m.enabled || m.action) continue;
            try {
                m.onAttack(target);
            } catch (Throwable t) {
                m.fail(t);
            }
        }
    }

    // ------------------------------------------------------------------ Speichern

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("gioh-modules.json");
    }

    public static void markDirty() {
        dirty = true;
    }

    private static void tickSave() {
        if (dirty && System.currentTimeMillis() - lastSave > 1500) save();
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            for (Module m : ALL) o.add(m.id, m.save());
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(o), StandardCharsets.UTF_8);
            dirty = false;
            lastSave = System.currentTimeMillis();
        } catch (Exception e) {
            System.err.println("[GIOH] Module konnten nicht gespeichert werden: " + e.getMessage());
        }
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) return;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Module m : ALL) {
                if (o.has(m.id) && o.get(m.id).isJsonObject()) {
                    try {
                        m.load(o.getAsJsonObject(m.id));
                    } catch (Exception e) {
                        System.err.println("[GIOH] Einstellungen von " + m.name + " fehlerhaft: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[GIOH] gioh-modules.json unlesbar: " + e.getMessage());
        }
    }

    public static void resetAll() {
        for (Module m : ALL) m.resetToDefaults();
        for (Module m : List.of(HUD, FPS, COORDS, PING, KEYSTROKES, ARMOR, SPRINT)) m.enabled = true;
        markDirty();
        save();
    }
}
