package com.uxplima.teleportbow.adapter.outbound;

import java.time.Duration;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

import org.bukkit.entity.Arrow;

import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class ArrowTrails implements AutoCloseable {

    private record Tracked(Arrow arrow, long giveUpAtMillis) {}

    private final TrailPainter painter;
    private final LongSupplier clock;
    private final Duration giveUpAfter;
    private final Map<UUID, Tracked> flying = new ConcurrentHashMap<>();
    private final TaskHandle task;

    public ArrowTrails(Scheduler scheduler, TrailPainter painter, Duration tick, Duration giveUpAfter) {
        this(scheduler, painter, tick, giveUpAfter, System::currentTimeMillis);
    }

    ArrowTrails(Scheduler scheduler, TrailPainter painter, Duration tick, Duration giveUpAfter, LongSupplier clock) {
        this.painter = Objects.requireNonNull(painter, "painter");
        this.clock = Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(tick, "tick");
        Objects.requireNonNull(giveUpAfter, "giveUpAfter");
        if (tick.isZero() || tick.isNegative()) {
            throw new IllegalArgumentException("tick must be positive, got: " + tick);
        }
        if (giveUpAfter.isZero() || giveUpAfter.isNegative()) {
            throw new IllegalArgumentException("giveUpAfter must be positive, got: " + giveUpAfter);
        }
        this.giveUpAfter = giveUpAfter;
        this.task = scheduler.globalTimer(tick, tick, handle -> paintFlying());
    }

    public void track(Arrow arrow) {
        Objects.requireNonNull(arrow, "arrow");
        flying.put(arrow.getUniqueId(), new Tracked(arrow, clock.getAsLong() + giveUpAfter.toMillis()));
    }

    public void forget(UUID arrowId) {
        Objects.requireNonNull(arrowId, "arrowId");
        flying.remove(arrowId);
    }

    public int flying() {
        return flying.size();
    }

    @Override
    public void close() {
        task.cancel();
        flying.clear();
    }

    private void paintFlying() {
        if (flying.isEmpty()) {
            return;
        }
        long now = clock.getAsLong();
        Iterator<Map.Entry<UUID, Tracked>> entries = flying.entrySet().iterator();
        while (entries.hasNext()) {
            Tracked tracked = entries.next().getValue();
            if (now >= tracked.giveUpAtMillis()) {
                entries.remove();
                continue;
            }
            painter.paint(tracked.arrow());
        }
    }
}
