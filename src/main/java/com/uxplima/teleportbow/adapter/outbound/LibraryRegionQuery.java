package com.uxplima.teleportbow.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.Position;
import com.uxplima.uxmlib.hook.region.RegionHooks;
import com.uxplima.uxmlib.hook.region.RegionService;

public final class LibraryRegionQuery implements RegionQuery {

    private final Server server;

    public LibraryRegionQuery(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    private RegionHooks hooks() {
        return RegionHooks.installed();
    }

    @Override
    public boolean isAvailable() {
        return hooks().hasProvider();
    }

    @Override
    public Set<String> regionsAt(Position where) {
        Objects.requireNonNull(where, "where");
        Optional<RegionService> regions = hooks().everyProvider();
        if (regions.isEmpty()) {
            return Set.of();
        }
        World world = server.getWorld(where.world());
        if (world == null) {
            return Set.of();
        }
        return regions.get().regionsAt(new Location(world, where.x(), where.y(), where.z()));
    }
}
