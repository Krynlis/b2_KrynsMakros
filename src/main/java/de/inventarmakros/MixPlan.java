package de.inventarmakros;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** One unit is 0.01 %. A shared denominator avoids rounding the automatic shares. */
final class MixPlan {
    static final int AUTO=-1, TOTAL=10000;
    private final Map<String,Integer> weights;
    private final long fixed;
    final int autos,rest;
    final String error;

    MixPlan(Map<String,Integer> entries) {
        weights=new LinkedHashMap<>(entries);
        int automatic=0;
        long fixed=0;
        boolean invalid=false;
        for (Integer w:weights.values()) {
            if (w==null) invalid=true;
            else if (w==AUTO) automatic++;
            else if (w<1 || w>TOTAL) invalid=true;
            else fixed+=w;
        }
        autos=automatic;
        this.fixed=fixed;
        rest=(int)Math.max(0,TOTAL-fixed);
        error=invalid?"Erlaubt sind 0,01 bis 100 % oder Rest.":
            fixed>TOTAL?"Die festen Anteile liegen über 100 %.":
            automatic>0 && rest==0?"Kein Anteil für die Restblöcke übrig.":
            !entries.isEmpty() && automatic==0 && rest>0?"Noch "+number(rest)+" % frei · Auf 100 % ergänzen oder Rest wählen.":"";
    }

    // Keep the true automatic fraction for positioning the handle, even for tiny shares.
    double share(String id) {
        int value=weights.get(id);
        return value==AUTO?(double)rest/autos:Math.clamp(value,0,TOTAL);
    }

    int sliderValue(String id,int percent) {
        int current=weights.get(id);
        long otherFixed=fixed-(current>0 && current<=TOTAL?current:0);
        boolean othersAuto=autos>(current==AUTO?1:0);
        long room=TOTAL-otherFixed-(othersAuto?1:0);
        if (room<1) return current;
        // Leave a positive remainder. Preserve exact decimal limits when they are the only way to 100%.
        int max=othersAuto && room>=100?(int)room/100*100:(int)room;
        return Math.min(max,Math.clamp(percent,1,100)*100);
    }

    static int parse(String value) {
        String s=value.strip().replace(',','.');
        if (s.isEmpty()) return AUTO;
        if (!s.matches("[0-9]{1,3}(?:\\.[0-9]{0,2})?")) return 0;
        return new BigDecimal(s).movePointRight(2).intValueExact();
    }
    static String number(int parts) {
        return BigDecimal.valueOf(parts,2).stripTrailingZeros().toPlainString().replace('.',',');
    }
    String autoPercent() {
        if (autos==0 || rest==0) return "0";
        BigDecimal value=BigDecimal.valueOf(rest,2).divide(BigDecimal.valueOf(autos),2,RoundingMode.HALF_UP);
        if (value.signum()==0) return "<0,01";
        return (rest%autos==0?"":"~")+value.stripTrailingZeros().toPlainString().replace('.',',');
    }
    boolean ready() { return !weights.isEmpty() && error.isEmpty(); }
    long bound() { return (long)TOTAL*Math.max(1,autos); }
    String pick(long ticket) {
        if (!ready() || ticket<0 || ticket>=bound()) throw new IllegalArgumentException("Ungültige Mischung");
        for (var entry:weights.entrySet()) {
            int w=entry.getValue();
            ticket-=w==AUTO?rest:(long)w*Math.max(1,autos);
            if (ticket<0) return entry.getKey();
        }
        throw new IllegalStateException("Gewichtung unvollständig");
    }
    String missing(Set<String> stock) {
        for (String id:weights.keySet()) if (!stock.contains(id)) return id;
        return null;
    }
    boolean contains(String id) { return weights.containsKey(id); }
}
