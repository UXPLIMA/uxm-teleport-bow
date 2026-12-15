package com.uxplima.teleportbow.domain;

import java.util.Objects;

public sealed interface TeleportDecision {

    record Arrive(Position destination) implements TeleportDecision {
        public Arrive {
            Objects.requireNonNull(destination, "destination");
        }
    }

    record Refused(Refusal reason) implements TeleportDecision {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
