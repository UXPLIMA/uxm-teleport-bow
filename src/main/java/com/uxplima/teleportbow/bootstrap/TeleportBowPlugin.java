package com.uxplima.teleportbow.bootstrap;

import org.bukkit.plugin.java.JavaPlugin;

import org.bstats.bukkit.Metrics;
import org.jspecify.annotations.Nullable;

public class TeleportBowPlugin extends JavaPlugin {

    private static final int METRICS_ID = 34260;

    private @Nullable PluginModule module;

    @Override
    public void onEnable() {
        PluginModule built = new PluginModule(this);
        this.module = built;
        built.wire();
        startMetrics();
    }

    @Override
    public void onDisable() {
        if (module != null) {
            module.shutdown();
            module = null;
        }
    }

    private void startMetrics() {
        if (METRICS_ID <= 0) {
            return;
        }
        new Metrics(this, METRICS_ID);
    }
}
