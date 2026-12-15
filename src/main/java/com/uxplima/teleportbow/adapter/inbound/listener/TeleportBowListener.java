package com.uxplima.teleportbow.adapter.inbound.listener;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import com.uxplima.teleportbow.adapter.Locations;
import com.uxplima.teleportbow.adapter.outbound.ArrowTrails;
import com.uxplima.teleportbow.adapter.outbound.BowItems;
import com.uxplima.teleportbow.adapter.outbound.HeldBow;
import com.uxplima.teleportbow.adapter.outbound.PluginSettings;
import com.uxplima.teleportbow.application.CheckArrival;
import com.uxplima.teleportbow.application.CheckDeparture;
import com.uxplima.teleportbow.application.ShootTeleportBow;
import com.uxplima.teleportbow.domain.FallGrace;
import com.uxplima.teleportbow.domain.Position;
import com.uxplima.teleportbow.domain.Refusal;
import com.uxplima.teleportbow.domain.ShotDecision;
import com.uxplima.teleportbow.domain.TeleportDecision;
import com.uxplima.uxmlib.common.PlayerCooldowns;
import com.uxplima.uxmlib.item.HeldItems;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

public final class TeleportBowListener implements Listener {

    private final Server server;
    private final Scheduler scheduler;
    private final BowItems items;
    private final ShootTeleportBow shoot;
    private final CheckArrival arrival;
    private final CheckDeparture departure;
    private final PlayerCooldowns cooldowns;
    private final FallGrace fallGrace;
    private final ArrowTrails trails;
    private final BowMoments moments;
    private final HeldBow heldBow;
    private final PluginSettings settings;
    private final NamespacedKey arrowKey;

