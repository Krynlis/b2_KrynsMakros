package de.inventarmakros;

import java.util.HashMap;
import java.util.Map;

/** Render-thread transitions. The clock drives paint only, never layout or input. */
final class UiMotion {
    enum Kind { BUTTON, ROW_HOVER, SELECT, SWITCH, SLIDER, DIALOG }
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
    private static final class Fill {
        float from,to;
        long start,seen;
        int duration;

        float value(long now){
            if(now-start>=duration)return to;
            // Ease out without a slow first frame when XP arrives every tick.
            float left=1-Math.clamp((now-start)/(float)duration,0f,1f);
            return from+(to-from)*(1-left*left*left);
        }
    }
    private final Map<String,Fill> fills=new HashMap<>();
    private int screen;
    private long now,cleaned;
    private boolean enabled;

    void begin(long time,int screenId,boolean animate){
        now=time;
        if(screen!=screenId || enabled!=animate){
            active.clear();
            fills.clear();
            screen=screenId;
            enabled=animate;
        }
        if(now-cleaned>=500){
            active.values().removeIf(t->now-t.seen>300);
            fills.values().removeIf(f->now-f.seen>750);
            cleaned=now;
        }
    }

    // Key by content, not by coordinates. Resizing, dragging and sorting keep the same fill.
    float progress(String id,float target){
        target=Math.clamp(target,0f,1f);
        if(!enabled)return target;
        var fill=fills.get(id);
        if(fill==null || now-fill.seen>750){
            fill=new Fill();
            fills.put(id,fill);
            fill.start=now;
            fill.duration=420;
        }else if(target>fill.to){
            fill.from=fill.value(now);
            fill.start=now;
            fill.duration=240;
        }else if(target<fill.to){
            // The target may count down every frame. Never restart its entrance or overstate it.
            fill.from=Math.min(fill.from,target);
        }
        fill.to=target;
        fill.seen=now;
        return fill.value(now);
    }

    float sample(Kind kind,Ui.Box box,float target){
        if(!enabled)return target;
        var key=new Key(kind,box);
        var tween=active.get(key);
        boolean stable=kind==Kind.SWITCH;
        if(tween==null){
            if(target==0 && !stable)return 0;
            tween=new Tween();
            active.put(key,tween);
            tween.start=now;
            tween.from=stable?target:0;
            tween.to=target;
        }
        int duration=switch(kind){
            case SWITCH,DIALOG -> 165;
            default -> 115;
        };
        if(now-tween.seen>250 && tween.seen!=0){
            tween.start=now;
            tween.from=stable?target:0;
            tween.to=target;
        }
        if(tween.to!=target){
            tween.from=tween.value(now,duration);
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
