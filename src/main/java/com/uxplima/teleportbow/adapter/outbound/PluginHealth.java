package com.uxplima.teleportbow.adapter.outbound;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.uxplima.teleportbow.application.message.Keys;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthResult;

public final class PluginHealth {

    private PluginHealth() {}

    public static HealthCheck placeholders(BooleanSupplier published) {
        return check(
                "placeholders",
                () -> published.getAsBoolean()
                        ? HealthResult.ok(Keys.DOCTOR_PLACEHOLDERS_PUBLISHED)
                        : HealthResult.warn(Keys.DOCTOR_PLACEHOLDERS_ABSENT));
    }

    private static HealthCheck check(String name, Supplier<HealthResult> answer) {
        return new HealthCheck() {

            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthResult check() {
                return answer.get();
            }
        };
    }
}
