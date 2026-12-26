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
    record Progress(int done,int total,String label){
        int percent(){return Math.round(100f*done/total);}
    }
    Progress progress(long now){
        if(total==0||!running&&now>=hideAt)return null;
        String label=pending.isEmpty()?"Abgleich fertig":(running?"Lade · ":"Offen · ")+pending.iterator().next().label;
        if(pending.size()==1&&pending.contains(Step.QUESTS)&&!sent.contains("quests"))
            label="Quests bei Bewegung";
        if(!running&&pending.size()>1)label+=" +"+(pending.size()-1);
        return new Progress(total-pending.size(),total,label);
    }
    void draw(Ui ui,int width,int height,long now,boolean notice){
        var progress=progress(now);
        if(progress==null)return;
        int w=Math.clamp(width-198,120,202);
        int y=width<2*166+w?height-81:notice?26:7;
        var b=new Box((width-w)/2,y,w,32);
        ui.rounded(b,0xED192128);
        ui.fit(b.part(8,3,w-76,15),progress.label,TEXT,BODY);
        ui.right(b.part(w-70,3,62,15),progress.done+" / "+total+"  ·  "+progress.percent()+" %",ACCENT,CAPTION);
        ui.fill(b.part(8,21,w-16,4),0x554A5965);
        int filled=ui.progressWidth(b.part(8,21,w-16,4),progress.done/(float)total);
        if(filled>0)ui.fill(b.part(8,21,filled,4),ACCENT);
    }
}
