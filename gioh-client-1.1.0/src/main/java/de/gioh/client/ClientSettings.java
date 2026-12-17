package de.gioh.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Persistent client-side settings. */
public final class ClientSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("gioh-client.json");
    public boolean showFps = true, showCoords = true, showKeystrokes = true, showArmor = true;
    public boolean showPing = true, showSprint = true, animations = true, german = true, compactHud = false;
    public int hudX = 12, hudY = 12, accentColor = 0xFF9B72F2;
    public float hudScale = 1.0f;
    public static ClientSettings load() {
        try { if (Files.exists(FILE)) try (Reader r = Files.newBufferedReader(FILE)) {
            ClientSettings value = GSON.fromJson(r, ClientSettings.class); if (value != null) return value;
        }} catch (Exception e) { System.err.println("[GIOH] Settings load failed: " + e.getMessage()); }
        return new ClientSettings();
    }
    public void save() {
        try { Files.createDirectories(FILE.getParent()); try (Writer w = Files.newBufferedWriter(FILE)) { GSON.toJson(this, w); } }
        catch (Exception e) { System.err.println("[GIOH] Settings save failed: " + e.getMessage()); }
    }
    public void reset() {
        ClientSettings d = new ClientSettings();
        showFps=d.showFps; showCoords=d.showCoords; showKeystrokes=d.showKeystrokes; showArmor=d.showArmor;
        showPing=d.showPing; showSprint=d.showSprint; animations=d.animations; german=d.german; compactHud=d.compactHud;
        hudX=d.hudX; hudY=d.hudY; accentColor=d.accentColor; hudScale=d.hudScale; save();
    }
}
