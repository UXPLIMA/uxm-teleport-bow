package com.uxplima.teleportbow.application.port;

import java.util.Set;

import com.uxplima.teleportbow.domain.Position;

public interface RegionQuery {

    boolean isAvailable();

    Set<String> regionsAt(Position where);
}
