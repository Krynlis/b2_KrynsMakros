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
    private record Bar(String title,float value) {}
    private final Map<UUID,Bar> observed=new HashMap<>();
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
        if (mc.player!=null) for (var effect:mc.player.getActiveEffects()) {
            if (effect.showIcon()) top=Math.max(top,effect.getEffect().value().isBeneficial()?30:56);
        }
        return top;
    }

    void reset() {
        observed.clear();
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
            if (cfg.mcLevels) readBars((BossBarsAccessor)mc.gui.hud.getBossOverlay());
            else observed.clear();
        }
        if (cfg.mcLevels && !data.levels.equals(cfg.skillLevels)) {
            cfg.skillLevels=new LinkedHashMap<>(data.levels);
            if (saveAt==0 || saveAt>now+1500) saveAt=now+1500;
        }
        if (cfg.mcLevels && !data.progress.equals(cfg.skillProgress)) {
            cfg.skillProgress=new LinkedHashMap<>(data.progress);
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

    record BossFrame(Box bounds,float zoom) {}
    record SkillBar(McMmo.XpBar xp,double fraction) {}
    private static final int BAR_WIDTH=182,BAR_HEIGHT=17,BAR_STEP=19;
    private static final SkillBar EXAMPLE=new SkillBar(new McMmo.XpBar("Bergbau",42,650,1000),0.65);

    static BossFrame bossFrame(int w,int h,SuiteData.Tile tile,int count,int vanillaCount) {
        int height=BAR_HEIGHT+BAR_STEP*(count-1);
        float zoom=Math.min(tile.zoom()/100f,Math.min(w/(float)BAR_WIDTH,h/(float)height));
        int bw=Math.min(w,(int)Math.ceil(BAR_WIDTH*zoom));
        int bh=Math.min(h,(int)Math.ceil(height*zoom));
        int x=(int)Math.round(tile.pos().x()*(w-bw));
        int y=(int)Math.round(tile.pos().y()*(h-bh));
        // Vanilla starts at y=12 and stops before the next row reaches one third of the screen.
        if(vanillaCount>0 && x<w/2+91 && x+bw>w/2-91){
            int shown=Math.min(vanillaCount,Math.max(1,Math.ceilDiv(h/3-12,BAR_STEP)));
            y=Math.min(h-bh,Math.max(y,shown*BAR_STEP+1));
        }
        return new BossFrame(new Box(x,y,bw,bh),zoom);
    }

    private SkillBar skillBar(LerpingBossEvent event) {
        if(event.shouldPlayBossMusic() || event.shouldDarkenScreen() || event.shouldCreateWorldFog())return null;
        String title=event.getName().getString();
        if(!titles.containsKey(title)){
            if(titles.size()>=16)titles.clear();
            titles.put(title,McMmo.parseBar(title));
        }
        var bar=titles.get(title);
        if(bar==null)return null;
        float progress=event.getProgress();
        return Float.isFinite(progress)?new SkillBar(bar,bar.fraction(progress)):null;
    }

    public static Collection<LerpingBossEvent> drawBossBars(GuiGraphicsExtractor g,Collection<LerpingBossEvent> events) {
        var mod=Inventarmakros.instance;
        if(mod==null || !mod.active())return events;
        var cfg=mod.settings;
        var tile=cfg.suite.tile(SuiteData.SKILL_BAR);
        var vanilla=new ArrayList<LerpingBossEvent>(events.size());
        var skills=new ArrayList<SkillBar>();
        for(var event:events){
            var skill=mod.mmo.skillBar(event);
            if(skill==null)vanilla.add(event);
            else skills.add(skill);
        }
        if(skills.isEmpty())return events;
        if(tile.visible()){
            var ui=new Ui(g,cfg.face.select(Minecraft.getInstance().font),-1,-1,PANEL,cfg.theme);
            paintBossBars(g,ui,tile,skills,vanilla.size());
        }
        return vanilla;
    }

    static Box bossPreview(GuiGraphicsExtractor g,Ui ui,SuiteData.Tile tile) {
        return paintBossBars(g,ui,tile,List.of(EXAMPLE),0);
    }

    private static Box paintBossBars(GuiGraphicsExtractor g,Ui ui,SuiteData.Tile tile,List<SkillBar> skills,int vanillaCount) {
        var frame=bossFrame(g.guiWidth(),g.guiHeight(),tile,skills.size(),vanillaCount);
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(frame.bounds().x(),frame.bounds().y()).scale(frame.zoom());
            var bars=Bars.of(g);
            int color=(Math.round(tile.opacity()*2.55f)<<24)|0x192128;
            int y=0;
            for(var skill:skills){
                var bar=skill.xp();
                var panel=new Box(0,y,BAR_WIDTH,BAR_HEIGHT);
                ui.rounded(panel,color);
                ui.fit(panel.part(5,1,86,11),bar.skill()+" · Level "+bar.level(),TEXT,BODY);
                if(bar.target()>0)ui.right(panel.part(92,1,61,11),bar.current()+" / "+bar.target()+" XP",MUTED,CAPTION);
                ui.right(panel.part(154,1,23,11),Math.round(skill.fraction()*100)+" %",ACCENT,BODY);
                bars.draw(ui,"boss:"+bar.skill()+":"+bar.level(),panel.part(5,12,172,2),0,172,skill.fraction(),ACCENT);
                y+=BAR_STEP;
            }
        }finally{pose.popMatrix();}
        return frame.bounds();
    }

    void readBars(BossBarsAccessor overlay) {
        var bars=overlay.inventarmakros$bars();
        observed.keySet().retainAll(bars.keySet());
        bars.forEach((id,event)->{
            var sample=new Bar(event.getName().getString(),event.getProgress());
            if (!sample.equals(observed.put(id,sample))) data.experienceBar(sample.title(),sample.value());
        });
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
            // Only automatic placement follows the changing heights of notices and status icons.
            int margin=position==null?top:5;
            Layout layout=Layout.of(width,height-margin-26,count,clocks,percent);
            int w=(int)Math.ceil(layout.width()*layout.scale());
            int h=(int)Math.ceil(layout.height(clocks)*layout.scale());
            int left=position==null?width-5-w:(int)Math.round(position.x()*(width-w));
            int y=position==null?top:(int)Math.round(position.y()*(height-h));
            return new Frame(layout,new Box(left,y,w,h),clocks);
        }
    }

    // Layout in unscaled GUI units, measured before placing the combined HUD.
    record Layout(float scale,int columns,int rows,int cell,int line,int clockLine) {
        int width() { return columns*cell+6; }
        int levelHeight() { return rows==0?0:17+rows*line; }
        int timerTop() { return rows==0?0:levelHeight()+2; }
        int height(int clocks) { return clocks==0?levelHeight():timerTop()+clocks*clockLine+5; }
        private static int fixed(int rows,int clocks) {
            return (rows>0?17:0)+(clocks>0?5:0)+(rows>0 && clocks>0?2:0);
        }
        static Layout of(int screenWidth,int height,int count,int clocks,int percent) {
            int room=screenWidth/2-7;
            int fixed=fixed(count,clocks);
            float requested=percent/100f;
            float one=Math.min(room/102f,height/(float)Math.max(1,fixed+8*count+10*clocks));
            int half=Math.ceilDiv(count,2);
            float two=Math.min(room/150f,height/(float)Math.max(1,fixed+8*half+10*clocks));
            boolean split=count>1 && (fixed+count*10+clocks*13)*requested>height
                && two>=Math.min(one,requested);
            int rows=split?half:count, columns=split?2:1;
            float scale=Math.min(requested,split?two:one);
            int cell=Math.min(96,((int)(room/scale+0.0001f)-6)/columns);
            int space=(int)(height/scale+0.0001f)-fixed;
            int line=rows==0?10:Math.min(10,(space-10*clocks)/rows);
            int clockLine=clocks==0?13:Math.min(13,(space-line*rows)/clocks);
            return new Layout(scale,columns,rows,cell,line,clockLine);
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

    static void preview(GuiGraphicsExtractor g,Ui ui,Settings cfg,Box area) {
        ui.rounded(area,0xFF77969B);
        float zoom=cfg.mcScale/100f;
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(area.x()+(area.w()-102*zoom)/2,area.y()+(area.h()-27*zoom)/2).scale(zoom);
            ui.rounded(new Box(0,0,102,27),cfg.mcPanelColor());
            Bars bars=Bars.of(g);
            skill(ui,bars,new Box(3,2,96,10),"Holzfällen","96",false,cfg.mcXp?0.65:null);
            timer(ui,bars,new Box(0,12,102,13),"Baumfäller",McMmo.Timer.example(0),0);
        } finally { pose.popMatrix(); }
    }

    static void draw(GuiGraphicsExtractor g,Settings cfg,McMmo data,int top,long now) {
        int count=cfg.mcLevels?data.levels.size()-(data.levels.containsKey(McMmo.POWER)?1:0):0;
        int clocks=cfg.mcCooldowns?data.timers.size():0;
        if (count==0 && clocks==0) return;
        Frame frame=Frame.of(g.guiWidth(),g.guiHeight(),top,count,clocks,cfg.mcScale,cfg.mcPosition);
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
        if (layout.columns()==2) ui.fill(panel.part(w/2,16,1,rows*line-1),BORDER);
        int i=0;
        for (String name:data.ordered(cfg.mcOrder)) {
            Integer level=data.levels.get(name);
            if (level==null) continue;
            Box row=panel.part(3+i/rows*cell,15+i%rows*line,cell,line);
            skill(ui,bars,row,name,level.toString(),data.highlight(name,now),cfg.mcXp?data.progress.get(name):null);
            i++;
        }
    }
}
