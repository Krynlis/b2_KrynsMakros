package de.inventarmakros;

import java.util.*;
import de.inventarmakros.mixin.BossBarsAccessor;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.*;
import static de.inventarmakros.Ui.*;

public final class McMmoHud {
    private final Inventarmakros mod;
    final McMmo data=new McMmo();
    private long nextRead,saveAt;
    private boolean sending;
    private Objective automaticBoard;
    private final Map<String,McMmo.XpBar> titles=new HashMap<>();

    McMmoHud(Inventarmakros mod) { this.mod=mod; }

    void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("inventarmakros","mcmmo"),(g,t)->{
            Minecraft mc=Minecraft.getInstance();
            if (!mod.active() || mc.player==null || mc.gui.screen()!=null || mc.gui.hud.isHidden()) return;
            var cfg=mod.settings;
            var ui=new Ui(g,cfg.face.select(mc.font),-1,-1,PANEL,cfg.theme);
            new Dashboard(mod,cfg,false).draw(g,ui,-1,-1,Inventarmakros.now());
        });
    }

    int defaultTop(Minecraft mc) {
        int top=mod.mix.noticeBottom();
        if(mc.player!=null){
            int count=0;
            for(var effect:mc.player.getActiveEffects())if(effect.showIcon())count++;
            if(count>0)top=Math.max(top,EffectPanel.bottom(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),count));
        }
        return top;
    }

    void reset() {
        titles.clear();
        if (mod.settings!=null && mod.settings.enabled) flush();
        saveAt=0;
        data.reset();
        nextRead=0;
        automaticBoard=null;
    }

    private void flush() {
        if (saveAt==0) return;
        saveAt=0;
        mod.save(mod.settings);
    }

    boolean message(String text) {
        Minecraft mc=Minecraft.getInstance();
        String item=mc.player==null?"":BuiltInRegistries.ITEM.getKey(mc.player.getMainHandItem().getItem()).getPath();
        return data.message(text,item,Inventarmakros.now());
    }

    void outgoing(String command,long now,boolean macro) {
        if (!sending) {
            data.requested(command,now,macro);
            if (command.equalsIgnoreCase(McMmo.STATS) || command.toLowerCase(Locale.ROOT).startsWith(McMmo.COOLDOWNS))
                automaticBoard=null;
        }
    }

    boolean hide(Objective obj) {
        if (mod.settings.hideServerSidebar) return true;
        String kind=McMmo.boardKind(obj.getDisplayName().getString());
        if (data.quiet(kind,Inventarmakros.now())) automaticBoard=obj;
        return automaticBoard==obj &&
            data.automaticResponse(kind);
    }

    void tick(Minecraft mc,long now) {
        Settings cfg=mod.settings;
        if (mc.level==null || mc.player==null) return;
        data.expire(now);
        if (now>=nextRead) {
            nextRead=now+250;
            Scoreboard board=mc.level.getScoreboard();
            PlayerTeam team=board.getPlayersTeam(mc.player.getScoreboardName());
            Objective objective=team==null?null:team.getColor().map(c->board.getDisplayObjective(c.displaySlot())).orElse(null);
            if (objective==null) objective=board.getDisplayObjective(DisplaySlot.SIDEBAR);
            mod.suite.scoreboard(objective,now);
            if(cfg.mcLevels||cfg.mcCooldowns)read(objective,now);
        }
        if(cfg.mcLevels)readBars(((BossBarsAccessor)mc.gui.hud.getBossOverlay()).inventarmakros$bars().values());
        if (cfg.mcLevels && !data.levels.equals(cfg.skillLevels)) {
            cfg.skillLevels=new LinkedHashMap<>(data.levels);
            if (saveAt==0 || saveAt>now+1500) saveAt=now+1500;
        }
        if (cfg.mcLevels && (!data.progress.equals(cfg.skillProgress) || !data.xpAmounts.equals(cfg.skillXp))) {
            cfg.skillProgress=new LinkedHashMap<>(data.progress);
            cfg.skillXp=new LinkedHashMap<>(data.xpAmounts);
            // Batch XP-only changes while mining or chopping, and flush on disconnect.
            if (saveAt==0) saveAt=now+20000;
        }
        if (saveAt!=0 && now>=saveAt) flush();
        if (mc.gui.screen()!=null || !mc.player.chatAbilities().canSendCommands()) return;
        if (!mod.suite.sync.ready(now)||mod.warps.busy()||mc.gui.overlay()!=null||!mc.player.isAlive())return;
        String query=data.query(now);
        if (query.isEmpty()) return;
        sending=true;
        try { mc.player.connection.sendCommand(query); }
        finally { sending=false; }
    }

    private McMmo.XpBar skillBar(LerpingBossEvent event) {
        if(event.shouldPlayBossMusic() || event.shouldDarkenScreen() || event.shouldCreateWorldFog())return null;
        String title=event.getName().getString();
        if(!titles.containsKey(title)){
            if(titles.size()>=16)titles.clear();
            titles.put(title,McMmo.parseBar(title));
        }
        return titles.get(title);
    }

    public static Collection<LerpingBossEvent> vanillaBars(Collection<LerpingBossEvent> events) {
        var mod=Inventarmakros.instance;
        if(mod==null || !mod.active())return events;
        return mod.mmo.filterBars(events);
    }

    Collection<LerpingBossEvent> filterBars(Collection<LerpingBossEvent> events) {
        var vanilla=new ArrayList<LerpingBossEvent>(events.size());
        for(var event:events)if(skillBar(event)==null)vanilla.add(event);
        return vanilla.size()==events.size()?events:vanilla;
    }

    void readBars(Collection<LerpingBossEvent> events) {
        // Only the highlight expires. The figures belong to the skill's current level.
        data.liveBars.clear();
        for(var event:events){
            var bar=skillBar(event);
            if(bar!=null)data.experienceBar(bar,event.getProgress());
        }
    }

    void read(Objective objective,long now) {
        String kind=objective==null?"":McMmo.boardKind(objective.getDisplayName().getString());
        if (objective!=automaticBoard || kind.isEmpty()) automaticBoard=null;
        if (kind.isEmpty()) {
            data.board("",Map.of(),now);
            return;
        }
        Scoreboard board=objective.getScoreboard();
        var rows=new LinkedHashMap<String,String>();
        for (var entry:board.listPlayerScores(objective)) {
            if (entry.isHidden()) continue;
            var team=board.getPlayersTeam(entry.owner());
            String label=PlayerTeam.formatNameForTeam(team,entry.ownerName()).getString();
            String number=entry.formatValue(objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT)).getString();
            rows.put(label,number);
        }
        data.board(kind,rows,now);
        if (data.quiet(kind,now)) automaticBoard=objective;
    }

    // Fractions of the free space keep the entire HUD on screen as its content changes.
    record Position(double x,double y) {
        Position {
            x=Double.isFinite(x)?Math.clamp(x,0,1):1;
            y=Double.isFinite(y)?Math.clamp(y,0,1):0;
        }
        static Position at(int width,int height,Box box,double left,double top) {
            return new Position(left/Math.max(1,width-box.w()),top/Math.max(1,height-box.h()));
        }
    }

    record Frame(Layout layout,Box bounds,int clocks) {
        static Frame of(int width,int height,int top,int count,int clocks,int percent,Position position) {
            return of(width,height,top,count,clocks,percent,position,0);
        }
        static Frame of(int width,int height,int top,int count,int clocks,int percent,Position position,int details) {
            // Only automatic placement follows the changing heights of notices and status icons.
            int margin=position==null?top:5;
            Layout layout=Layout.of(width,height-margin-26,count,clocks,percent,details);
            int w=(int)Math.ceil(layout.width()*layout.scale());
            int h=(int)Math.ceil(layout.height(clocks)*layout.scale());
            int left=position==null?width-5-w:(int)Math.round(position.x()*(width-w));
            int y=position==null?top:(int)Math.round(position.y()*(height-h));
            return new Frame(layout,new Box(left,y,w,h),clocks);
        }
    }

    // Layout in unscaled GUI units, measured before placing the combined HUD.
    private static final int DETAIL_HEIGHT=9;
    record Layout(float scale,int columns,int rows,int cell,int line,int clockLine,int extra) {
        int width() { return columns*cell+6; }
        int levelHeight() { return rows==0?0:17+rows*line+extra; }
        int timerTop() { return rows==0?0:levelHeight()+2; }
        int height(int clocks) { return clocks==0?levelHeight():timerTop()+clocks*clockLine+5; }
        private static int fixed(int rows,int clocks) {
            return (rows>0?17:0)+(clocks>0?5:0)+(rows>0 && clocks>0?2:0);
        }
        static Layout of(int screenWidth,int height,int count,int clocks,int percent) {
            return of(screenWidth,height,count,clocks,percent,0);
        }
        static Layout of(int screenWidth,int height,int count,int clocks,int percent,int details) {
            int room=screenWidth/2-7;
            int base=fixed(count,clocks);
            int fixed=base+details*DETAIL_HEIGHT;
            float requested=percent/100f;
            float one=Math.min(room/102f,height/(float)Math.max(1,fixed+8*count+10*clocks));
            int half=Math.ceilDiv(count,2);
            int splitFixed=base+Math.min(details,half)*DETAIL_HEIGHT;
            float two=Math.min(room/150f,height/(float)Math.max(1,splitFixed+8*half+10*clocks));
            boolean split=count>1 && (fixed+count*10+clocks*13)*requested>height
                && two>=Math.min(one,requested);
            int rows=split?half:count, columns=split?2:1;
            if(split)fixed=splitFixed;
            float scale=Math.min(requested,split?two:one);
            int cell=Math.min(96,((int)(room/scale+0.0001f)-6)/columns);
            int space=(int)(height/scale+0.0001f)-fixed;
            int line=rows==0?10:Math.min(10,(space-10*clocks)/rows);
            int clockLine=clocks==0?13:Math.min(13,(space-line*rows)/clocks);
            return new Layout(scale,columns,rows,cell,line,clockLine,fixed-base);
        }
    }

    // Both HUD and preview use a uniform scale and translation. Snap the origin and
    // thickness separately so adjacent rows never alternate between e.g. 3 and 4 px.
    record Bars(int guiScale,float pixels,float left,float top,int thickness) {
        static Bars of(GuiGraphicsExtractor g) {
            var pose=g.pose();
            return grid(Minecraft.getInstance().getWindow().getGuiScale(),pose.m00(),pose.m20(),pose.m21());
        }
        static Bars grid(int guiScale,float zoom,float x,float y) {
            float pixels=guiScale*zoom;
            return new Bars(guiScale,pixels,x*guiScale,y*guiScale,Math.max(1,Math.round(pixels)));
        }
        Box track(Box row,int inset,int width) {
            return new Box(Math.round(left+(row.x()+inset)*pixels),
                Math.round(top+(row.y()+row.h())*pixels)-thickness,Math.round(width*pixels),thickness);
        }
        void draw(Ui ui,String id,Box row,int inset,int width,double fraction,int color) {
            ui.pixelBar(id,track(row,inset,width),guiScale,fraction,color);
        }
    }

    private static void timer(Ui ui,Bars bars,Box row,String name,McMmo.Timer timer,long now) {
        int textHeight=row.h();
        if (!timer.active()) {
            textHeight--;
            bars.draw(ui,"cooldown:"+name,row,14,58,timer.remaining(now),ACCENT);
        }
        ui.glyph(Icon.CLOCK,row.x()+4,row.y()+(textHeight-7)/2,7);
        ui.fit(row.part(14,0,58,textHeight),name,TEXT,BODY);
        ui.right(row.part(72,0,24,textHeight),timer.text(now),ACCENT,BODY);
    }

    private static void skill(Ui ui,Bars bars,Box row,String skill,String value,boolean bright,Double xp) {
        if (bright) {
            ui.fill(row,0x3828524B);
            ui.fill(row.part(0,0,1,row.h()),ACCENT);
        }
        int textHeight=row.h();
        if (xp!=null) {
            textHeight--;
            bars.draw(ui,"skill:"+skill+":"+value,row,3,row.w()-29,xp,bright?HIGHLIGHT:ACCENT);
        }
        ui.fit(row.part(3,0,row.w()-29,textHeight),skill,bright?HIGHLIGHT:TEXT,CAPTION);
        ui.right(row.part(row.w()-26,0,23,row.h()),value,ACCENT,BODY);
    }

    private static void xpDetails(Ui ui,Box row,String amount,Double fraction,boolean bright) {
        if(bright){
            ui.fill(row,0x3828524B);
            ui.fill(row.part(0,0,1,row.h()),ACCENT);
        }
        String text=amount==null?"— XP":amount.replace("/"," / ")+" XP";
        ui.fit(row.part(3,0,row.w()-30,row.h()),text,MUTED,0.61f);
        if(fraction!=null)ui.right(row.part(row.w()-26,0,23,row.h()),Math.round(fraction*100)+" %",ACCENT,CAPTION);
    }

    static void preview(GuiGraphicsExtractor g,Ui ui,Settings cfg,Box area) {
        ui.rounded(area,0xFF77969B);
        int height=27+(cfg.mcXp?DETAIL_HEIGHT:0);
        float zoom=Math.min(cfg.mcScale/100f,area.h()/(float)height);
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(area.x()+(area.w()-102*zoom)/2,area.y()+(area.h()-height*zoom)/2).scale(zoom);
            ui.rounded(new Box(0,0,102,height),cfg.mcPanelColor());
            Bars bars=Bars.of(g);
            skill(ui,bars,new Box(3,2,96,10),"Holzfällen","96",false,cfg.mcXp?0.65:null);
            if(cfg.mcXp)xpDetails(ui,new Box(3,12,96,DETAIL_HEIGHT),"650/1000",0.65,false);
            timer(ui,bars,new Box(0,height-15,102,13),"Baumfäller",McMmo.Timer.example(0),0);
        } finally { pose.popMatrix(); }
    }

    static Frame frame(GuiGraphicsExtractor g,Settings cfg,McMmo data,int top) {
        int count=cfg.mcLevels?data.levels.size()-(data.levels.containsKey(McMmo.POWER)?1:0):0;
        int clocks=cfg.mcCooldowns?data.timers.size():0;
        if (count==0 && clocks==0) return null;
        int details=cfg.mcLevels && cfg.mcXp?data.detailCount():0;
        return Frame.of(g.guiWidth(),g.guiHeight(),top,count,clocks,cfg.mcScale,cfg.mcPosition,details);
    }
    static void draw(GuiGraphicsExtractor g,Settings cfg,McMmo data,int top,long now) {
        Frame frame=frame(g,cfg,data,top);
        if(frame==null)return;
        g.nextStratum();
        Ui ui=new Ui(g,cfg.face.select(Minecraft.getInstance().font),-1,-1,PANEL,cfg.theme);
        paint(g,ui,cfg,data,frame,now);
    }

    static void paint(GuiGraphicsExtractor g,Ui ui,Settings cfg,McMmo data,Frame frame,long now) {
        Box box=frame.bounds();
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x()+box.w(),box.y()).scale(frame.layout().scale());
            drawPanels(ui,Bars.of(g),frame.layout(),data,frame.clocks(),cfg,now);
        } finally { pose.popMatrix(); }
    }

    private static void drawPanels(Ui ui,Bars bars,Layout layout,McMmo data,int clocks,Settings cfg,long now) {
        int backdrop=cfg.mcPanelColor();
        if (layout.rows()>0) drawLevels(ui,bars,layout,data,cfg,now,backdrop);
        if (clocks>0) {
            int clockH=layout.clockLine();
            Box card=new Box(-102,layout.timerTop(),102,clocks*clockH+5);
            ui.rounded(card,backdrop);
            int i=0;
            for (var entry:data.timers.entrySet()) {
                timer(ui,bars,card.part(0,2+(i++)*clockH,102,clockH),entry.getKey(),entry.getValue(),now);
            }
        }
    }

    private static void drawLevels(Ui ui,Bars bars,Layout layout,McMmo data,Settings cfg,long now,int backdrop) {
        int rows=layout.rows();
        int w=layout.width(),cell=layout.cell(),line=layout.line();
        Box panel=new Box(-w,0,w,layout.levelHeight());
        ui.rounded(panel,backdrop);
        ui.fit(panel.part(6,1,44,12),"mcMMO",ACCENT,BODY);
        Integer total=data.levels.get(McMmo.POWER);
        ui.right(panel.part(w-52,1,46,12),total==null?"Level":"Σ "+total,TEXT,BODY);
        ui.fill(panel.part(5,13,w-10,1),BORDER);
        ui.fill(panel.part(5,13,14,1),ACCENT);
        if (layout.columns()==2) ui.fill(panel.part(w/2,16,1,layout.levelHeight()-18),BORDER);
        int i=0,offset=0;
        for (String name:data.ordered(cfg.mcOrder)) {
            Integer level=data.levels.get(name);
            if (level==null) continue;
            if(i%rows==0)offset=0;
            Box row=panel.part(3+i/rows*cell,15+i%rows*line+offset,cell,line);
            boolean details=cfg.mcXp && McMmo.earnsXp(name);
            boolean bright=data.highlight(name,now) || details && data.liveBars.containsKey(name);
            Double fraction=details?data.progress.get(name):null;
            skill(ui,bars,row,name,level.toString(),bright,fraction);
            if(details){
                xpDetails(ui,row.part(0,line,cell,DETAIL_HEIGHT),data.xpAmounts.get(name),fraction,bright);
                offset+=DETAIL_HEIGHT;
            }
            i++;
        }
    }
}
