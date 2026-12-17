package de.gioh.client.module.impl;

import de.gioh.client.module.Category;
import de.gioh.client.module.Module;

public final class HudModules {
    private HudModules() {}

    /** Einfaches HUD-Modul: Schalter, den GiohClient.renderHud abfragt. */
    public static class Simple extends Module {
        public Simple(String name, String description, boolean defaultOn) {
            super(name, Category.HUD, description);
            this.enabled = defaultOn;
        }
    }
}
