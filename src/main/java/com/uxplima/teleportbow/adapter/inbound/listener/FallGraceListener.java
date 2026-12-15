package com.uxplima.teleportbow.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import com.uxplima.teleportbow.domain.FallGrace;

public final class FallGraceListener implements Listener {

    private final FallGrace fallGrace;

    public FallGraceListener(FallGrace fallGrace) {
        this.fallGrace = Objects.requireNonNull(fallGrace, "fallGrace");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (fallGrace.spend(player.getUniqueId(), System.currentTimeMillis())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        fallGrace.clear(event.getEntity().getUniqueId());
    }
}
