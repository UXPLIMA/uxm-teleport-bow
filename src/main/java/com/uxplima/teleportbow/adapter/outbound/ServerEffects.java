package com.uxplima.teleportbow.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.Location;

import com.uxplima.uxmlib.particle.ParticleOptions;
import com.uxplima.uxmlib.particle.Particles;

public final class ServerEffects {

    private final ConcurrentMap<String, Boolean> unreadable = new ConcurrentHashMap<>();

    public void draw(Location where, PluginSettings.Puff puff) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(puff, "puff");
        if (!puff.enabled() || puff.count() == 0 || unreadable.containsKey(puff.particle())) {
            return;
        }
        Optional<ParticleOptions> drawn = ParticleOptions.parse(puff.particle(), where);
        if (drawn.isEmpty()) {
            unreadable.put(puff.particle(), Boolean.TRUE);
            return;
        }
        Particles.spawn(
                where.getWorld(),
                where,
                drawn.get(),
                puff.count(),
                puff.offset(),
                puff.offset(),
                puff.offset(),
                puff.speed());
    }
}
