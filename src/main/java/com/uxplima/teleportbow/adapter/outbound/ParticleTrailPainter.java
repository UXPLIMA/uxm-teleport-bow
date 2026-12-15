package com.uxplima.teleportbow.adapter.outbound;

import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Arrow;

import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ParticleTrailPainter implements TrailPainter {

    private final Scheduler scheduler;
    private final ServerEffects effects;
    private final Supplier<PluginSettings.Puff> puff;

    public ParticleTrailPainter(Scheduler scheduler, ServerEffects effects, Supplier<PluginSettings.Puff> puff) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.puff = Objects.requireNonNull(puff, "puff");
    }

    @Override
    public void paint(Arrow arrow) {
        Objects.requireNonNull(arrow, "arrow");
        PluginSettings.Puff current = puff.get();
        if (!current.enabled()) {
            return;
        }
        scheduler.entity(arrow, () -> effects.draw(arrow.getLocation(), current));
    }
}
