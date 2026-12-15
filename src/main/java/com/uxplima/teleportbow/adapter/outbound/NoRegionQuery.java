package com.uxplima.teleportbow.adapter.outbound;

import java.util.Set;

import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.Position;

public final class NoRegionQuery implements RegionQuery {

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public Set<String> regionsAt(Position where) {
        return Set.of();
    }
}
