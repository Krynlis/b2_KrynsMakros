package de.inventarmakros;

import java.util.*;
import static de.inventarmakros.Ui.*;

/** Once per connection. Only count actual responses, never a cached value or a sent command. */
final class JoinSync {
    enum Step {
        SIDEBAR("Sidebar"), HOMES("Homes"), QUESTS("Quests"), STATS("mcMMO"),
        COOLDOWNS("Abklingzeiten"), FLIGHT("Flugzeit"), WARPS("Warps"), BALANCE("Guthaben");
        final String label;
        Step(String label){this.label=label;}
    }
    private final EnumSet<Step> pending=EnumSet.noneOf(Step.class);
    private final Set<String> sent=new HashSet<>();
    private long started,hideAt,next,lastTick;
    private int total;
    private boolean running;
    void reset(){pending.clear();sent.clear();total=0;running=false;started=hideAt=next=0;}
    void start(Settings cfg,long now){
        reset();
        if(!cfg.joinSync)return;
        pending.addAll(EnumSet.allOf(Step.class));
        if(!cfg.autoHomes)pending.remove(Step.HOMES);
        if(!cfg.autoPages)pending.remove(Step.WARPS);
        if(!cfg.mcAuto||!cfg.mcLevels)pending.remove(Step.STATS);
        if(!cfg.mcAuto||!cfg.mcCooldowns)pending.remove(Step.COOLDOWNS);
        total=pending.size();
        lastTick=started=now;next=now+1200;running=true;
    }
    void received(Step step){pending.remove(step);}
    boolean ready(long now){return !running||now>=next;}
    void sent(String command,long now){
        if(!running)return;
        sent.add(Rules.key(command).split(" ")[0]);
        next=now+1200;
    }
    String query(long now,boolean free,boolean busy){
        if(!running)return "";
        // Loading screens and open menus must not consume the time reserved for replies.
        if(!free)started+=Math.max(0,now-lastTick);
        lastTick=now;
        if(pending.isEmpty()||now-started>=27000){
            running=false;
            hideAt=now+(pending.isEmpty()?1800:4500);
            return "";
        }
        if(!free||busy||!ready(now)||now-started<1200)return "";
        long elapsed=now-started;
        if(pending.contains(Step.HOMES)&&!sent.contains("homes"))return "homes";
        if(elapsed>=8500&&pending.contains(Step.WARPS)&&!sent.contains("warps"))return "warps";
        if(elapsed>=11500&&pending.contains(Step.BALANCE)&&!sent.contains("bal"))return "bal";
        if(elapsed>=16000&&pending.contains(Step.FLIGHT)&&!sent.contains("tempfly"))return FlightBalance.COMMAND;
        return "";
    }
    void draw(Ui ui,int width,int height,long now){
        if(total==0||!running&&now>=hideAt)return;
        int done=total-pending.size();
        int w=Math.min(154,width-16);
        var b=new Box((width-w)/2,width<2*166+w?height-62:7,w,23);
        ui.rounded(b,0xED192128);
        String label=pending.isEmpty()?"Abgleich fertig":(running?"Lade · ":"Offen · ")+pending.iterator().next().label;
        if(!running&&pending.size()>1)label+=" +"+(pending.size()-1);
        ui.fit(b.part(6,2,w-42,13),label,TEXT,CAPTION);
        ui.right(b.part(w-35,2,29,13),done+"/"+total,ACCENT,CAPTION);
        ui.fill(b.part(6,16,w-12,2),BORDER);
        if(done>0)ui.fill(b.part(6,16,(w-12)*done/total,2),ACCENT);
    }
}
