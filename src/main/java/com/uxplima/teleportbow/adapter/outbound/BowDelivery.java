package com.uxplima.teleportbow.adapter.outbound;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;

import com.uxplima.uxmlib.item.HeldItems;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BowDelivery {

    private final Scheduler scheduler;
    private final BowItems items;
    private final HeldBow heldBow;
    private final PluginSettings settings;

    public BowDelivery(Scheduler scheduler, BowItems items, HeldBow heldBow, PluginSettings settings) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.items = Objects.requireNonNull(items, "items");
        this.heldBow = Objects.requireNonNull(heldBow, "heldBow");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public boolean allowedFor(Player player) {
        Objects.requireNonNull(player, "player");
        PluginSettings.Snapshot snapshot = settings.current();
        return !snapshot.give().respectWorldFilter()
                || snapshot.worlds().permits(player.getWorld().getName());
    }

    public void give(Player player, boolean force) {
        Objects.requireNonNull(player, "player");
        if (!force && !allowedFor(player)) {
            return;
        }
        scheduler.entity(player, () -> {
            PluginSettings.Snapshot snapshot = settings.current();
            PlayerInventory inventory = player.getInventory();

            HeldItems.place(
                    inventory,
                    snapshot.bow().slot(),
                    items.bow(player, snapshot.bow(), snapshot.rules().cooldown()),
                    items::isBow);
            if (snapshot.ammo().enabled()) {
                HeldItems.place(inventory, snapshot.ammo().slot(), items.ammo(snapshot.ammo()), items::isAmmo);
            }
            heldBow.set(player.getUniqueId(), items.isBow(inventory.getItemInMainHand()));
        });
    }
}
