// SPDX-License-Identifier: GPL-3.0-or-later
package dev.astramc.core;
import java.util.*;

/** Experimental planning only. Never transfers live chunk ownership or executes world code. */
public final class LoadPlanner {
    public record Work(long chunkKey, double estimateMs, boolean eligible) {
        public Work { if (!Double.isFinite(estimateMs) || estimateMs < 0) throw new IllegalArgumentException("invalid cost"); }
    }
    public record Lane(List<Work> work, double estimatedMs) { public Lane { work = List.copyOf(work); } }
    public record Plan(List<Lane> lanes, List<Work> ownerOnly) {
        public Plan { lanes = List.copyOf(lanes); ownerOnly = List.copyOf(ownerOnly); }
    }
    public static double smooth(double old, double sample, double alpha) {
        if (!Double.isFinite(old) || !Double.isFinite(sample) || old < 0 || sample < 0 || !(alpha > 0 && alpha <= 1)) throw new IllegalArgumentException();
        return old + alpha * (sample - old);
    }
    public static Plan plan(List<Work> input, int laneCount, double maxLaneMs) {
        if (laneCount < 1 || laneCount > 64 || !Double.isFinite(maxLaneMs) || maxLaneMs <= 0) throw new IllegalArgumentException();
        var seen = new HashSet<Long>(); var work = new ArrayList<Work>(); var owner = new ArrayList<Work>();
        for (var w : input) {
            if (!seen.add(w.chunkKey())) throw new IllegalArgumentException("duplicate chunk");
            if (w.eligible()) work.add(w); else owner.add(w);
        }
        work.sort(Comparator.comparingDouble(Work::estimateMs).reversed().thenComparingLong(Work::chunkKey));
        var bins = new ArrayList<List<Work>>(); var load = new double[laneCount];
        for (int i=0;i<laneCount;i++) bins.add(new ArrayList<>());
        for (var w : work) {
            int best = 0;
            for (int i=1;i<laneCount;i++) if (load[i]<load[best]) best=i;
            if (w.estimateMs() > maxLaneMs - load[best]) { owner.add(w); continue; }
            bins.get(best).add(w); load[best]+=w.estimateMs();
        }
        var lanes = new ArrayList<Lane>();
        for (int i=0;i<laneCount;i++) lanes.add(new Lane(bins.get(i),load[i]));
        return new Plan(lanes, owner);
    }
}
