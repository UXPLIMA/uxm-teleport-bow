package com.uxplima.teleportbow.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class FiltersTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void anAllowListPermitsOnlyItsNamesWithoutCase() {
        NameFilter allow = new NameFilter(FilterMode.ALLOW, Set.of("Lobby"));

        assertThat(allow.permits("LOBBY")).isTrue();
        assertThat(allow.permits("survival")).isFalse();
    }

    @Test
    void aDenyListPermitsEverythingElse() {
        NameFilter deny = new NameFilter(FilterMode.DENY, Set.of("spawn"));

        assertThat(deny.permits("spawn")).isFalse();
        assertThat(deny.permits("arena")).isTrue();
        assertThat(new NameFilter(FilterMode.DENY, Set.of()).permits("anything"))
                .isTrue();
    }

    @Test
    void aSetOfRegionsCountsAsListedWhenAnyOneIs() {
        NameFilter deny = new NameFilter(FilterMode.DENY, Set.of("spawn"));
        NameFilter allow = new NameFilter(FilterMode.ALLOW, Set.of("arena"));

        assertThat(deny.permits(List.of("global", "Spawn"))).isFalse();
        assertThat(deny.permits(List.of())).isTrue();
        assertThat(allow.permits(List.of("global", "arena"))).isTrue();
        assertThat(allow.permits(List.of())).isFalse();
    }

    @Test
    void aRegionFilterAsksOnlyAboutTheSidesItChecks() {
        NameFilter names = new NameFilter(FilterMode.DENY, Set.of());

        assertThat(new RegionFilter(true, RegionCheck.DEPARTURE, names).asksAboutDestination())
                .isFalse();
        assertThat(new RegionFilter(true, RegionCheck.BOTH, names).asksAboutDeparture())
                .isTrue();
        assertThat(new RegionFilter(false, RegionCheck.BOTH, names).asksAboutDestination())
                .isFalse();
    }

    @Test
    void theFallGraceIsSpentOnceAndExpires() {
        FallGrace grace = new FallGrace();
        grace.grant(PLAYER, 1_000L, Duration.ofSeconds(3));

        assertThat(grace.spend(PLAYER, 2_000L)).isTrue();
        assertThat(grace.spend(PLAYER, 2_000L)).isFalse();

        grace.grant(PLAYER, 1_000L, Duration.ofSeconds(3));
        assertThat(grace.spend(PLAYER, 4_000L)).isFalse();
    }

    @Test
    void aZeroGraceGrantsNothingAndExpiredEntriesArePurged() {
        FallGrace grace = new FallGrace();
        grace.grant(PLAYER, 0L, Duration.ZERO);
        assertThat(grace.tracked()).isZero();

        grace.grant(PLAYER, 0L, Duration.ofSeconds(1));
        grace.purgeExpired(5_000L);
        assertThat(grace.tracked()).isZero();
    }

    @Test
    void theRulesRefuseImpossibleNumbers() {
        assertThatThrownBy(() -> new TeleportRules(Duration.ofSeconds(-1), Duration.ZERO, 2, -64, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TeleportRules(Duration.ZERO, Duration.ZERO, 0, -64, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Position("world", Double.NaN, 0, 0, 0f, 0f))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theLandingKeepsWhereTheShooterLooked() {
        Position landing = new Position("world", 10, 64, 10, 0f, 0f);
        Position shooter = new Position("world", 0, 64, 0, 90f, -15f);

        assertThat(landing.facingAs(shooter)).isEqualTo(new Position("world", 10, 64, 10, 90f, -15f));
    }
}
