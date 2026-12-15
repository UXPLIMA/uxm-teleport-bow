package com.uxplima.teleportbow.adapter;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;

import com.uxplima.teleportbow.domain.Position;
import org.jspecify.annotations.Nullable;

public final class Locations {

    private Locations() {}

    public static Location of(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        return entity.getLocation();
    }

    public static Position toPosition(Location location) {
        Objects.requireNonNull(location, "location");
        return new Position(
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch());
    }

    public static @Nullable Location toLocation(Server server, Position position) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(position, "position");
        World world = server.getWorld(position.world());
        if (world == null) {
            return null;
        }
        return new Location(world, position.x(), position.y(), position.z(), position.yaw(), position.pitch());
    }

    private static final double TOP_TOLERANCE = 0.01d;

    public static int clearanceAbove(Location where, int limit) {
        Objects.requireNonNull(where, "where");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1, got: " + limit);
        }
        Block block = where.getBlock();
        if (!block.isPassable() && where.getY() >= block.getBoundingBox().getMaxY() - TOP_TOLERANCE) {
            block = block.getRelative(0, 1, 0);
        }
        int clear = 0;
        while (clear < limit) {
            Block above = block.getRelative(0, clear, 0);
            if (!above.isPassable()) {
                return clear;
            }
            clear++;
        }
        return clear;
    }
}
