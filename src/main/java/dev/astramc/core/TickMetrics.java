// SPDX-License-Identifier: GPL-3.0-or-later
package dev.astramc.core;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAccumulator;
import java.util.concurrent.atomic.LongAdder;

/** Aggregate metrics for completed tick callbacks, not TPS or full MSPT. */
public final class TickMetrics {
    private final LongAdder count = new LongAdder();
    private final LongAdder total = new LongAdder();
    private final LongAdder overBudget = new LongAdder();
    private final LongAccumulator maximum = new LongAccumulator(Long::max, 0);
    private final AtomicLong lastReport = new AtomicLong(System.nanoTime());
    private final long budgetNanos, reportIntervalNanos;

    public TickMetrics(long budgetNanos, long reportIntervalNanos) {
        if (budgetNanos <= 0 || reportIntervalNanos <= 0) throw new IllegalArgumentException("positive intervals required");
        this.budgetNanos = budgetNanos;
        this.reportIntervalNanos = reportIntervalNanos;
    }
    public void record(long nanos) {
        if (nanos < 0) return;
        count.increment(); total.add(nanos); maximum.accumulate(nanos);
        if (nanos > budgetNanos) overBudget.increment();
    }
    /** Approximate concurrent lifetime counters; not an atomic snapshot. */
    public Snapshot snapshot() { return new Snapshot(count.sum(), total.sum(), maximum.get(), overBudget.sum()); }
    public boolean reportDue(long now) {
        long previous = lastReport.get();
        return now - previous >= reportIntervalNanos && lastReport.compareAndSet(previous, now);
    }
    public record Snapshot(long count, long totalNanos, long maxNanos, long overBudget) {
        public double meanMillis() { return count == 0 ? 0 : (double) totalNanos / count / 1e6; }
    }
}
