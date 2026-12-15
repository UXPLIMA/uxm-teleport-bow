package com.uxplima.teleportbow.application;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.Position;
import com.uxplima.teleportbow.domain.Refusal;
import com.uxplima.teleportbow.domain.RegionFilter;
import com.uxplima.teleportbow.domain.TeleportDecision;

public final class CheckDeparture {

    private final RegionQuery regions;
    private final Supplier<RegionFilter> filter;

    public CheckDeparture(RegionQuery regions, Supplier<RegionFilter> filter) {
        this.regions = Objects.requireNonNull(regions, "regions");
        this.filter = Objects.requireNonNull(filter, "filter");
    }

    public TeleportDecision decide(Position departure, Position destination) {
        Objects.requireNonNull(departure, "departure");
        Objects.requireNonNull(destination, "destination");

        RegionFilter regionFilter = filter.get();
        if (regionFilter.asksAboutDeparture() && !regionFilter.names().permits(regions.regionsAt(departure))) {
            return new TeleportDecision.Refused(new Refusal.DepartureBlocked());
        }
        return new TeleportDecision.Arrive(destination);
    }
}
