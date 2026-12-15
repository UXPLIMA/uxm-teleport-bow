package com.uxplima.teleportbow.domain;

import java.util.Objects;

public sealed interface ShotDecision {

    record Fire() implements ShotDecision {}

    record Refused(Refusal reason) implements ShotDecision {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
