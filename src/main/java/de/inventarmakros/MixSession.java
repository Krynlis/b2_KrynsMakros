package de.inventarmakros;

import java.util.Map;
import java.util.function.LongUnaryOperator;

/** Runtime state only. Saving a recipe or marking a slot never starts a mix. */
final class MixSession {
    private MixPlan plan;
    private String prepared;
    record Step(int source,String missing,boolean blocked) {}
    static final Step IDLE=new Step(-1,null,false);

    boolean active() { return plan!=null; }
    void start(MixPlan mix) {
        if (!mix.ready()) throw new IllegalArgumentException("Unvollständige Mischung");
        plan=mix;
        prepared=null;
    }
    void stop() { plan=null; prepared=null; }
    void placed() { prepared=null; }
    boolean pending() { return prepared==null; }

    static boolean sourceSlot(int index) { return index>=9 && index<36; }
    static boolean counted(int index,int slot) { return sourceSlot(index) || index==slot && index>=0 && index<9; }

    // Only the main inventory can supply a swap. The marked hotbar slot can supply itself.
    Step next(int slot,int selected,String held,Map<String,Integer> stock,LongUnaryOperator random) {
        if (!active()) return IDLE;
        String missing=plan.missing(stock.keySet());
        if (missing!=null) {
            stop();
            return new Step(-1,missing,false);
        }
        if (slot<0 || slot>8 || !held.isEmpty() && !plan.contains(held)) {
            stop();
            return new Step(-1,null,true);
        }
        if (selected!=slot) return IDLE;
        if (prepared!=null && !prepared.equals(held)) {
            // A manual change or server correction must never cause a loop of swaps.
            stop();
            return new Step(-1,null,true);
        }
        if (prepared==null) prepared=plan.pick(random.applyAsLong(plan.bound()));
        if (prepared.equals(held)) return IDLE;
        int source=stock.get(prepared);
        if (!sourceSlot(source)) {
            stop();
            return new Step(-1,null,true);
        }
        return new Step(source,null,false);
    }
}
