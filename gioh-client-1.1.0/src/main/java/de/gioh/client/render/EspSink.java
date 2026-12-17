package de.gioh.client.render;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public interface EspSink {
    /** Box mit Umriss (label darf null sein). */
    void box(AABB box, int color, String label);

    /** Nur ein Text an einer Weltposition. */
    void label(Vec3 pos, String text, int color);

    /** Linie vom unteren Bildschirmrand zur Weltposition. */
    void tracer(Vec3 to, int color);
}
