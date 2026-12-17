package de.gioh.client.render;

/** Module, die ESP-Formen liefern, implementieren dieses Interface. */
public interface EspSource {
    void collect(EspSink sink, float partialTick);
}
