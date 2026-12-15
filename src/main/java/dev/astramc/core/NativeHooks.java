// SPDX-License-Identifier: GPL-3.0-or-later
package dev.astramc.core;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executors;

/** Native scheduler hook, not a Bukkit plugin. */
public final class NativeHooks {
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("astramc.metrics", "true"));
    private static final TickMetrics METRICS = new TickMetrics(50_000_000L, 60_000_000_000L);
    static {
        if (ENABLED) {
            var executor = Executors.newSingleThreadScheduledExecutor(r -> {
                var t = new Thread(r, "AstraMC metrics"); t.setDaemon(true); return t;
            });
            executor.scheduleWithFixedDelay(() -> {
                var s = METRICS.snapshot();
                System.getLogger("AstraMC").log(System.Logger.Level.INFO, String.format(Locale.ROOT,
                    "AstraMC lifetime tick callbacks=%d mean=%.2f ms max=%.2f ms over50ms=%d",
                    s.count(), s.meanMillis(), s.maxNanos()/1e6, s.overBudget()));
            }, 60, 60, TimeUnit.SECONDS);
        }
    }
    private NativeHooks() {}
    public static long beginTick() { return ENABLED ? System.nanoTime() : 0L; }
    public static void endTick(long started) { if (ENABLED) METRICS.record(System.nanoTime() - started); }
    public static TickMetrics.Snapshot snapshot() { return METRICS.snapshot(); }
}
