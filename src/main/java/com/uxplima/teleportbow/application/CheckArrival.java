package com.uxplima.teleportbow.application;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.Position;
import com.uxplima.teleportbow.domain.Refusal;
import com.uxplima.teleportbow.domain.RegionFilter;
import com.uxplima.teleportbow.domain.TeleportDecision;
import com.uxplima.teleportbow.domain.TeleportRules;

public final class CheckArrival {

    private final RegionQuery regions;
    private final Supplier<TeleportRules> rules;
    private final Supplier<RegionFilter> filter;

    public CheckArrival(RegionQuery regions, Supplier<TeleportRules> rules, Supplier<RegionFilter> filter) {
        this.regions = Objects.requireNonNull(regions, "regions");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.filter = Objects.requireNonNull(filter, "filter");
    }

    public TeleportDecision decide(Position landing, int clearance) {
        Objects.requireNonNull(landing, "landing");

        TeleportRules current = rules.get();
        if (landing.y() < current.voidFloorY()) {
            return new TeleportDecision.Refused(new Refusal.BelowVoidFloor(landing.y(), current.voidFloorY()));
        }
        if (clearance < current.headroomBlocks()) {
            return new TeleportDecision.Refused(new Refusal.NoHeadroom(clearance, current.headroomBlocks()));
        }
        RegionFilter regionFilter = filter.get();
        if (regionFilter.asksAboutDestination() && !regionFilter.names().permits(regions.regionsAt(landing))) {
            return new TeleportDecision.Refused(new Refusal.DestinationBlocked());
        }
        return new TeleportDecision.Arrive(landing);
    }
}
