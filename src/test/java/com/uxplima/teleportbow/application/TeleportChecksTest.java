package com.uxplima.teleportbow.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.FilterMode;
import com.uxplima.teleportbow.domain.NameFilter;
import com.uxplima.teleportbow.domain.Position;
import com.uxplima.teleportbow.domain.Refusal;
import com.uxplima.teleportbow.domain.RegionCheck;
import com.uxplima.teleportbow.domain.RegionFilter;
import com.uxplima.teleportbow.domain.ShotDecision;
import com.uxplima.teleportbow.domain.TeleportDecision;
import com.uxplima.teleportbow.domain.TeleportRules;
import com.uxplima.uxmlib.common.PlayerCooldowns;
import org.junit.jupiter.api.Test;

class TeleportChecksTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Position SPAWN = new Position("lobby", 0, 64, 0, 0f, 0f);
    private static final Position FIELD = new Position("lobby", 40, 64, 40, 0f, 0f);

    private final TeleportRules rules = new TeleportRules(Duration.ofSeconds(5), Duration.ofSeconds(3), 2, -60, false);
    private final RegionFilter denySpawn =
            new RegionFilter(true, RegionCheck.BOTH, new NameFilter(FilterMode.DENY, Set.of("spawn")));
    private final Regions regions = new Regions();
    private long now;

    TeleportChecksTest() {
        regions.at.put(SPAWN, Set.of("spawn"));
        regions.at.put(FIELD, Set.of());
    }

    @Test
    void aShotIsRefusedOutsideTheAllowedWorlds() {
        ShootTeleportBow shoot = new ShootTeleportBow(
                PlayerCooldowns.withClock(() -> now),
                () -> rules,
                () -> new NameFilter(FilterMode.ALLOW, Set.of("lobby")));

        assertThat(shoot.decide(PLAYER, "survival"))
                .isEqualTo(new ShotDecision.Refused(new Refusal.WorldBlocked("survival")));
        assertThat(shoot.decide(PLAYER, "lobby")).isEqualTo(new ShotDecision.Fire());
    }

    @Test
    void aSecondShotWaitsOutTheCooldown() {
        ShootTeleportBow shoot = new ShootTeleportBow(
                PlayerCooldowns.withClock(() -> now), () -> rules, () -> new NameFilter(FilterMode.DENY, Set.of()));
        shoot.decide(PLAYER, "lobby");
        now += 2_000;

        assertThat(shoot.decide(PLAYER, "lobby"))
                .isEqualTo(new ShotDecision.Refused(new Refusal.OnCooldown(Duration.ofSeconds(3))));

        now += 3_000;
        assertThat(shoot.decide(PLAYER, "lobby")).isEqualTo(new ShotDecision.Fire());
    }

    @Test
    void leavingABlockedRegionIsRefused() {
        CheckDeparture departure = new CheckDeparture(regions, () -> denySpawn);

        assertThat(departure.decide(SPAWN, FIELD))
                .isEqualTo(new TeleportDecision.Refused(new Refusal.DepartureBlocked()));
        assertThat(departure.decide(FIELD, SPAWN)).isEqualTo(new TeleportDecision.Arrive(SPAWN));
    }

    @Test
    void landingInABlockedRegionIsRefused() {
        CheckArrival arrival = new CheckArrival(regions, () -> rules, () -> denySpawn);

        assertThat(arrival.decide(SPAWN, 3)).isEqualTo(new TeleportDecision.Refused(new Refusal.DestinationBlocked()));
        assertThat(arrival.decide(FIELD, 3)).isEqualTo(new TeleportDecision.Arrive(FIELD));
    }

    @Test
    void aLandingBelowTheFloorOrWithoutHeadroomIsRefused() {
        CheckArrival arrival = new CheckArrival(regions, () -> rules, () -> denySpawn);
        Position deep = new Position("lobby", 0, -70, 0, 0f, 0f);

        assertThat(arrival.decide(deep, 3))
                .isEqualTo(new TeleportDecision.Refused(new Refusal.BelowVoidFloor(-70, -60)));
        assertThat(arrival.decide(FIELD, 1)).isEqualTo(new TeleportDecision.Refused(new Refusal.NoHeadroom(1, 2)));
    }

    @Test
    void aFilterThatChecksOnlyTheDepartureLetsAnyLandingThrough() {
        RegionFilter departureOnly =
                new RegionFilter(true, RegionCheck.DEPARTURE, new NameFilter(FilterMode.DENY, Set.of("spawn")));
        CheckArrival arrival = new CheckArrival(regions, () -> rules, () -> departureOnly);

        assertThat(arrival.decide(SPAWN, 3)).isEqualTo(new TeleportDecision.Arrive(SPAWN));
    }

    private static final class Regions implements RegionQuery {
        private final Map<Position, Set<String>> at = new HashMap<>();

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public Set<String> regionsAt(Position where) {
            return at.getOrDefault(where, Set.of());
        }
    }
}