    public TeleportBowListener(
            Server server,
            Scheduler scheduler,
            BowItems items,
            ShootTeleportBow shoot,
            CheckArrival arrival,
            CheckDeparture departure,
            PlayerCooldowns cooldowns,
            FallGrace fallGrace,
            ArrowTrails trails,
            BowMoments moments,
            HeldBow heldBow,
            PluginSettings settings,
            NamespacedKey arrowKey) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.items = Objects.requireNonNull(items, "items");
        this.shoot = Objects.requireNonNull(shoot, "shoot");
        this.arrival = Objects.requireNonNull(arrival, "arrival");
        this.departure = Objects.requireNonNull(departure, "departure");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.fallGrace = Objects.requireNonNull(fallGrace, "fallGrace");
        this.trails = Objects.requireNonNull(trails, "trails");
        this.moments = Objects.requireNonNull(moments, "moments");
        this.heldBow = Objects.requireNonNull(heldBow, "heldBow");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.arrowKey = Objects.requireNonNull(arrowKey, "arrowKey");
    }

    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player) || !items.isBow(event.getBow())) {
            return;
        }
        if (!(event.getProjectile() instanceof Arrow arrow)) {
            return;
        }
        PluginSettings.Snapshot snapshot = settings.current();

        ShotDecision decision =
                shoot.decide(player.getUniqueId(), player.getWorld().getName());
        switch (decision) {
            case ShotDecision.Refused refused -> {
                event.setCancelled(true);
                refuse(player, refused.reason(), snapshot);
            }
            case ShotDecision.Fire ignored -> arm(event, player, arrow, snapshot);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        if (!(projectile instanceof Arrow arrow) || !isOurArrow(arrow)) {
            return;
        }
        if (event.getHitBlock() == null && event.getHitEntity() != null) {
            event.setCancelled(true);
            return;
        }
        UUID arrowId = arrow.getUniqueId();
        trails.forget(arrowId);

        Optional<UUID> shooter = shooterOf(arrow);
        if (shooter.isEmpty()) {
            arrow.remove();
            return;
        }
        UUID shooterId = shooter.get();
        PluginSettings.Snapshot snapshot = settings.current();

        scheduler.entity(arrow, () -> {
            Location landing = arrow.getLocation();
            int clearance = Locations.clearanceAbove(landing, snapshot.rules().headroomBlocks());
            TeleportDecision decided = arrival.decide(Locations.toPosition(landing), clearance);
            arrow.remove();

            Player player = server.getPlayer(shooterId);
            if (player == null) {
                return;
            }
            scheduler.entity(player, () -> complete(player, decided, snapshot));
        });
    }

    private void complete(Player player, TeleportDecision decided, PluginSettings.Snapshot snapshot) {
        Position departurePoint = Locations.toPosition(Locations.of(player));

        TeleportDecision finalDecision =
                switch (decided) {
                    case TeleportDecision.Refused refused -> refused;
                    case TeleportDecision.Arrive arrive -> departure.decide(departurePoint, arrive.destination());
                };

        switch (finalDecision) {
            case TeleportDecision.Refused refused -> {
                if (snapshot.rules().refundCooldown()) {
                    cooldowns.clear(player.getUniqueId());
                }
                refuse(player, refused.reason(), snapshot);
            }
            case TeleportDecision.Arrive arrive -> move(player, arrive.destination(), snapshot);
        }
    }

    private void move(Player player, Position destination, PluginSettings.Snapshot snapshot) {
        Location target =
                Locations.toLocation(server, destination.facingAs(Locations.toPosition(Locations.of(player))));
        if (target == null) {
            return;
        }
        moments.fire(player, snapshot.effects().departure());

        UUID playerId = player.getUniqueId();
        fallGrace.grant(playerId, System.currentTimeMillis(), snapshot.rules().fallDamageGrace());

        var unused = player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN)
                .whenComplete((moved, failure) -> {
                    if (failure != null || !Boolean.TRUE.equals(moved)) {
                        fallGrace.clear(playerId);
                        return;
                    }
                    scheduler.entity(player, () -> {
                        moments.fire(player, snapshot.effects().arrival());
                    });
                });
    }

    @SuppressWarnings("deprecation")
    private void arm(EntityShootBowEvent event, Player player, Arrow arrow, PluginSettings.Snapshot snapshot) {
        if (snapshot.bow().infiniteArrows()) {
            event.setConsumeItem(false);
            if (snapshot.ammo().enabled()) {
                PluginSettings.Ammo ammo = snapshot.ammo();
                scheduler.entity(
                        player,
                        () -> HeldItems.place(player.getInventory(), ammo.slot(), items.ammo(ammo), items::isAmmo));
            }
        }
        arrow.setDamage(snapshot.projectile().damage());
        arrow.setPickupStatus(
                snapshot.projectile().allowPickup()
                        ? AbstractArrow.PickupStatus.ALLOWED
                        : AbstractArrow.PickupStatus.DISALLOWED);
        arrow.setVelocity(scaled(arrow.getVelocity(), snapshot.projectile().speedMultiplier()));

        Pdc.set(
                arrow.getPersistentDataContainer(),
                arrowKey,
                PersistentDataType.STRING,
                player.getUniqueId().toString());

        trails.track(arrow);
        heldBow.set(player.getUniqueId(), true);
        ItemStack bow = event.getBow();
        if (bow != null) {
            player.setCooldown(bow, ticks(snapshot.rules().cooldown()));
        }
        moments.fire(player, snapshot.effects().shot());
    }

    private void refuse(Player player, Refusal reason, PluginSettings.Snapshot snapshot) {
        PluginSettings.Effects effects = snapshot.effects();
        switch (reason) {
            case Refusal.OnCooldown onCooldown ->
                moments.fire(
                        player,
                        effects.refusedCooldown(),
                        Text.placeholder(
                                "seconds", seconds(onCooldown.remaining().toMillis())));
            case Refusal.WorldBlocked blocked ->
                moments.fire(player, effects.refusedWorld(), Text.placeholder("world", blocked.world()));
            case Refusal.DepartureBlocked ignored -> moments.fire(player, effects.refusedDeparture());
            case Refusal.DestinationBlocked ignored -> moments.fire(player, effects.refusedDestination());
            case Refusal.BelowVoidFloor ignored -> moments.fire(player, effects.refusedVoid());
            case Refusal.NoHeadroom ignored -> moments.fire(player, effects.refusedHeadroom());
        }
    }

    private boolean isOurArrow(Arrow arrow) {
        return arrow.getPersistentDataContainer().has(arrowKey, PersistentDataType.STRING);
    }

    private Optional<UUID> shooterOf(Arrow arrow) {
        return Pdc.get(arrow.getPersistentDataContainer(), arrowKey, PersistentDataType.STRING)
                .flatMap(TeleportBowListener::parseUuid);
    }

    private static Optional<UUID> parseUuid(String text) {
        try {
            return Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException notAUuid) {
            return Optional.empty();
        }
    }

    private static Vector scaled(Vector velocity, double multiplier) {
        return velocity.clone().multiply(multiplier);
    }

    private static int ticks(Duration cooldown) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, cooldown.toMillis() / 50L));
    }

    private static String seconds(long millis) {
        return String.format(Locale.ROOT, "%.1f", millis / 1000.0d);
    }
}
