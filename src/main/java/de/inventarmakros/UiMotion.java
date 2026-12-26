package de.inventarmakros;

import java.util.HashMap;
import java.util.Map;

/** Render-thread transitions. The clock drives paint only, never layout or input. */
final class UiMotion {
    enum Kind { BUTTON, ROW_HOVER, SELECT, SWITCH, SLIDER, DIALOG, BAR }
    private record Key(Kind kind,Ui.Box box) {}
    private static final class Tween {
        float from,to;
        long start,seen;
        float value(long now,int duration){
            float t=Math.clamp((now-start)/(float)duration,0f,1f);
            return from+(to-from)*t*t*(3-2*t);
        }
    }
    private final Map<Key,Tween> active=new HashMap<>();
    private int screen;
    private long now,cleaned;
    private boolean enabled;

    void begin(long time,int screenId,boolean animate){
        now=time;
        if(screen!=screenId || enabled!=animate){
            active.clear();
            screen=screenId;
            enabled=animate;
        }
        if(now-cleaned>=500){
            active.values().removeIf(t->now-t.seen>300);
            cleaned=now;
        }
    }

    float sample(Kind kind,Ui.Box box,float target){
        if(!enabled)return target;
        var key=new Key(kind,box);
        var tween=active.get(key);
        boolean stable=kind==Kind.BAR || kind==Kind.SWITCH;
        if(tween==null){
            if(target==0 && !stable)return 0;
            tween=new Tween();
            active.put(key,tween);
            tween.start=now;
            tween.from=stable?target:0;
            tween.to=target;
        }
        int duration=switch(kind){
            case BAR -> 210;
            case SWITCH,DIALOG -> 165;
            default -> 115;
        };
        if(now-tween.seen>250 && tween.seen!=0){
            tween.start=now;
            tween.from=stable?target:0;
            tween.to=target;
        }
        if(tween.to!=target){
            // Countdowns and level resets must stay exact.
            tween.from=kind==Kind.BAR && target<tween.to ? target : tween.value(now,duration);
            tween.to=target;
            tween.start=now;
        }
        tween.seen=now;
        if(now-tween.start>=duration){
            if(!stable && target==0)active.remove(key);
            return target;
        }
        return tween.value(now,duration);
    }
}
