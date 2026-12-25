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
            int effects=0;
            for (var effect:mc.player.getActiveEffects()) {
                if (effect.showIcon()) effects=Math.max(effects,effect.getEffect().value().isBeneficial()?26:52);
            }
            int top=Math.max(effects+4,mod.mix.noticeBottom());
            draw(g,mod.settings,data,top,Inventarmakros.now());
        });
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

    static void draw(GuiGraphicsExtractor g,Settings cfg,McMmo data,int top,long now) {
        int count=cfg.mcLevels?data.levels.size()-(data.levels.containsKey(McMmo.POWER)?1:0):0;
        int clocks=cfg.mcCooldowns?data.timers.size():0;
        if (count==0 && clocks==0) return;
        g.nextStratum();
        Ui ui=new Ui(g,cfg.face.select(Minecraft.getInstance().font),-1,-1,PANEL,cfg.theme);
        int height=g.guiHeight()-top-26;
        int y=top;
        int columns=count>0 && 16+count*10+clocks*13>height?2:1;
        int rows=Math.ceilDiv(count,columns);
        int line=Math.clamp((height-21)/Math.max(1,rows+clocks),7,10);
        int cell=Math.min(96,(g.guiWidth()/2-18)/columns);
        int w=columns*cell+6,x=g.guiWidth()-w-5;
        int backdrop=0xCE192128;
        if (clocks>0) {
            int clockH=Math.min(13,Math.max(line,(height-rows*line-23)/clocks));
            Box card=new Box(g.guiWidth()-107,y,102,clocks*clockH+5);
            ui.rounded(card,backdrop);
            int i=0;
            for (var entry:data.timers.entrySet()) {
                int dy=2+(i++)*clockH;
                var timer=entry.getValue();
                ui.glyph(Icon.CLOCK,card.x()+4,y+dy+(clockH-7)/2,7);
                ui.fit(card.part(14,dy,58,clockH),entry.getKey(),TEXT,BODY);
                ui.right(card.part(72,dy,24,clockH),timer.text(now),ACCENT,BODY);
            }
            y+=card.h()+2;
        }
        if (count==0) return;
        Box panel=new Box(x,y,w,rows*line+17);
        ui.rounded(panel,backdrop);
        ui.fit(panel.part(6,1,44,12),"mcMMO",ACCENT,BODY);
        Integer total=data.levels.get(McMmo.POWER);
        ui.right(panel.part(w-52,1,46,12),total==null?"Level":"Σ "+total,TEXT,BODY);
        ui.fill(panel.part(5,13,w-10,1),BORDER);
        if (columns==2) ui.fill(panel.part(w/2,16,1,rows*line-1),BORDER);
        int i=0;
        for (String skill:McMmo.ORDER) {
            Integer level=data.levels.get(skill);
            if (level==null) continue;
            int dx=3+i/rows*cell,dy=15+i%rows*line;
            boolean bright=data.highlight(skill,now);
            if (bright) {
                ui.fill(panel.part(dx,dy,cell,line),0x3828524B);
                ui.fill(panel.part(dx,dy,1,line),ACCENT);
            }
            ui.fit(panel.part(dx+3,dy,cell-29,line),skill,bright?HIGHLIGHT:TEXT,CAPTION);
            ui.right(panel.part(dx+cell-26,dy,23,line),level.toString(),ACCENT,BODY);
            i++;
        }
    }
}
