package com.uxplima.teleportbow.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.teleportbow.adapter.outbound.BowDelivery;
import com.uxplima.teleportbow.adapter.outbound.BowItems;
import com.uxplima.teleportbow.adapter.outbound.HeldBow;
import com.uxplima.teleportbow.adapter.outbound.PluginSettings;
import com.uxplima.teleportbow.domain.FallGrace;
import com.uxplima.uxmlib.common.PlayerCooldowns;

public final class BowDeliveryListener implements Listener {

    private final BowDelivery delivery;
    private final BowItems items;
    private final HeldBow heldBow;
    private final PlayerCooldowns cooldowns;
    private final FallGrace fallGrace;
    private final PluginSettings settings;

    public BowDeliveryListener(
            BowDelivery delivery,
            BowItems items,
            HeldBow heldBow,
            PlayerCooldowns cooldowns,
            FallGrace fallGrace,
            PluginSettings settings) {
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.items = Objects.requireNonNull(items, "items");
        this.heldBow = Objects.requireNonNull(heldBow, "heldBow");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.fallGrace = Objects.requireNonNull(fallGrace, "fallGrace");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (give().onJoin()) {
            delivery.give(event.getPlayer(), false);
            return;
        }
        remember(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (give().onRespawn()) {
            delivery.give(event.getPlayer(), false);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (give().onWorldChange()) {
            delivery.give(event.getPlayer(), false);
            return;
        }
        remember(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onHeldSlot(PlayerItemHeldEvent event) {
        ItemStack picked = event.getPlayer().getInventory().getItem(event.getNewSlot());
        heldBow.set(event.getPlayer().getUniqueId(), picked != null && items.isBow(picked));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        heldBow.forget(event.getPlayer().getUniqueId());
        fallGrace.clear(event.getPlayer().getUniqueId());
        cooldowns.clear(event.getPlayer().getUniqueId());
    }

    private void remember(Player player) {
        heldBow.set(player.getUniqueId(), items.isBow(player.getInventory().getItemInMainHand()));
    }

    private PluginSettings.Give give() {
        return settings.current().give();
    }
}
