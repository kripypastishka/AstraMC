// SPDX-License-Identifier: GPL-3.0-or-later
package dev.astramc.core;
import java.util.*;
import java.util.concurrent.*;
public final class SelfTest {
    private static int tests;
    static void check(boolean ok) { if (!ok) throw new AssertionError("check " + (tests+1)); tests++; }
    public static void main(String[] args) throws Exception {
        var m = new TickMetrics(50_000_000, 1);
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int i=0;i<4;i++) pool.submit(() -> { for(int j=0;j<1000;j++) m.record(60_000_000); });
        }
        var s=m.snapshot(); check(s.count()==4000); check(s.overBudget()==4000); check(s.meanMillis()==60); check(s.maxNanos()==60_000_000);
        check(m.reportDue(System.nanoTime()+1000));
        var p=LoadPlanner.plan(List.of(new LoadPlanner.Work(1,8,true),new LoadPlanner.Work(2,7,true),new LoadPlanner.Work(3,3,true),new LoadPlanner.Work(4,1,false),new LoadPlanner.Work(5,20,true)),2,10);
        check(p.lanes().stream().allMatch(l->l.estimatedMs()<=10)); check(p.ownerOnly().size()==2);
        check(p.lanes().stream().mapToInt(l->l.work().size()).sum()+p.ownerOnly().size()==5);
        check(LoadPlanner.smooth(10,20,.5)==15);
        try { LoadPlanner.plan(List.of(new LoadPlanner.Work(1,1,true),new LoadPlanner.Work(1,1,false)),1,10); throw new AssertionError(); } catch(IllegalArgumentException ex) { tests++; }
        var d=new OwnerDispatcher(1); var q=new ArrayDeque<Runnable>();
        var a=d.submit(q::add,()->true,()->42); check(!a.isDone());
        check(d.submit(q::add,()->true,()->0).isCompletedExceptionally()); q.remove().run(); check(a.join()==42);
        check(d.submit(Runnable::run,()->false,()->42).isCompletedExceptionally());
        check(d.submit(Runnable::run,()->true,()->7).join()==7);
        var c=d.submit(q::add,()->true,()->{throw new AssertionError("cancelled work ran");}); c.cancel(false); q.remove().run(); check(c.isCancelled());
        check(d.submit(Runnable::run,()->true,()->9).join()==9);
        check(d.submit(r->{throw new RejectedExecutionException();},()->true,()->0).isCompletedExceptionally());
        check(d.submit(Runnable::run,()->true,()->5).join()==5);
        System.out.println("PASS: "+tests+" assertions");
    }
}
