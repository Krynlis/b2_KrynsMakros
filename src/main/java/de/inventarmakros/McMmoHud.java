package de.inventarmakros;

import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.*;
import static de.inventarmakros.Ui.*;

final class McMmoHud {
    private final Inventarmakros mod;
    final McMmo data=new McMmo();
    private long nextRead,saveAt;
    private boolean sending;
    private Objective automaticBoard;

    McMmoHud(Inventarmakros mod) { this.mod=mod; }

    void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("inventarmakros","mcmmo"),(g,t)->{
            Minecraft mc=Minecraft.getInstance();
            if (!mod.active() || mc.player==null || mc.gui.screen()!=null || mc.gui.hud.isHidden()) return;
            draw(g,mod.settings,data,defaultTop(mc),Inventarmakros.now());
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

    void outgoing(String command,long now) {
        if (!sending) {
            data.requested(command,now,false);
            if (command.equalsIgnoreCase(McMmo.STATS) || command.toLowerCase(Locale.ROOT).startsWith(McMmo.COOLDOWNS))
                automaticBoard=null;
        }
    }

    boolean hide(Objective obj) {
        if (mod.settings.hideSidebar) return true;
        String kind=McMmo.boardKind(obj.getDisplayName().getString());
        if (data.quiet(kind,Inventarmakros.now())) automaticBoard=obj;
        return automaticBoard==obj &&
            data.automaticResponse(kind);
    }

    void tick(Minecraft mc,long now) {
        Settings cfg=mod.settings;
        if (mc.level==null || mc.player==null) return;
        data.expire(now);
        if (now>=nextRead && (cfg.mcLevels || cfg.mcCooldowns)) {
            nextRead=now+250;
            Scoreboard board=mc.level.getScoreboard();
            PlayerTeam team=board.getPlayersTeam(mc.player.getScoreboardName());
            Objective objective=team==null?null:team.getColor().map(c->board.getDisplayObjective(c.displaySlot())).orElse(null);
            if (objective==null) objective=board.getDisplayObjective(DisplaySlot.SIDEBAR);
            read(objective,now);
        }
        if (cfg.mcLevels && !data.levels.equals(cfg.skillLevels)) {
            cfg.skillLevels=new LinkedHashMap<>(data.levels);
            if (saveAt==0) saveAt=now+1500;
        }
        if (saveAt!=0 && now>=saveAt) flush();
        if (mc.gui.screen()!=null || !mc.player.chatAbilities().canSendCommands()) return;
        String query=data.query(now);
        if (query.isEmpty()) return;
        sending=true;
        try { mc.player.connection.sendCommand(query); }
        finally { sending=false; }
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
        int height(int clocks) { return fixed(rows,clocks)+rows*line+clocks*clockLine; }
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

    private static void timer(Ui ui,Box row,String name,String value) {
        ui.glyph(Icon.CLOCK,row.x()+4,row.y()+(row.h()-7)/2,7);
        ui.fit(row.part(14,0,58,row.h()),name,TEXT,BODY);
        ui.right(row.part(72,0,24,row.h()),value,ACCENT,BODY);
    }

    private static void skill(Ui ui,Box row,String skill,String value,boolean bright) {
        if (bright) {
            ui.fill(row,0x3828524B);
            ui.fill(row.part(0,0,1,row.h()),ACCENT);
        }
        ui.fit(row.part(3,0,row.w()-29,row.h()),skill,bright?HIGHLIGHT:TEXT,CAPTION);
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
            timer(ui,new Box(0,2,102,13),"Baumfäller","2:32");
            skill(ui,new Box(3,15,96,10),"Holzfällen","96",false);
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
            drawPanels(ui,frame.layout(),data,frame.clocks(),cfg.mcPanelColor(),now);
        } finally { pose.popMatrix(); }
    }

    private static void drawPanels(Ui ui,Layout layout,McMmo data,int clocks,int backdrop,long now) {
        int y=0;
        if (clocks>0) {
            int clockH=layout.clockLine();
            Box card=new Box(-102,0,102,clocks*clockH+5);
            ui.rounded(card,backdrop);
            int i=0;
            for (var entry:data.timers.entrySet()) {
                timer(ui,card.part(0,2+(i++)*clockH,102,clockH),entry.getKey(),entry.getValue().text(now));
            }
            y=card.h()+2;
        }
        int rows=layout.rows();
        if (rows==0) return;
        int w=layout.width(),cell=layout.cell(),line=layout.line();
        Box panel=new Box(-w,y,w,rows*line+17);
        ui.rounded(panel,backdrop);
        ui.fit(panel.part(6,1,44,12),"mcMMO",ACCENT,BODY);
        Integer total=data.levels.get(McMmo.POWER);
        ui.right(panel.part(w-52,1,46,12),total==null?"Level":"Σ "+total,TEXT,BODY);
        ui.fill(panel.part(5,13,w-10,1),BORDER);
        if (layout.columns()==2) ui.fill(panel.part(w/2,16,1,rows*line-1),BORDER);
        int i=0;
        for (String name:McMmo.ORDER) {
            Integer level=data.levels.get(name);
            if (level==null) continue;
            Box row=panel.part(3+i/rows*cell,15+i%rows*line,cell,line);
            skill(ui,row,name,level.toString(),data.highlight(name,now));
            i++;
        }
    }
}
