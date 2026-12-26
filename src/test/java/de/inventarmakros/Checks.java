package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static de.inventarmakros.ServerToggles.State.*;

public final class Checks {
    private static int checked;
    private static void eq(Object expected,Object actual) {
        checked++;
        if (!Objects.equals(expected,actual))
            throw new AssertionError("#"+checked+" expected "+expected+" but got "+actual);
    }
    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Invalid input accepted"); }
        catch (IllegalArgumentException ex) { checked++; }
    }
    private static String header(int size,int page,int total) {
        return "Es existieren "+size+" Warp-Punkte. Zeige "+page+" von "+total+" an.";
    }

    private static void weather() throws Exception {
        // Two separate flakes, one crossing the left/right boundary of the repeating tile.
        int[] pixels=new int[16*16];
        for(int y=7;y<=8;y++) for(int x:new int[]{15,0,7,8}) pixels[y*16+x]=0xFF2266CC;
        eq(pixels,WeatherSprites.shrink(pixels,16,16,1f).pixels());
        eq(true,Arrays.stream(WeatherSprites.shrink(pixels,16,16,0f).pixels()).allMatch(p->p==0));
        var half=WeatherSprites.shrink(pixels,16,16,0.5f);
        int w=half.width(),h=half.height();
        for(int y=0;y<h;y++) for(int x=0;x<w;x++){
            double u=(x+0.5)*16/w,v=(y+0.5)*16/h;
            boolean flake=Math.abs(v-8)<0.5 && (Math.abs(u-8)<0.5 || u<0.5 || u>15.5);
            eq(flake?0xFF2266CC:0,half.pixels()[y*w+x]);
        }
        Path file=Files.createTempFile("weather-settings-", ".json");
        try {
            Files.writeString(file,"{}");
            Settings cfg=Settings.load(file);
            eq(100,cfg.weatherSize);
            eq(1f,cfg.weatherScale());
            eq(0,Settings.weatherSlider(-1));
            eq(100,Settings.weatherSlider(2));
            for(int i=0;i<=100;i+=5){
                cfg.weatherSize=Settings.weatherSlider(i/100.0);
                eq(i,cfg.weatherSize);
                eq(i/100f,cfg.weatherScale());
            }
            cfg.weatherSize=0;
            cfg.save(file);
            eq(0f,Settings.load(file).weatherScale());
            cfg.weatherSize=45;
            cfg.copy().save(file);
            eq(0.45f,Settings.load(file).weatherScale());
            cfg.enabled=false;
            eq(1f,cfg.weatherScale());
        } finally { Files.deleteIfExists(file); }
    }

    private static void warps() {
        WarpReader w=new WarpReader();
        String page1="adminshop, angeln, bahnhof, bannershop, bauevent, baumschule, bogen, city, creative, demo1, demo2, endfarm, events, farm, gizeh, grotte, jobcenter, kolosseum, mining, nether";
        String page2="ostern, pyramide, quests, redstone, regeln, rennbahn, shops, spawn, top10, xmas, zoo";
        w.message(header(31,1,2),1);
        eq(false,w.busy());
        w.request("/warps",10);
        w.message("Du bist nicht länger abwesend.",15);
        w.message("Es existieren §d31§7 Warp-Punkte. Zeige §d1§7 von §d2§7 an.",20);
        w.message(page1,30);
        eq(0,w.next(900,true));
        eq(2,w.next(1220,true));
        eq(0,w.next(1300,true));
        w.request("warps 2",1221);
        w.message(header(31,2,2)+"\n"+page2,1320);
        eq(null,w.finish(1520));
        Settings imported=new Settings();
        imported.warps=w.finish(1800);
        eq(List.of((page1+", "+page2).split(", ")),imported.warps);
        var listed=imported.ordered(Settings.Kind.WARPS);
        eq(28,listed.size());
        eq(false,listed.contains("spawn"));
        eq(false,listed.contains("farm"));
        eq(false,listed.contains("nether"));
        eq(true,listed.contains("endfarm"));
        eq(31,imported.warps.size());
        eq(false,w.busy());

        w.request("warps 1",2000);
        w.message(header(5,1,3)+" a, büro",2050);
        eq(2,w.next(3250,true));
        w.request("warps 2",3250);
        w.message(header(5,2,3),3300);
        w.message("c, d",3320);
        eq(3,w.next(4500,true));
        w.request("warps 3",4500);
        w.message(header(5,3,3)+"\nZiel-1",4700);
        eq(List.of("a","büro","c","d","Ziel-1"),w.finish(5150));

        w.request("warps 2",0);
        w.message(header(3,2,2)+"\nz",100);
        eq(1,w.next(1600,true));
        w.request("warps 1",1600);
        w.message(header(3,1,2)+"\na, b",1650);
        eq(List.of("a","b","z"),w.finish(2200));

        w.request("warps",0);
        w.message(header(3,1,2)+"\na, b",10);
        eq(0,w.next(1500,false));
        w.request("warps 2",1800);
        w.message(header(3,2,2)+"\nc",1850);
        eq(List.of("a","b","c"),w.finish(2500));

        w.request("warps",0);
        w.message(header(3,1,2)+"\na, b",100);
        eq(2,w.next(1300,true));
        eq(null,w.finish(13000));
        eq(0,w.next(13000,true));
        eq(false,w.busy());
        eq(true,w.takeError()!=null);
        w.request("warps",0);
        w.message(header(1,1,1)+"\n/other-command",10);
        eq(null,w.finish(400));
        w.reset();
        w.request("warps",0);
        w.message(header(2,1,1)+"\nfarm, farm",100);
        eq(null,w.finish(600));
        eq(false,w.busy());
        w.request("warps",0);
        w.message(header(9,1,999),100);
        eq(false,w.busy());
        w.request("warps",0);
        w.message(header(6,1,1)+"\na, b, c,\nd, e, f",100);
        eq(List.of("a","b","c","d","e","f"),w.finish(600));
    }

    private static void homes() {
        HomeReader h=new HomeReader();
        h.start(0);
        h.message("Deine Homes (2/5): §cBasis, §aDorf",List.of(),100);
        eq(List.of("Basis","Dorf"),h.finish(650));
        h.start(0);
        h.message("Homes:",List.of(),100);
        h.message("Hof, Villa",List.of(),120);
        eq(List.of("Hof","Villa"),h.finish(650));
        h.start(0);
        h.message("Klick zum Teleportieren",List.of("/home Mine","/home Farm","/warp City","/home a b"),10);
        eq(List.of("Mine","Farm"),h.finish(500));
        h.start(0);
        h.message("Du hast noch keine Homes gesetzt.",List.of(),10);
        eq(List.of(),h.finish(510));
        h.start(0);
        h.message("Alice: Homes: Fake",List.of(),10);
        eq(null,h.finish(6000));
        eq(false,h.active());
        eq(List.of("Mine","Bau_2","Törchen"),Rules.suggestions(List.of("Mine","mine","Bau_2","Törchen","x y","/quit"),Set.of()));
        eq(List.of(),Rules.suggestions(List.of("Alice","Bob"),Set.of("alice","bob")));
    }

    private static void chatTimestamps() {
        ChatTimestamp morning=()->java.time.LocalTime.of(8,4,9);
        ChatTimestamp night=()->java.time.LocalTime.of(23,59,59);
        ChatTimestamp midnight=()->java.time.LocalTime.MIDNIGHT;
        ChatTimestamp inactive=()->null;
        var msg=Component.literal("Hallo\nWelt").withColor(0x12ABCD);
        eq(true,morning.inventarmakros$display(msg,false)==msg);
        var rendered=morning.inventarmakros$display(msg,true);
        eq("[08:04:09] Hallo\nWelt",rendered.getString());
        eq(rendered.getString(),morning.inventarmakros$display(msg,true).getString());
        eq("[23:59:59] Hallo\nWelt",night.inventarmakros$display(msg,true).getString());
        eq("[00:00:00] Hallo\nWelt",midnight.inventarmakros$display(msg,true).getString());
        eq(true,rendered.getSiblings().getLast()==msg);
        eq(0x12ABCD,msg.getStyle().getColor().getValue());
        eq("Hallo\nWelt",msg.getString());
        eq(true,inactive.inventarmakros$display(msg,true)==msg);
        eq(" ",morning.inventarmakros$display(Component.literal(" "),true).getString());
    }

    private static void chatPreferences() throws Exception {
        var path=Files.createTempFile("kryn-chat",".json");
        try {
            Files.writeString(path,"{\"chatScale\":75}");
            var cfg=Settings.load(path);
            eq(true,cfg.chatTimestamps);
            cfg.chatTimestamps=false;
            cfg.save(path);
            eq(false,Settings.load(path).chatTimestamps);
            eq(false,cfg.copy().chatTimestamps);
        } finally {Files.deleteIfExists(path);}
    }

    private static void chatHistory() {
        ChatHistory history=new ChatHistory();
        List<String> sent=List.of("Hallo","/home Basis","Bis morgen");
        eq(null,history.move(List.of(),"Entwurf",1));
        eq(null,history.move(sent,"Entwurf",-1));
        eq(false,history.browsing());
        eq("Bis morgen",history.move(sent,"Entwurf",1));
        eq(true,history.browsing());
        eq("/home Basis",history.move(sent,"Bis morgen",1));
        eq("Hallo",history.move(sent,"/home Basis",1));
        eq(null,history.move(sent,"Hallo",1));
        eq("/home Basis",history.move(sent,"Hallo",-1));
        eq("Bis morgen",history.move(sent,"/home Basis",-1));
        eq("Entwurf",history.move(sent,"Bearbeitet",-1));
        eq(false,history.browsing());
        eq(null,history.move(sent,"Entwurf",-1));
        eq("Bis morgen",history.move(sent,"Neu",1));
        eq("Neu",history.move(List.of(),"Bis morgen",-1));
        history.move(sent,"",1);
        history.reset();
        eq(false,history.browsing());
        eq(null,history.move(sent,"",-1));
    }

    private static boolean overlap(Ui.Box a,Ui.Box b) {
        return a.x()<b.x()+b.w() && b.x()<a.x()+a.w() && a.y()<b.y()+b.h() && b.y()<a.y()+a.h();
    }

    private static void serverToggles() {
        var t=new ServerToggles();
        String filter="invfilter toggle",tool="autotool",magnet="invmag toggle";
        for (String command:List.of(filter,tool,magnet,"fly")) {
            t.outgoing(command);
            eq(UNKNOWN,t.state(command));
        }
        eq(NOT_TOGGLE,t.state("quests tagebuch"));
        eq(NOT_TOGGLE,t.state("tempfly bal"));
        String flying="[Fly] Dein Flugmodus wurde aktiviert.";
        String landed="[Fly] Dein Flugmodus wurde deaktiviert.";
        t.message("§7[§bFly§7] Dein Flugmodus wurde §aaktiviert§7.");
        eq(ON,t.state("fly"));
        t.outgoing("fly");
        t.message("Spieler: "+landed);
        eq(ON,t.state("fly"));
        t.message(flying+"\n"+landed);
        eq(OFF,t.state("fly"));
        t.message(flying);
        eq(ON,t.state("fly"));
        var balance=new FlightBalance();
        String name="Krynlis", header="Flugzeit von Krynlis:";
        String reply="\n> Stunden: 1\n> Minuten: 38\n> Sekunden: 32";
        balance.message("────[Fly]────\n"+header+reply+"\n────[Fly]────",name,1000);
        eq("1:38:32",balance.value(7600));
        balance.message("Flugzeit von Alex:\n> Stunden: 2\n> Minuten: 0\n> Sekunden: 0",name,1200);
        eq("1:38:32",balance.value(7600));
        balance.message("Flugzeit von §bKrynlis§7:",name,1500);
        balance.message("> Stunden: 103",name,1520);
        balance.message(">\u00a0Minuten: 4",name,1530);
        eq("1:38:32",balance.value(7600));
        balance.message("> Sekunden: 0",name,1540);
        eq("103:04:00",balance.value(7600));
        balance.message(header+reply.replace("38","61"),name,1550);
        balance.message(header+reply.replace("> Minuten: 38","\n"),name,1560);
        balance.message(header,name,1600);
        balance.message(reply,name,7000);
        eq("103:04:00",balance.value(7600));
        balance.message(header+"\r\n> Stunde: 0\r\n> Minute: 0\r\n> Sekunde: 1",name,7200);
        eq("0:00:01",balance.value(7600));
        balance.message(header,name,7500);
        balance.reset();
        balance.message(reply,name,7600);
        eq("",balance.value(7600));
        eq(false,balance.takeQuery());
        balance.flying(true,8000);
        eq(true,balance.takeQuery());
        eq("",balance.value(8010));
        balance.flying(true,8020);
        eq(false,balance.takeQuery());
        balance.message(header+reply,name,8100);
        eq("1:38:32",balance.value(8100));
        eq("1:38:32",balance.value(9099));
        eq("1:38:31",balance.value(9100));
        // Opening the inventory after an hour must not require any intermediate frames.
        eq("0:38:32",balance.value(3608100));
        balance.flying(false,3609600);
        eq("0:38:31",balance.value(9999999));
        eq(false,balance.takeQuery());
        balance.flying(true,10000000);
        eq(true,balance.takeQuery());
        eq("0:38:30",balance.value(10000500));
        balance.message(header+"\n> Stunden: 0\n> Minuten: 1\n> Sekunden: 0",name,10001000);
        eq("0:01:00",balance.value(10001000));
        eq("0:00:59",balance.value(10002000));
        eq("0:00:00",balance.value(10061000));
        eq("0:00:00",balance.value(10099000));
        eq(false,balance.takeQuery());
        balance.flying(false,10100000);
        balance.message(header+reply,name,10101000);
        eq("1:38:32",balance.value(10200000));
        balance.flying(true,10300000);
        balance.flying(false,10300001);
        eq(false,balance.takeQuery());
        balance.flying(true,10400000);
        balance.reset();
        eq(false,balance.takeQuery());
        eq("",balance.value(10401000));
        t.outgoing("invfilter Select-Slot 3");
        eq("3",t.filterSlot());
        eq(UNKNOWN,t.state(filter));
        String enabled="[InvFilter] Der Inventarfilter ist nun eingeschalten (Filterslot 1, Filter %Bergbaudrops%).";
        String disabled="[InvFilter] Der Inventarfilter ist nun ausgeschalten.";
        String auto="[AutoTool] Die automatische Werkzeugauswahl wurde aktiviert.";
        String manual="[AutoTool] Die automatische Werkzeugauswahl wurde deaktiviert.";
        String pull="[InvMagnet] Die Funktion (Bauwelt) ist nun aktiviert (Radius 5).";
        String stop="[InvMagnet] Die Funktion (Bauwelt) ist nun deaktiviert.";
        t.message(enabled+"\n"+pull+"\n"+auto);
        for(String command:List.of(filter,tool,magnet))eq(UNKNOWN,t.state(command));
        eq("3",t.filterSlot());
        eq(-1,t.lastRadius());
        t.sidebar("InvMagnet",ON);
        t.sidebar("InvFilter",OFF);
        t.sidebar("AutoTool",OFF);
        t.outgoing("invmagnet radius 3");
        t.outgoing("invmag Radius 1 test");
        t.outgoing(magnet);
        t.outgoing(tool);
        t.outgoing(filter);
        t.message(stop+"\n"+enabled+"\n"+auto);
        eq(3,t.lastRadius());
        eq(ON,t.state(magnet));
        eq(OFF,t.state(tool));
        eq(OFF,t.state(filter));
        t.sidebar("InvMagnet",OFF);
        t.sidebar("InvFilter",ON);
        t.sidebar("AutoTool",ON);
        t.message(pull+"\n"+disabled+"\n"+manual);
        eq(OFF,t.state(magnet));
        eq(ON,t.state(tool));
        eq(ON,t.state(filter));
        eq(true,Collections.disjoint(Sidebar.FIELDS,List.of("InvMagnet","AutoTool","MultiBreak","InvFilter")));
        t.reset();
        eq(-1,t.lastRadius());
        for (String command:List.of(filter,tool,magnet,"fly")) eq(UNKNOWN,t.state(command));
        eq(null,t.filterSlot());
    }

    private static void radiusMenu() {
        var choices=MagnetMenu.values(List.of("5","1","2","4","5","3","10abc","-1","1 2","99999999999"));
        eq(List.of(1,2,3,4,5),choices);
        eq(List.of(2,7,10),MagnetMenu.values(List.of("/invmag Radius 10","2","§a7","2","/home 8")));
        var sent=new ArrayList<String>();
        var waiting=new CompletableFuture<List<Integer>>();
        var replies=new ArrayDeque<>(List.of(waiting,CompletableFuture.completedFuture(choices)));
        var m=new MagnetMenu(410,300,5,replies::remove,sent::add);
        m.update();
        eq(-1,m.value());
        eq(false,m.click(250,180));
        eq(1,replies.size());
        waiting.complete(List.of());
        m.update();
        eq(false,m.click(250,180));
        eq(0,replies.size());
        m.update();
        eq(5,m.value());
        m.scroll(1);
        eq(5,m.value());
        m.scroll(-1);
        eq(4,m.value());
        eq(false,m.click(118,140));
        eq(1,m.value());
        m.drag(900);
        eq(5,m.value());
        m.drag(-20);
        eq(1,m.value());
        m.release();
        m.drag(205);
        eq(1,m.value());
        eq(false,m.click(205,154));
        eq(3,m.value());
        eq(List.of(),sent);
        eq(true,m.click(250,180));
        eq(List.of("invmagnet radius 3"),sent);
        var sparse=new MagnetMenu(410,300,3,()->CompletableFuture.completedFuture(List.of(2,7,10)),sent::add);
        sparse.update();
        eq(2,sparse.value());
        sparse.click(205,140);
        eq(7,sparse.value());
        eq(true,sparse.click(131,180));
        eq(1,sent.size());
        var single=new MagnetMenu(410,300,-1,()->CompletableFuture.completedFuture(List.of(12)),sent::add);
        single.update();
        single.click(118,140);
        single.drag(0);
        eq(12,single.value());
        eq(true,single.click(250,180));
        eq(List.of("invmagnet radius 3","invmagnet radius 12"),sent);
    }

    private static void iconMasks() throws Exception {
        String path="/assets/inventarmakros/textures/gui/";
        for (String id:List.of("overlay","cube","smithing","banknote","palette","github","wing","clock","settings")) {
            try (var source=Ui.class.getResourceAsStream(path+id+".png");
                 var tint=Ui.class.getResourceAsStream(path+id+"_mask.png")) {
                var art=javax.imageio.ImageIO.read(Objects.requireNonNull(source));
                var mask=javax.imageio.ImageIO.read(Objects.requireNonNull(tint));
                eq(art.getWidth(),mask.getWidth());
                eq(art.getHeight(),mask.getHeight());
                boolean depth=false;
                for (int y=0;y<mask.getHeight();y++) for (int x=0;x<mask.getWidth();x++) {
                    int c=mask.getRGB(x,y);
                    if ((c>>>24)!=(art.getRGB(x,y)>>>24) || (c&255)!=(c>>8&255) || (c&255)!=(c>>16&255))
                        throw new AssertionError("Ungültige Symbolmaske: "+id);
                    if ((c>>>24)>0 && (c&255)<255) depth=true;
                }
                eq(Set.of("banknote","palette").contains(id),depth);
            }
        }
    }

    private static double luminance(int color) {
        double result=0;
        for (int n=0;n<3;n++) {
            double c=(color>>(16-n*8)&255)/255.0;
            double linear=c<=0.04045?c/12.92:Math.pow((c+0.055)/1.055,2.4);
            result+=linear*(n==0?0.2126:n==1?0.7152:0.0722);
        }
        return result;
    }

    private static double contrast(int a,int b) {
        double x=luminance(a),y=luminance(b);
        return (Math.max(x,y)+0.05)/(Math.min(x,y)+0.05);
    }

    private static void buttonVisibility(Theme t) {
        int panel=t.color(0xFF192128);
        var normal=t.action(true,false);
        var hover=t.action(true,true);
        var disabled=t.action(false,false);
        eq(disabled,t.action(false,true));
        eq(normal.fill(),disabled.fill());
        eq(true,normal.text()!=disabled.text());
        eq(true,contrast(normal.fill(),panel)>1.55);
        eq(true,contrast(normal.fill(),t.color(Ui.ROW))>1.25);
        eq(true,contrast(hover.fill(),normal.fill())>1.15);
        eq(true,contrast(t.field(),t.icon(false))>=4.5);
        eq(true,contrast(t.rowHover(),t.color(Ui.TEXT))>=4.5);
        for (var style:List.of(normal,hover,disabled)) {
            eq(255,style.fill()>>>24);
            eq(255,style.text()>>>24);
            eq(true,contrast(style.fill(),style.text())>=4.5);
            if (t==Theme.GRAY) {
                for (int c:new int[]{style.fill(),style.text()}) {
                    eq(c&255,c>>8&255);
                    eq(c&255,c>>16&255);
                }
            }
        }
    }

    private static void appearances() {
        eq(20,Theme.values().length);
        eq(20L,Arrays.stream(Theme.values()).map(t->t.label).distinct().count());
        var saved=new ArrayList<Theme>();
        var menu=new ThemeMenu(320,240,Theme.CLASSIC,saved::add);
        for (var t:Theme.values()) {
            buttonVisibility(t);
            var box=menu.tile(t.ordinal());
            eq(false,menu.click(box.x()+3,box.y()+3));
            eq(t,menu.palette(Theme.CLASSIC));
            eq(0,saved.size());
            eq(0x33,t.color(0x33232E37)>>>24);
            eq(0xFF000000|t.accent,t.icon(false));
            eq(0xFF000000|t.highlight,t.icon(true));
        }
        eq(true,menu.click(1,1));
        eq(0,saved.size());
        menu=new ThemeMenu(320,240,Theme.GRAY,saved::add);
        eq(true,menu.click(253,206));
        eq(List.of(Theme.GRAY),saved);
        for (int c:new int[]{Ui.ACCENT,Ui.HOVER,Ui.HIGHLIGHT,Ui.MUTED,Ui.TEXT,Ui.ROW,0xFF503337,0xFFFFB8AF}) {
            int gray=Theme.GRAY.color(c);
            eq(gray&255,(gray>>>8)&255);
            eq(gray&255,(gray>>>16)&255);
        }
        var raster=SharpText.raster(new java.awt.Font("SansSerif",0,12),"Inventarfilter",194,34,23,false);
        boolean solid=false,edge=false;
        for (int x=0;x<raster.getWidth();x++) for(int y=0;y<raster.getHeight();y++) {
            int alpha=raster.getRGB(x,y)>>>24;
            solid|=alpha==255;
            edge|=alpha>0 && alpha<255;
        }
        eq(true,solid && edge);
    }

    private static RichLine rich(Component message) {
        return RichLine.read(sink->StringDecomposer.iterateFormatted(message,Style.EMPTY,sink));
    }

    private static void typography() {
        var face=new java.awt.Font("SansSerif",java.awt.Font.PLAIN,12);
        var heading=Style.EMPTY.withColor(0xFFAF80).withBold(true);
        var link=Style.EMPTY.withColor(0x8CE4CF).withItalic(true).withUnderlined(true);
        var mixed=rich(Component.literal("Grüße ").setStyle(heading)
            .append(Component.literal("Welt! ♥").setStyle(link.withBold(false))));
        eq("Grüße Welt! ♥",mixed.text());
        eq(2,mixed.runs().size());
        eq(true,mixed.runs().getFirst().style().isBold());
        eq(false,mixed.runs().getLast().style().isBold());
        eq(true,mixed.runs().getLast().style().isItalic());
        eq(true,mixed.runs().getLast().style().isUnderlined());
        var original=Component.empty();
        for (int i=0;i<60;i++) original.append(Component.literal("Wort ").withColor(0x110000+i));
        var source=rich(original);
        var rebuilt=new StringBuilder();
        for (var split:source.wrap(face,20,155)) split.accept((index,style,cp)->{
            eq(0x110000+rebuilt.length()/5,style.getColor().getValue());
            rebuilt.appendCodePoint(cp);
            return true;
        });
        eq(source.text(),rebuilt.toString());
        var crossed=rich(Component.literal("DE/EN").setStyle(Style.EMPTY.withStrikethrough(true)));
        eq(true,crossed.runs().getFirst().style().isStrikethrough());
        eq(true,crossed.layout(face,18,0xFFFFFF).getAdvance()>0);
        var message=rich(Component.literal("Willkommen!\n\n").append(
            Component.literal("Meldet euch bitte bei längerer Abwesenheit im Discord ab.").setStyle(heading))
            .append(Component.literal("\nSpieler online: 8\n")));
        var wrapped=message.wrap(face,22,195).stream().map(RichLine.class::cast).toList();
        eq("Willkommen!",wrapped.getFirst().text());
        eq("",wrapped.get(1).text());
        eq("",wrapped.getLast().text());
        eq("Spieler online: 8",wrapped.get(wrapped.size()-2).text());
        eq(true,wrapped.size()>5);
        eq(message.text().replace("\n",""),String.join("",wrapped.stream().map(RichLine::text).toList()));
        for (var line:wrapped.subList(2,wrapped.size()-2)) {
            eq(true,line.runs().getFirst().style().isBold());
            eq(0xFFAF80,line.runs().getFirst().style().getColor().getValue());
            eq(true,line.layout(face,22,0xFFFFFF).getVisibleAdvance()<=196);
        }
        eq("•••",rich(Component.literal("abc").setStyle(Style.EMPTY.withObfuscated(true))).text());
        var narrow=rich(Component.literal("ä😀ß")).wrap(face,22,1);
        eq(List.of("ä","😀","ß"),narrow.stream().map(l->((RichLine)l).text()).toList());
        for (int scale:new int[]{1,2,3,4}) {
            int width=144*scale,height=12*scale;
            var image=SharpText.rasterChat(mixed.layout(face,8.7f*scale,0xFFFFFF),width,height);
            int peach=0,mint=0,partial=0;
            for (int y=0;y<height;y++) for (int x=0;x<width;x++) {
                int argb=image.getRGB(x,y);
                if ((argb>>>24)>0 && (argb>>>24)<255) partial++;
                if (argb==0xFFFFAF80) peach++;
                if (argb==0xFF8CE4CF) mint++;
            }
            eq(true,partial>0);
            if (scale>=2) eq(true,peach>0 && mint>0);
        }
    }

    private static void chatScale() {
        Settings cfg=new Settings();
        eq(100,cfg.chatScale);
        eq(11,cfg.chatLines);
        eq(0.75f,OverlayLayout.Chat.of(232,462,0,cfg.chatScale,cfg.chatLines).textScale());
        eq(1,Settings.lineSlider(-1));
        eq(50,Settings.lineSlider(2));
        var wide=OverlayLayout.of(854,176);
        for (int lines=1;lines<=Settings.MAX_CHAT_LINES;lines++) {
            cfg.chatLines=Settings.lineSlider((lines-1.0)/(Settings.MAX_CHAT_LINES-1));
            eq(lines,cfg.chatLines);
            for (int scale=50;scale<=150;scale+=5) {
                cfg.chatScale=scale;
                var room=wide.chat(1000,0,cfg);
                eq(lines,room.rows());
                eq(0.75f*(scale/100f),room.textScale());
                eq(true,room.history().h()>=Math.max(13,Math.ceil(12*room.zoom())));
                var limited=wide.chat(240,181,cfg);
                eq(true,limited.panel().y()>=181 && limited.rows()>=1 && limited.rows()<=lines);
                eq(true,limited.rows()*limited.lineHeight()<=limited.history().h());
                eq(lines,cfg.chatLines);
            }
        }
        cfg.chatLines=16;
        cfg.chatScale=150;
        eq(10,wide.chat(240,0,cfg).rows());
        eq(16,wide.chat(462,0,cfg).rows());
        cfg.chatScale=50;
        eq(16,wide.chat(240,0,cfg).rows());
        cfg.chatLines=Settings.DEFAULT_CHAT_LINES;
        for (int[] screen:new int[][]{{320,240},{448,278},{576,240},{854,462}}) {
            int width=screen[0],height=screen[1];
            var layout=OverlayLayout.of(width,176);
            for (int lists:new int[]{50,100,150}) {
                cfg.scale=lists;
                var controls=layout.controls(width,height,cfg);
                int previous=Integer.MAX_VALUE;
                for (int chat=50;chat<=150;chat+=5) {
                    cfg.chatScale=chat;
                    var box=layout.chat(height,controls.chatTop(),cfg);
                    eq(controls,layout.controls(width,height,cfg));
                    eq(true,box.panel().y()>=controls.chatTop() && box.rows()>0 && box.rows()<=previous);
                    previous=box.rows();
                    eq(true,box.rows()*box.lineHeight()<=box.history().h());
                    eq(false,overlap(box.history(),box.input()));
                    eq(false,overlap(box.send(),box.input()));
                    eq(true,box.fieldWidth()*box.zoom()<=box.input().w()-8+0.001);
                    eq(true,Math.abs(box.widgetX(box.anchorX()+10*box.zoom())-box.anchorX()-10)<0.001);
                    eq(true,Math.abs(box.widgetY(box.input().y()-12*box.zoom(),true,height)-(height-27))<0.001);
                    eq(true,Math.abs(box.widgetY(box.anchorY(false)+3*box.zoom(),false,height)-box.anchorY(false)-3)<0.001);
                }
            }
        }
    }

    private static void tour(){
        var cfg=new Settings();
        for(int[] size:new int[][]{{320,240},{426,240},{574,270},{576,240},{640,360},{854,462},{1280,720}}){
            int width=size[0],height=size[1];
            var layout=OverlayLayout.of(width,176);
            var c=layout.controls(width,height,cfg);
            var pages=IntroTour.steps(new Ui.Box(width/2-76,14,74,12),new Ui.Box(width/2,14,75,12),
                c,layout.pets(height),c.homes().control(c.homes().w()-29,3,12),
                c.warps().control(c.warps().w()-15,3,12),layout.chat(height,c.chatTop(),cfg).input());
            eq(c.links().donate(),pages.getLast().target());
            eq(true,pages.stream().anyMatch(a->a.target().equals(c.settings())));
            eq(true,pages.stream().anyMatch(a->a.target().equals(c.links().themes())));
            var tour=new IntroTour(width,height,pages);
            for(int i=0;i<pages.size();i++){
                var target=pages.get(i).target();
                var l=IntroTour.place(target,width,height);
                var b=l.card();
                eq(false,overlap(target,b));
                eq(true,b.x()>=0 && b.y()>=0 && b.x()+b.w()<=width && b.y()+b.h()<=height);
                eq(false,overlap(l.back(),l.exit()) || overlap(l.next(),l.exit()));
                eq(false,tour.click(target.x()+1,target.y()+1));
                eq(i,tour.index());
                eq(i==pages.size()-1,tour.click(l.next().x()+1,l.next().y()+1));
            }
            var last=IntroTour.place(pages.getLast().target(),width,height);
            eq(false,tour.click(last.exit().x()+1,last.exit().y()+1));
            eq(false,tour.click(last.back().x()+1,last.back().y()+1));
            eq(pages.size()-2,tour.index());
            var prev=IntroTour.place(pages.get(tour.index()).target(),width,height);
            eq(true,tour.click(prev.exit().x()+1,prev.exit().y()+1));
        }
    }

    private static void shortcuts() {
        Settings cfg=new Settings();
        Map<String,String> commands=Map.of("Werkbank","wb","Stonecutter","sc",
            "Smithingtable","st","Zurück","back","Fliegen","fly","Flugzeit","tempfly bal");
        for (int[] size:new int[][]{{320,240},{422,240},{574,270},{576,240},{640,360},{854,462},
                {426,299},{550,300},{640,379},{640,380},{800,450},{980,540}}) {
            int width=size[0],height=size[1];
            OverlayLayout layout=OverlayLayout.of(width,176);
            for (int scale=50;scale<=150;scale+=5) {
                cfg.scale=scale;
                var controls=layout.controls(width,height,cfg);
                var boxes=new ArrayList<Ui.Box>();
                boxes.add(controls.filters());
                var chat=layout.chat(height,controls.chatTop(),cfg);
                boxes.add(controls.homes());
                boxes.add(controls.warps());
                boxes.add(controls.links().report());
                var themes=controls.links().themes();
                var settings=controls.settings();
                boxes.add(settings);
                eq(true,controls.links().report().w()>=40);
                eq(true,controls.links().report().x()+controls.links().report().w()<=settings.x());
                eq(true,settings.x()+settings.w()<=themes.x());
                eq(null,controls.links().at(settings.x()+1,settings.y()+1));
                eq(true,themes.x()+themes.w()<=controls.links().repo().x());
                eq(null,controls.links().at(themes.x()+1,themes.y()+1));
                boxes.add(themes);
                boxes.add(controls.links().repo());
                boxes.add(controls.links().donate());
                boxes.add(chat.panel());
                var pets=layout.pets(height);
                if (layout.grouped()) {
                    eq(null,pets.compactMenu());
                    var shop=pets.actions().getFirst();
                    eq("Petshop",shop.label());
                    eq(pets.actions().get(2).box().x(),shop.box().x());
                    eq(false,pets.menuAt(shop.box().x()+1,shop.box().y()+1));
                    eq(false,overlap(pets.rail(),chat.panel()));
                    eq(List.of("petshop","petcall","petsa","petinfo","petinventory","psw","pcst"),
                        pets.actions().stream().map(OverlayLayout.Action::command).toList());
                    for (var pet:pets.actions()) {
                        var b=pet.box();
                        eq(pet,pets.at(b.x()+1,b.y()+1));
                        eq(false,boxes.stream().anyMatch(other->overlap(other,b)));
                        boxes.add(b);
                    }
                } else {
                    eq(true,pets.actions().isEmpty());
                    var menu=pets.compactMenu();
                    eq(true,pets.menuAt(menu.x()+1,menu.y()+1));
                    eq(false,boxes.stream().anyMatch(b->overlap(b,menu)));
                    boxes.add(menu);
                }
                var mix=controls.mixSwitch();
                for (var button:List.of(mix,settings,themes,controls.links().repo(),controls.links().donate(),
                        controls.links().report(),chat.send())) eq(12,button.h());
                eq(false,boxes.stream().anyMatch(other -> overlap(other,mix)));
                eq(true,mix.x()>=0 && mix.y()>=0 && mix.x()+mix.w()<=width && mix.y()+mix.h()<=height);
                boxes.add(mix);
                eq(false,overlap(chat.panel(),controls.filters()));
                eq(true,chat.rows()>=4 && chat.panel().y()>=controls.chatTop());
                eq(false,overlap(chat.history(),chat.input()));
                eq(false,overlap(chat.input(),chat.send()));
                eq(height-15,chat.input().y()+chat.suggestionShift(height));
                eq(cfg.travelRows(height),(controls.warps().h()-OverlayLayout.HEADER)/cfg.warpHeight());
                eq(true,controls.filterRows()>=1 && controls.filterRows()<=9);
                eq(15,controls.actions().size());
                eq(15L,controls.actions().stream().map(OverlayLayout.Action::icon).distinct().count());
                var metrics=OverlayLayout.metrics(height);
                var switches=controls.actions().stream().filter(a->a.box().x()==controls.mixSwitch().x()
                    && a.box().y()<controls.mixSwitch().y()).map(OverlayLayout.Action::command).toList();
                eq(List.of("invmag toggle","autotool","invfilter toggle"),switches);
                eq(metrics.pad()+3*metrics.step(),controls.mixSwitch().y());
                for (int i=0;i<3;i++) {
                    var box=controls.actions().get(i).box();
                    eq(box.part(0,(3-i)*metrics.step(),box.w(),box.h()),mix);
                }
                eq(controls.questsY()+metrics.step()+2*metrics.pad(),controls.stationsY());
                int x=layout.toolsX()+metrics.pad()+1;
                eq("quests tagebuch",controls.at(x,controls.questsY()+1).command());
                eq(null,controls.at(x,controls.questsY()-metrics.pad()));
                eq(null,controls.at(x,controls.stationsY()-metrics.pad()));
                eq("wb",controls.at(x,controls.stationsY()+1).command());
                eq("sc",controls.at(x,controls.stationsY()+metrics.step()+1).command());
                eq("st",controls.at(x,controls.stationsY()+2*metrics.step()+1).command());
                if (layout.grouped()) {
                    eq("pv",controls.at(x,controls.storageY()+1).command());
                    eq("ec",controls.at(x,controls.storageY()+metrics.step()+1).command());
                    eq(controls.storageY()+2*metrics.step()+2*metrics.pad(),controls.questsY());
                }
                var found=new HashMap<String,String>();
                for (var action:controls.actions()) {
                    var box=action.box();
                    eq(12,box.h());
                    eq(action,controls.at(box.x()+1,box.y()+11));
                    eq(null,controls.at(box.x()+1,box.y()+12));
                    eq(true,box.x()>=0 && box.y()>=0 && box.x()+box.w()<=width && box.y()+box.h()<=height);
                    eq(false,boxes.stream().anyMatch(other -> overlap(other,box)));
                    boxes.add(box);
                    if (!layout.grouped() && box.x()<layout.toolsWidth()) eq(true,box.y()+box.h()<controls.chatTop());
                    var hit=controls.at(box.x()+box.w()/2.0,box.y()+box.h()/2.0);
                    eq(action,hit);
                    if (commands.containsKey(hit.label())) found.put(hit.label(),hit.command());
                }
                eq(commands,found);
                int flightY=controls.mixSwitch().y()+metrics.step()+1;
                eq("fly",controls.at(x,flightY).command());
                eq("tempfly bal",controls.at(width-10,flightY).command());
                eq("back",controls.at(width-10,flightY-metrics.step()).command());
                eq(null,controls.at(width-10,controls.warps().y()));
                eq(null,controls.at(layout.toolsX()+5,controls.filters().y()));
            }
        }
    }

    private static void mixSearch() {
        var index=new MixSearch();
        var gravel=net.minecraft.world.item.Items.GRAVEL;
        var wool=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
            net.minecraft.resources.Identifier.withDefaultNamespace("white_wool"));
        for (String json:List.of(
                "{\"block.minecraft.gravel\":\"Kies\",\"block.minecraft.white_wool\":\"Weiße Wolle\"}",
                "{\"block.minecraft.gravel\":\"Gravel\",\"block.minecraft.white_wool\":\"White Wool\"}",
                "{\"block.minecraft.gravel\":\"Wegekies\"}"))
            index.add(new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        for (String label:List.of("Kies","Gravel","Gravier","砂利")) {
            String terms=index.terms(BuildingMix.id(gravel),label,gravel.getDescriptionId());
            for (String q:List.of("  KIES ","GravEL","wegEKies",label,"minecraft:gravel","ies",""))
                eq(true,terms.contains(MixSearch.normalize(q)));
            eq(false,terms.contains(MixSearch.normalize("Andesit")));
        }
        String terms=index.terms(BuildingMix.id(wool),"Laine blanche",wool.getDescriptionId());
        for (String q:List.of("weiße Wolle","WEISSE WOLLE","White Wool","white_wool","Laine"))
            eq(true,terms.contains(MixSearch.normalize(q)));
        eq(MixSearch.normalize("Grüne Wolle"),MixSearch.normalize("GRUENE WOLLE"));
        eq(true,new MixSearch().terms("mod:demo_block","Testblock","block.mod.demo").contains("testblock"));
    }

    private static void cornerMasks() throws Exception {
        try (var stream=Ui.class.getResourceAsStream("/assets/inventarmakros/textures/gui/corners.png")) {
            var image=javax.imageio.ImageIO.read(Objects.requireNonNull(stream));
            eq(272,image.getWidth());
            eq(272,image.getHeight());
            for (int i=0;i<16;i++) {
                int u=i%4*68+2,v=i/4*68+2,r=2*(i+1);
                eq(255,image.getRGB(u+r,v+r)>>>24);
                eq(0xffffff,image.getRGB(u-1,v+r));
                eq(0xffffff,image.getRGB(u+2*r,v+r));
                long coverage=0;
                for (int y=0;y<r;y++) for (int x=0;x<r;x++) {
                    int pixel=image.getRGB(u+x,v+y);
                    coverage+=pixel>>>24;
                    if (pixel!=image.getRGB(u+2*r-1-x,v+y) || pixel!=image.getRGB(u+x,v+2*r-1-y))
                        throw new AssertionError("Asymmetrische Rundung bei Radius "+r);
                }
                eq(true,Math.abs(coverage/255.0-Math.PI*r*r/4)<0.12);
                for (int corner=0;corner<4;corner++) {
                    int edges=0;
                    for (int y=0;y<r;y++) for (int x=0;x<r;x++) {
                        int pixel=image.getRGB(u+corner%2*r+x,v+corner/2*r+y);
                        int alpha=pixel>>>24;
                        if (alpha>0 && alpha<255) edges++;
                    }
                    eq(true,edges>0);
                }
            }
        }
    }

    private static void mixes() throws Exception {
        Path file=Files.createTempFile("mixes",".json");
        try {
            Files.writeString(file,"{\"mixSlot\":4,\"opacity\":65,\"materials\":{\"minecraft:gravel\":5900,\"minecraft:stone\":-1}}");
            Settings cfg=Settings.load(file);
            MixProfiles mixes=cfg.mixes;
            eq("Standard",mixes.selected());
            eq(Map.of("minecraft:gravel",5900,"minecraft:stone",-1),mixes.current());
            mixes.rename("Standard","  Wege  ");
            var draft=new LinkedHashMap<>(mixes.current());
            draft.put("minecraft:stone",2000);
            draft.put("minecraft:andesite",-1);
            draft.put("minecraft:cobblestone",-1);
            mixes.create("Wege im Dorf",draft);
            draft.clear();
            eq(4,mixes.current().size());
            eq("10,5",new MixPlan(mixes.current()).autoPercent());
            mixes.create("Mauern",Map.of("minecraft:stone",10000));
            rejects(()->mixes.create(" WEGE ",mixes.current()));
            rejects(()->mixes.rename("Mauern","wege"));
            rejects(()->mixes.create("   ",mixes.current()));
            rejects(()->mixes.create("Leer",Map.of()));
            rejects(()->mixes.update(Map.of("minecraft:gravel",9000)));
            rejects(()->mixes.select("Test"));
            eq("Mauern",mixes.selected());
            eq(List.of("Wege","Wege im Dorf","Mauern"),mixes.names());
            mixes.select("Wege");
            eq(2,mixes.current().size());
            mixes.rename("Wege","WEGE");
            eq("WEGE",mixes.selected());
            mixes.update(Map.of("minecraft:gravel",6175,"minecraft:stone",MixPlan.AUTO));
            eq(5900,mixes.recipe("Wege im Dorf").get("minecraft:gravel"));
            var copy=cfg.copy();
            copy.mixes.delete("WEGE");
            eq("Wege im Dorf",copy.mixes.selected());
            eq("WEGE",mixes.selected());
            for (int i=0;i<55;i++) mixes.create("Mauer "+i,Map.of("minecraft:stone",-1));
            mixes.select("WEGE");
            cfg.save(file);
            Settings saved=Settings.load(file);
            eq(mixes.names(),saved.mixes.names());
            eq("WEGE",saved.mixes.selected());
            eq(6175,saved.mixes.current().get("minecraft:gravel"));
            eq(4,saved.mixSlot);
            eq(65,saved.opacity);
            for (String id:saved.mixes.names()) saved.mixes.delete(id);
            saved.save(file);
            eq("",Settings.load(file).mixes.selected());
            eq(Map.of(),Settings.load(file).mixes.current());
            eq(false,Files.readString(file).contains("\"materials\""));
        } finally { Files.deleteIfExists(file); }
    }

    private static void enderCursor() {
        var saved=new InventoryDetector.Cursor(1985.5,870,2560,1417);
        eq(true,saved.recentered(1280,708.5,2560,1417));
        eq(true,saved.recentered(1280,709,2560,1417));
        eq(false,saved.recentered(1985.5,870,2560,1417));
        eq(false,saved.recentered(1250,720,2560,1417));
        eq(false,saved.recentered(640,354,1280,708));
        eq(false,new InventoryDetector.Cursor(-2,8,800,600).recentered(400,300,800,600));
        eq(false,new InventoryDetector.Cursor(400,300,800,600).recentered(400,300,800,600));
    }

    private static void mixSliders() {
        for (int width:List.of(320,400,425,426,854)) {
            var layout=MixLayout.of(width,240);
            eq(true,layout.area().x()>=0 && layout.area().y()>=0);
            for (int i=0;i<layout.rows();i++) {
                var row=layout.row(i);
                var bar=layout.slider(i);
                var number=layout.percent(i);
                var rest=layout.rest(i);
                eq(false,overlap(layout.material(i),rest));
                eq(false,overlap(layout.material(i),bar));
                eq(false,overlap(layout.material(i),number));
                eq(12,rest.h());
                eq(rest.h(),number.h());
                eq(true,row.has(bar.x(),bar.y()));
                eq(true,row.has(bar.x()+bar.w()-1,bar.y()+bar.h()-1));
                eq(true,bar.y()>=number.y()+number.h()
                    || bar.x()+bar.w()<=number.x());
                eq(true,number.x()+number.w()<rest.x());
                eq(true,row.has(rest.x()+rest.w()-1,rest.y()+rest.h()-1));
                eq(0,MixLayout.percentAt(bar,-20));
                eq(100,MixLayout.percentAt(bar,width+20));
                for (int p=0;p<=100;p++) eq(p,MixLayout.percentAt(bar,MixLayout.thumb(bar,p*100)));
            }
        }
        var draft=new LinkedHashMap<String,Integer>();
        for (String id:List.of("a","b","c","d")) draft.put(id,MixPlan.AUTO);
        draft.put("a",new MixPlan(draft).sliderValue("a",50));
        var half=new MixPlan(draft);
        eq(5000,half.sliderValue("a",50));
        eq("~16,67",half.autoPercent());
        eq(4900,half.sliderValue("b",100));
        eq(100,half.sliderValue("a",-1));
        eq(9900,half.sliderValue("a",100));
        draft.put("a",half.sliderValue("a",59));
        draft.put("b",new MixPlan(draft).sliderValue("b",20));
        var path=new MixPlan(draft);
        eq(true,path.ready());
        eq(5900.0,path.share("a"));
        eq(2000.0,path.share("b"));
        eq(1050.0,path.share("c"));
        eq(1050.0,path.share("d"));
        eq(2000,path.sliderValue("c",100));
        draft.put("b",MixPlan.AUTO);
        eq("~13,67",new MixPlan(draft).autoPercent());
        eq(10000,new MixPlan(Map.of("a",-1)).sliderValue("a",100));
        eq(5001,new MixPlan(Map.of("a",4999,"b",-1)).sliderValue("b",100));
        eq(1,new MixPlan(Map.of("a",9998,"b",-1,"c",-1)).sliderValue("b",100));
        eq(-1,new MixPlan(Map.of("a",9999,"b",-1,"c",-1)).sliderValue("b",100));
        eq(9900,new MixPlan(Map.of("a",50000,"b",-1)).sliderValue("a",120));
    }

    private static void buildingMix() {
        eq(MixPlan.AUTO,MixPlan.parse(""));
        eq(5900,MixPlan.parse("59"));
        eq(1050,MixPlan.parse("10.5"));
        eq(1050,MixPlan.parse("10,50"));
        eq(1,MixPlan.parse("0,01"));
        eq("10,5",MixPlan.number(1050));
        eq(0,MixPlan.parse("50,999"));
        eq(0,MixPlan.parse("-3"));
        Map<String,Integer> example=new LinkedHashMap<>();
        example.put("gravel",5900);
        example.put("stone",2000);
        example.put("andesite",MixPlan.AUTO);
        example.put("cobblestone",MixPlan.AUTO);
        MixPlan plan=new MixPlan(example);
        eq(true,plan.ready());
        eq("10,5",plan.autoPercent());
        var counts=new HashMap<String,Integer>();
        for (long ticket=0;ticket<plan.bound();ticket++) counts.merge(plan.pick(ticket),1,Integer::sum);
        eq(Map.of("gravel",11800,"stone",4000,"andesite",2100,"cobblestone",2100),counts);
        rejects(()->plan.pick(plan.bound()));
        rejects(()->plan.pick(-1));
        eq(false,new MixPlan(Map.of()).ready());
        eq(false,new MixPlan(Map.of("stone",8000)).ready());
        eq(false,new MixPlan(Map.of("stone",10001)).ready());
        eq(false,new MixPlan(Map.of("a",9000,"b",2000)).ready());
        eq(false,new MixPlan(Map.of("a",10000,"b",MixPlan.AUTO)).ready());
        eq(true,new MixPlan(Map.of("a",9000,"b",1000)).ready());
        var many=new LinkedHashMap<String,Integer>();
        for (int i=0;i<1500;i++) many.put("block"+i,MixPlan.AUTO);
        var huge=new MixPlan(many);
        eq(true,huge.ready());
        eq("block0",huge.pick(0));
        eq("block1499",huge.pick(huge.bound()-1));
        var other=new MixPlan(Map.of("a",9999,"b",-1,"c",-1,"d",-1));
        eq(true,other.ready());
        eq("<0,01",other.autoPercent());
        Map<String,Integer> stock=Map.of("gravel",9,"stone",17,"andesite",30,"cobblestone",35);
        var session=new MixSession();
        eq(false,session.active());
        eq(MixSession.IDLE,session.next(3,3,"",stock,n->0));
        session.start(plan);
        eq(MixSession.IDLE,session.next(3,2,"",stock,n->{throw new AssertionError();}));
        eq(9,session.next(3,3,"",stock,n->0).source());
        eq(MixSession.IDLE,session.next(3,3,"gravel",stock,n->{throw new AssertionError();}));
        session.placed();
        eq(17,session.next(3,3,"gravel",stock,n->11800).source());
        session.placed();
        eq(MixSession.IDLE,session.next(3,3,"stone",stock,n->11800));
        var less=new HashMap<>(stock);
        less.remove("andesite");
        session.placed();
        eq("andesite",session.next(3,3,"stone",less,n->{throw new AssertionError();}).missing());
        eq(false,session.active());
        eq(MixSession.IDLE,session.next(3,3,"stone",stock,n->0));
        session.start(plan);
        eq(true,session.next(3,3,"pickaxe",stock,n->0).blocked());
        eq(false,session.active());
        for (int marked=0;marked<9;marked++) {
            for (int index=0;index<=40;index++) {
                boolean main=index>=9 && index<=35;
                eq(main,MixSession.sourceSlot(index));
                eq(main||index==marked,MixSession.counted(index,marked));
                if (!main) {
                    var bad=new HashMap<>(stock);
                    bad.put("gravel",index);
                    session.start(plan);
                    eq(true,session.next(marked,marked,"stone",bad,n->0).blocked());
                    eq(false,session.active());
                }
            }
        }
    }

    private static void minecraftInventory() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var registries=net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(registries)
            .forEach(pending -> pending.apply());
        var inv=new net.minecraft.world.entity.player.Inventory(null,new net.minecraft.world.entity.EntityEquipment());
        var menu=new net.minecraft.world.inventory.InventoryMenu(inv,false,null);
        for (int i=0;i<9;i++) {
            inv.setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GRAVEL,64));
            eq(i+36,menu.findSlot(inv,i).orElseThrow());
        }
        inv.setItem(2,net.minecraft.world.item.ItemStack.EMPTY);
        inv.setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE,13));
        inv.setItem(18,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,3));
        inv.setItem(25,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,4));
        inv.setItem(35,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ANDESITE,6));
        var recipe=new LinkedHashMap<String,Integer>();
        recipe.put("minecraft:gravel",5900);
        recipe.put("minecraft:stone",2000);
        recipe.put("minecraft:andesite",-1);
        recipe.put("minecraft:cobblestone",-1);
        var plan=new MixPlan(recipe);
        // Even 512 gravel blocks elsewhere in the hotbar must count as missing.
        eq("minecraft:gravel",plan.missing(BuildingMix.inventory(inv,2,false).keySet()));
        inv.setItem(10,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GRAVEL,2));
        eq(null,plan.missing(BuildingMix.inventory(inv,2,false).keySet()));
        eq(2,BuildingMix.inventory(inv,2,true).get("minecraft:gravel"));
        eq(7,BuildingMix.inventory(inv,2,true).get("minecraft:stone"));
        inv.setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
        var mix=new MixSession();
        mix.start(plan);
        for (long ticket:new long[]{0,11900,16000,19999,0}) {
            var next=mix.next(2,2,BuildingMix.material(inv.getItem(2)),BuildingMix.inventory(inv,2,false),n->ticket);
            int source=menu.findSlot(inv,next.source()).orElseThrow();
            eq(true,source>=9 && source<=35);
            var old=inv.getItem(2);
            inv.setItem(2,inv.getItem(source));
            inv.setItem(source,old);
            eq(plan.pick(ticket),BuildingMix.material(inv.getItem(2)));
            inv.getItem(2).shrink(1);
            mix.placed();
        }
        eq("minecraft:gravel",mix.next(2,2,"",BuildingMix.inventory(inv,2,false),n->0).missing());
        eq(false,mix.active());
        for (int i=0;i<9;i++) if (i!=2) eq(i==3?1:64,inv.getItem(i).getCount());
        eq("#protected",BuildingMix.material(inv.getItem(3)));
        var named=net.minecraft.world.item.Items.STONE.getDefaultInstance();
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Test"));
        eq("#protected",BuildingMix.material(named));
        int catalog=0;
        for (var item:net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (item instanceof net.minecraft.world.item.BlockItem) {
                var name=item.getDefaultInstance().getHoverName().getString();
                if (!name.isBlank()) catalog++;
            }
        }
        eq(true,catalog>1000);
        System.out.println("Block catalog: "+catalog);
    }

    private static net.minecraft.client.gui.components.LerpingBossEvent event(String title,boolean music) {
        return new net.minecraft.client.gui.components.LerpingBossEvent(UUID.randomUUID(),Component.literal(title),
            0.25f,net.minecraft.world.BossEvent.BossBarColor.YELLOW,
            net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS,false,music,false);
    }

    private static void liveSkills() {
        var cfg=new Settings();
        var hud=new McMmoHud(null);
        hud.data.configure(cfg,1000);
        var mining=event("Bergbau Level: 1,104 (10,643/23,100XP)",false);
        var dragon=event("Ender Dragon",true);
        var wither=event("Wither",false);
        var protectedBoss=event("Bergbau Level: 15",true);
        var mixed=List.of(wither,mining,dragon,protectedBoss);
        eq(List.of(wither,dragon,protectedBoss),hud.filterBars(mixed));
        hud.readBars(mixed);
        eq(1104,hud.data.levels.get("Bergbau"));
        eq(10643/23100.0,hud.data.progress.get("Bergbau"));
        eq(10643,hud.data.liveBars.get("Bergbau").current());
        eq(23100,hud.data.liveBars.get("Bergbau").target());
        mining.setName(Component.literal("§bBergbau Level: 1.104 (10.710 / 23.100 XP)"));
        hud.readBars(mixed);
        hud.readBars(mixed);
        eq(67L,hud.data.gained.get("Bergbau"));
        eq(10710/23100.0,hud.data.progress.get("Bergbau"));
        hud.readBars(List.of(mining,event("Angeln Level: 9",false)));
        eq(2,hud.data.liveBars.size());
        var before=new McMmoEditor(cfg,hud.data,0,854,462,1200,false).bounds();
        eq(2,hud.data.detailCount());
        eq("10710/23100",hud.data.xpAmounts.get("Bergbau"));
        hud.readBars(List.of(event("Angeln Level: 9 (220/800XP)",false)));
        eq(before,new McMmoEditor(cfg,hud.data,0,854,462,1300,false).bounds());
        hud.readBars(List.of(dragon));
        eq(true,hud.data.liveBars.isEmpty());
        eq(before,new McMmoEditor(cfg,hud.data,0,854,462,1400,false).bounds());
        eq("10710/23100",hud.data.xpAmounts.get("Bergbau"));
        eq("220/800",hud.data.xpAmounts.get("Angeln"));
        cfg.skillLevels.putAll(hud.data.levels);
        cfg.skillProgress.putAll(hud.data.progress);
        cfg.skillXp.putAll(hud.data.xpAmounts);
        var restored=new McMmo();
        restored.configure(cfg.copy(),1400);
        eq(hud.data.xpAmounts,restored.xpAmounts);
        eq(true,restored.gained.isEmpty());
        eq(10710/23100.0,hud.data.progress.get("Bergbau"));
        hud.data.message("Bergbau erhöht auf 1105.","",1500);
        hud.readBars(mixed);
        eq(null,hud.data.liveBars.get("Bergbau"));
        eq(null,hud.data.xpAmounts.get("Bergbau"));
        eq(before,new McMmoEditor(cfg,hud.data,0,854,462,1600,false).bounds());
        eq(null,hud.data.progress.get("Bergbau"));
        for(int zoom:new int[]{50,70,100,150}){
            var frame=McMmoHud.Frame.of(320,240,5,19,3,zoom,cfg.mcPosition,2);
            eq(true,frame.bounds().h()<=210);
            eq(18,frame.layout().extra());
            var full=McMmoHud.Frame.of(320,240,5,19,3,zoom,cfg.mcPosition,17);
            eq(true,full.bounds().h()<=210);
            eq(Math.min(full.layout().rows(),17)*9,full.layout().extra());
            eq(true,frame.layout().timerTop()>frame.layout().levelHeight());
        }
        cfg.suite.put("mcMMO-Bossbar",cfg.suite.tile("mcMMO"));
        cfg.suite.normalize();
        eq(false,SuiteData.WIDGETS.contains("mcMMO-Bossbar"));
        eq(false,cfg.suite.layouts.get(0).containsKey("mcMMO-Bossbar"));
    }

    private static void mcMmoExperience() {
        for(String title:List.of("Wither","Enderdrache","Ender Dragon","Raid","Überfall",
                "Wither Level: 80","Miner Level: 19","Holzfällen","Bergbau Level 12 (20/0)"))
            eq(null,McMmo.parseBar(title));
        var shortBar=McMmo.parseBar("§bHolzfällen Level: §696");
        eq("Holzfällen",shortBar.skill());
        eq(0.75,shortBar.fraction(0.75f));
        eq(null,McMmo.parseBar("Wither"));
        var longBar=McMmo.parseBar("[mcMMO] Woodcutting Lv.97  12.5% (125/1,000)");
        eq(97,longBar.level());
        eq(0.125,longBar.fraction(0.99f));
        eq(null,McMmo.parseBar("Ender Dragon"));
        var cfg=new Settings();
        var data=new McMmo();
        data.configure(cfg,1000);
        data.requested("mcstats",2000,true);
        eq(true,data.message("Bergbau: 2,100 XP(1.250/5.000)\nHolzfällen: 96 XP(250/500)\nAngeln: 96 XP(0/110)\nZähmen: 0\nGesamtlevel: 2.292","",2200));
        eq(0.25,data.progress.get("Bergbau"));
        eq(0.5,data.progress.get("Holzfällen"));
        eq(0.0,data.progress.get("Angeln"));
        eq(null,data.progress.get("Zähmen"));
        eq(null,data.progress.get(McMmo.POWER));
        eq(List.of("Zähmen","Angeln","Holzfällen","Bergbau"),data.ordered(Settings.SkillOrder.LOW));
        eq(List.of("Bergbau","Angeln","Holzfällen","Zähmen"),data.ordered(Settings.SkillOrder.HIGH));
        var az=data.ordered(Settings.SkillOrder.AZ).stream().filter(data.levels::containsKey).toList();
        eq(List.of("Angeln","Bergbau","Holzfällen","Zähmen"),az);
        eq(az.reversed(),data.ordered(Settings.SkillOrder.ZA).stream().filter(data.levels::containsKey).toList());
        eq(McMmo.ORDER,data.ordered(Settings.SkillOrder.DEFAULT));
        data.experienceBar("§bHolzfällen Level: §696",0.75f);
        eq(0.75,data.progress.get("Holzfällen"));
        data.message("Holzfällen erhöht auf 97.","",2550);
        eq(null,data.progress.get("Holzfällen"));
        data.experienceBar("Woodcutting Lv.96",0.98f);
        eq(null,data.progress.get("Holzfällen"));
        eq(List.of("Bergbau","Holzfällen","Angeln","Zähmen"),data.ordered(Settings.SkillOrder.HIGH));
        data.experienceBar("Woodcutting Lv.97  12.5% (125/1,000)",0.99f);
        eq(0.125,data.progress.get("Holzfällen"));
        data.experienceBar("Woodcutting Lv.97",0.25f);
        eq(0.25,data.progress.get("Holzfällen"));
        data.experienceBar("Bergbau Level: 2,101",0.5f);
        eq(2101,data.levels.get("Bergbau"));
        eq(2294,data.levels.get(McMmo.POWER));
        data.message("Bergbau erhöht auf 2.101.","",2600);
        eq(2294,data.levels.get(McMmo.POWER));
        eq(0.5,data.progress.get("Bergbau"));
        data.experienceBar("Wither",0.85f);
        data.experienceBar("Bergbau Level: 2,101",Float.NaN);
        data.experienceBar("Bergbau Level: 2,101",-0.1f);
        data.experienceBar("Smelting Lv.8",1.0f);
        eq(0.5,data.progress.get("Bergbau"));
        eq(3,data.progress.size());
        data.board(McMmo.boardKind("§aBergbau"),Map.of("Level","2101","Aktuelle XP","3.000","Verbleibende XP","1.000"),3000);
        eq(0.75,data.progress.get("Bergbau"));
        data.board(McMmo.boardKind("Fishing"),Map.of("Level","96","Current XP","30","Remaining XP","90"),3200);
        eq(0.25,data.progress.get("Angeln"));
        data.message("Mining: 2,101 XP(0/0)\nFishing: 96 XP(200/100)","",3300);
        eq(0.75,data.progress.get("Bergbau"));
        eq(0.25,data.progress.get("Angeln"));
        data.board(McMmo.STATS,Map.of("§aAngeln","97","Bergbau","2101"),3400);
        eq(null,data.progress.get("Angeln"));
        eq(0.75,data.progress.get("Bergbau"));
        cfg.skillLevels.putAll(data.levels);
        cfg.skillProgress.putAll(data.progress);
        data.reset();
        eq(Map.of(),data.progress);
        data.configure(cfg.copy(),4000);
        eq(cfg.skillProgress,data.progress);
        cfg.mcLevels=false;
        data.configure(cfg,4100);
        data.experienceBar("Mining Lv.2101",0.25f);
        eq(0.75,data.progress.get("Bergbau"));
    }

    private static void mcMmoPosition() {
        var cfg=new Settings();
        var live=new McMmo();
        live.configure(cfg,1);
        live.message("Holzfällen erhöht auf 96.","",100);
        live.message("(Baumfäller ist für 152s pausiert)","",100);
        var editor=new McMmoEditor(cfg,live,42,640,360,100,false);
        var box=editor.bounds();
        eq(640,box.x()+box.w());
        eq(0,box.y());
        eq(false,editor.click(box.x()+12,box.y()+8));
        live.reset(); // the preview stays stable while the server data changes
        editor.drag(42,53);
        editor.release(42,53);
        eq(new Ui.Box(30,45,box.w(),box.h()),editor.bounds());
        eq(new McMmoHud.Position(1,0),cfg.mcPosition);
        var tools=editor.toolbox();
        eq(true,editor.click(tools.x()+tools.w()-12,tools.y()+tools.h()-12));
        var stored=cfg.mcPosition;
        eq(30.0/(640-box.w()),stored.x());
        eq(45.0/(360-box.h()),stored.y());
        editor=new McMmoEditor(cfg,live,56,320,240,200,true);
        editor.drag(-10,-40);
        editor.release(-10,-40);
        eq(0,editor.bounds().x());
        eq(0,editor.bounds().y());
        tools=editor.toolbox();
        eq(true,editor.click(tools.x()+9,tools.y()+tools.h()-12));
        eq(stored,cfg.mcPosition);
        editor=new McMmoEditor(cfg,live,5,640,360,200,true);
        editor.drag(900,600);
        editor.release(900,600);
        editor.resize(320,240);
        eq(320,editor.bounds().x()+editor.bounds().w());
        eq(240,editor.bounds().y()+editor.bounds().h());
        tools=editor.toolbox();
        eq(false,editor.click(tools.x()+20,tools.y()+tools.h()-26));
        eq(320,editor.bounds().x()+editor.bounds().w());
        eq(0,editor.bounds().y());
        tools=editor.toolbox();
        eq(true,editor.click(tools.x()+tools.w()-12,tools.y()+tools.h()-12));
        eq(new McMmoHud.Position(1,0),cfg.mcPosition);
        eq(new McMmoHud.Position(1,0),new McMmoHud.Position(1.7,-0.5));
        eq(new McMmoHud.Position(1,0),new McMmoHud.Position(Double.NaN,Double.POSITIVE_INFINITY));
        for (int zoom=50;zoom<=150;zoom+=5) {
            cfg.mcScale=zoom;
            for (var screen:List.of(new int[]{320,240},new int[]{421,259},new int[]{854,462})) {
                int w=screen[0],h=screen[1];
                for (int x:List.of(0,1,w/2,w-1,w)) {
                    for (int y:List.of(0,1,h/2,h-1,h)) {
                        editor=new McMmoEditor(cfg,live,56,w,h,100,true);
                        editor.drag(x,y);
                        editor.release(x,y);
                        var b=editor.bounds();
                        eq(true,b.x()>=0 && b.y()>=0 && b.x()+b.w()<=w && b.y()+b.h()<=h);
                        var panel=editor.toolbox();
                        eq(true,panel.x()+panel.w()<=b.x() || panel.x()>=b.x()+b.w());
                        eq(true,panel.x()>=0 && panel.x()+panel.w()<=w && panel.y()+panel.h()<=h);
                        var p=McMmoHud.Position.at(w,h,b,b.x(),b.y());
                        eq(b,McMmoHud.Frame.of(w,h,56,13,1,zoom,p,13).bounds());
                        var larger=McMmoHud.Frame.of(w,h,56,McMmo.ORDER.size(),10,zoom,p).bounds();
                        eq(true,larger.x()>=0 && larger.y()>=0 && larger.x()+larger.w()<=w && larger.y()+larger.h()<=h);
                    }
                }
            }
        }
    }

    private static void mcMmoScaling() {
        var cfg=new Settings();
        cfg.opacity=25;
        cfg.scale=55;
        cfg.chatScale=120;
        eq(70,cfg.mcScale);
        eq(50,cfg.mcOpacity);
        eq(0x80192128,cfg.mcPanelColor());
        for (int percent=50;percent<=150;percent+=5) {
            var normal=McMmoHud.Layout.of(854,431,13,2,percent);
            eq(percent/100f,normal.scale());
            eq(102,normal.width());
            eq(180,normal.height(2));
            for (int[] screen:List.of(new int[]{320,158},new int[]{320,209},new int[]{660,338},new int[]{854,431})) {
                for (int count:List.of(0,1,13,McMmo.ORDER.size())) {
                    for (int clocks:List.of(0,1,3,10)) {
                        var layout=McMmoHud.Layout.of(screen[0],screen[1],count,clocks,percent);
                        eq(true,layout.scale()>=0.5f && layout.scale()<=percent/100f);
                        eq(true,layout.height(clocks)*layout.scale()<=screen[1]+0.001f);
                        eq(true,layout.width()*layout.scale()<=screen[0]/2-7+0.001f);
                        eq(true,layout.rows()*layout.columns()>=count && layout.cell()>=72);
                        eq(true,layout.line()>=8 && layout.clockLine()>=10);
                        eq(count==0?0:17+layout.rows()*layout.line(),layout.levelHeight());
                        if (clocks==0) eq(layout.levelHeight(),layout.height(0));
                        else {
                            eq(count==0?0:layout.levelHeight()+2,layout.timerTop());
                            eq(layout.height(clocks),layout.timerTop()+clocks*layout.clockLine()+5);
                        }
                    }
                }
            }
        }
        cfg.mcScale=145;
        cfg.mcOpacity=20;
        eq(0x33192128,cfg.mcPanelColor());
        cfg.mcOpacity=100;
        eq(0xFF192128,cfg.mcPanelColor());
        eq(0x40232E37,cfg.panelColor());
        eq(55,cfg.scale);
        eq(120,cfg.chatScale);
    }

    private static void progressAnimation() {
        var m=new UiMotion();
        m.begin(0,1,true);
        eq(0f,m.progress("skill",0.6f));
        eq(0f,m.progress("cooldown",1f));
        float last=0;
        for(int ms=20;ms<=420;ms+=20){
            m.begin(ms,1,true);
            float remaining=1-ms/10000f;
            float timer=m.progress("cooldown",remaining);
            eq(true,timer>0 && timer<=remaining);
            float shown=m.progress("skill",0.6f);
            eq(true,shown>=last && shown<=0.6f);
            last=shown;
        }
        eq(0.6f,last);
        eq(0f,m.progress("boss",0.3f));
        eq(0.6f,m.progress("skill",0.9f));
        m.begin(540,1,true);
        eq(0.85f,m.progress("cooldown",0.85f));
        float halfway=m.progress("skill",0.9f);
        eq(true,halfway>0.6f && halfway<0.9f);
        eq(halfway,m.progress("skill",1));
        m.begin(780,1,true);
        eq(1f,m.progress("skill",1));
        eq(0f,m.progress("skill",0));
        for(int i=1;i<=30;i++){
            m.begin(780+16*i,1,true);
            float shown=m.progress("skill",i/30f);
            if(i==30)eq(true,shown>0.75f && shown<1);
        }
        m.begin(1500,1,true);
        eq(1f,m.progress("skill",1));
        eq(0f,m.progress("boss",0.3f));
        m.begin(1501,1,false);
        eq(0.3f,m.progress("boss",0.3f));
        eq(1f,m.progress("job",1.3f));
        eq(0f,m.progress("quest",-0.1f));
    }

    private static void mcMmoBars() {
        var data=new McMmo();
        data.configure(new Settings(),1000);
        data.message("(Baumfäller ist für 152s pausiert)","",2000);
        var first=data.timers.get("Baumfäller");
        eq(1.0,first.remaining(2000));
        eq(0.75,first.remaining(40000));
        eq(0.5,first.remaining(78000));
        eq(0.0,first.remaining(154000));
        eq(0.0,first.remaining(154001));
        data.message("(Baumfäller ist für 76s pausiert)","",78300);
        eq(first,data.timers.get("Baumfäller"));
        data.board(McMmo.COOLDOWNS,Map.of("Baumfäller","38","Gigabohrer","60"),116000);
        eq(0.25,data.timers.get("Baumfäller").remaining(116000));
        eq(1.0,data.timers.get("Gigabohrer").remaining(116000));
        data.message("Baumfäller aktiviert","",120000);
        eq(true,data.timers.get("Baumfäller").active());
        data.message("(Baumfäller ist für 100s pausiert)","",121000);
        eq(1.0,data.timers.get("Baumfäller").remaining(121000));
        data.message("(Baumfäller ist für 50s pausiert)","",221100);
        eq(1.0,data.timers.get("Baumfäller").remaining(221100));
        data.message("Berserker abgelaufen","",230000);
        eq(0.5,data.timers.get("Berserker").remaining(350000));
        data.message("(Berserker ist für 60s pausiert)","",290000);
        eq(0.5,data.timers.get("Berserker").remaining(290000));
        for (int gui=1;gui<=6;gui++) for (int zoom=50;zoom<=150;zoom+=5) {
            var bars=McMmoHud.Bars.grid(gui,zoom/100f,413.25f,5.75f);
            int height=Math.max(1,Math.round(gui*zoom/100f));
            for (int row=0;row<20;row++) {
                var xp=bars.track(new Ui.Box(-99,15+row*10,96,10),3,67);
                var clock=bars.track(new Ui.Box(-102,220+row*13,102,13),14,58);
                eq(height,xp.h());
                eq(height,clock.h());
                // Either adjacent pixel is valid for an edge exactly halfway between them.
                double edge=(5.75+(25+row*10)*zoom/100.0)*gui;
                eq(true,Math.abs(xp.y()+xp.h()-edge)<=0.5001);
            }
        }
    }

    private static void mcMmo() {
        var cfg=new Settings();
        var data=new McMmo();
        data.configure(cfg,1000);
        eq("",data.query(4999));
        eq("mcstats",data.query(5000));
        eq(true,data.message("§aSkill-Statistik\n-=Sammelskills=-\nBergbau: 1.150 XP(90/230)\nHolzfällen: 89 XP(23/234)\nSchwert: 52 XP(2/99)\nGesamtlevel: 1,650","",5100));
        eq(1150,data.levels.get("Bergbau"));
        eq(52,data.levels.get("Schwertkampf"));
        eq(false,data.message("Du bist nun Level 4 in Woodcutter.","",5150));
        eq(false,data.message("Jemand: Holzfällen erhöht auf 50.","",5200));
        eq(89,data.levels.get("Holzfällen"));
        for (int n=90;n<=96;n++) data.message("Holzfällen erhöht auf "+n+".","",5300+n);
        eq(96,data.levels.get("Holzfällen"));
        eq(1657,data.levels.get(McMmo.POWER));
        eq(true,data.highlight("Holzfällen",6000));
        eq(false,data.highlight("Holzfällen",10200));
        eq("mccooldown",data.query(8500));
        eq(true,data.message("--= mcMMO Fähigkeiten Cooldowns =--\nBaumfäller - 192 Sekunden verbleiben\nGigabohrer - Bereit!","",8600));
        eq(false,data.message("[Zufallsteleport] Du hast noch Abklingzeit! Bitte warte 593s!","",8700));
        eq(1,data.timers.size());
        data.message("Du hebst deine Axt. (Baumfäller ist für 152s pausiert)","diamond_axe",10000);
        var timer=data.timers.get("Baumfäller");
        eq("2:32",timer.text(10000));
        eq("2:32",timer.text(10999));
        eq("2:31",timer.text(11000));
        eq("0:01",timer.text(161999));
        data.expire(162000);
        eq(0,data.timers.size());
        data.message("Holzfällen Superfähigkeit CDs - (Baumfäller 81s), (Schädelspalter 6s)","iron_axe",163000);
        eq(2,data.timers.size());
        eq("1:21",data.timers.get("Baumfäller").text(163000));
        data.message("Dein Schädelspalter ist wieder bereit!","",164000);
        eq(1,data.timers.size());
        data.message("**Super-Brecher aktiviert**","",165000);
        data.message("**Super-Brecher aktiviert**","",165300);
        eq("Aktiv",data.timers.get("Superbrecher").text(165300));
        eq("",data.query(165449));
        eq("mccooldown",data.query(165450));
        eq("",data.query(168000));
        eq(true,data.message("Superbrecher - 157 Sekunden verbleiben","",165600));
        data.message("**Super-Brecher ist ausgelaufen**","",176600);
        eq("2:26",data.timers.get("Superbrecher").text(176600));
        data.message("Du bist zu müde um diese Fähigkeit zu verwenden. (86s)","iron_pickaxe",180000);
        eq("1:26",data.timers.get("Superbrecher").text(180000));
        data.message("**Deine Fähigkeiten sind wieder bereit**","",181000);
        eq(0,data.timers.size());
        data.message("**Baumfäller abgelaufen**","",182000);
        eq("~4:00",data.timers.get("Baumfäller").text(182000));
        data.message("You ready your Axe. (Tree Feller is on cooldown for 43s)","",183000);
        eq("0:43",data.timers.get("Baumfäller").text(183000));
        data.message("Your Tree Feller ability is refreshed!","",184000);
        data.message("Alexs Gigabohrer ist ausgelaufen.\nAlex benutzte Baumfäller!\n[ mcMMO @Baumfäller Rang 1 freigeschaltet! ]","",184100);
        eq(0,data.timers.size());
        eq(McMmo.STATS,McMmo.boardKind("§emcMMO Stats"));
        eq("",McMmo.boardKind("mcMMO Stats: Alex"));
        eq(McMmo.COOLDOWNS,McMmo.boardKind("mcMMO Abklingzeiten"));
        var board=Map.of("Holzfällen","96","Akrobatik: 28","","Schwert","57","Gesamt-Level","1,812");
        data.board(McMmo.STATS,board,185000);
        eq(57,data.levels.get("Schwertkampf"));
        eq(28,data.levels.get("Akrobatik"));
        eq(1812,data.levels.get(McMmo.POWER));
        data.message("Woodcutting increased to 97.","",185500);
        data.board(McMmo.STATS,board,186000);
        eq(97,data.levels.get("Holzfällen"));
        eq(1813,data.levels.get(McMmo.POWER));
        var durations=Map.of("Sägezahnschlag","41","Giga Drill B..","99","Berserker","0");
        data.board(McMmo.COOLDOWNS,durations,190000);
        data.board(McMmo.COOLDOWNS,durations,200000);
        eq(2,data.timers.size());
        eq("0:31",data.timers.get("Sägezahnschlag").text(200000));
        eq("1:29",data.timers.get("Gigabohrer").text(200000));
        data.requested("mcstats",201000,false);
        eq(false,data.message("[mcMMO] Stats\nMining: 1,190 XP(3/100)\nTaming: 0","",201100));
        eq(1190,data.levels.get("Bergbau"));
        eq(0,data.levels.get("Zähmen"));
        data.requested("mccooldowns",201500,false);
        eq(false,data.message("Serrated Strikes - Ready!\nGiga Drill Breaker - 56 seconds left","",201600));
        eq(1,data.timers.size());
        eq("0:56",data.timers.get("Gigabohrer").text(201600));
        cfg.skillLevels=new LinkedHashMap<>(data.levels);
        var previous=new McMmo();
        previous.configure(cfg.copy(),201610);
        eq(data.levels,previous.levels);
        eq(0,previous.timers.size());
        for (String line:List.of("Baumfäller aktiviert","Schädelspalter aktiviert!","Gigabohrer wurde aktiviert",
                "Grünes Land aktiviert","Sägezahnschlag aktiviert","Berserker aktiviert","SUPER BREAKER ACTIVATED"))
            previous.message("**"+line+"**","",201620);
        eq(7,previous.timers.size());
        eq("mccooldown",previous.query(202100));
        previous.message("Deine Grünes Land Fähigkeit ist wieder bereit!","",202110);
        eq(6,previous.timers.size());
        eq(false,previous.message("Hallo\nBaumfäller - 8 Sekunden verbleiben","",202120));
        eq(8,previous.timers.get("Baumfäller").seconds(202120));
        cfg.mcAuto=false;
        data.configure(cfg,202000);
        data.message("**Berserker aktiviert**","",203000);
        eq("",data.query(205000));
        cfg.mcCooldowns=false;
        data.configure(cfg,206000);
        data.message("(Baumfäller ist für 150s pausiert)","",206500);
        eq(0,data.timers.size());
        data.reset();
        eq(0,data.levels.size());
        eq("",data.query(210000));
    }

    private static void liveQuestChecks(){
        var cfg=new Settings();
        var d=cfg.suite;
        var journal=new QuestJournal();
        int[] commands={0};
        Runnable send=()->{
            eq(true,journal.sending());
            commands[0]++;
        };
        String title="Quest-Tagebuch";
        String sugar="Ein Löffelchen voll Zucker", ore="Der Erzfarmer";
        String a=sugar+"\n- Platzieren Zuckerrohr: 1/10\n- Abgeben Zuckerrohr: 3/20";
        String b=ore+"\n- Abbauen Tiefenschiefer-Diamanterz: 0/16";
        var first=List.of(a,b);
        journal.join(0);
        journal.tick(d,2000,QuestJournal.moving(false,0,0),send);
        journal.tick(d,2050,QuestJournal.moving(false,0.2,0),send);
        journal.tick(d,2100,QuestJournal.moving(true,0,0),send);
        eq(0,commands[0]);
        journal.tick(d,2150,QuestJournal.moving(true,-0.1,0),send);
        eq(1,commands[0]);
        eq(false,journal.sending());
        eq(false,journal.manualPending(2050));
        eq(QuestJournal.Result.AUTOMATIC,journal.receive(d,title,first,2300));
        eq(true,journal.changed());
        eq(2,d.quests.size());
        eq(true,journal.message(d,"- Platzieren Zuckerrohr: 3/10",2500));
        eq(6,d.quests.get(sugar).done());
        eq(30,d.quests.get(sugar).total());
        eq(false,journal.message(d,"- Platzieren Zuckerrohr: 3/10",2501));
        eq(true,journal.progress(d,"[Quest] Abbauen Tiefenschiefer-Diamanterz: 2 von 16"));
        eq(2,d.quests.get(ore).done());
        eq(false,journal.progress(d,"Nick: Abbauen Tiefenschiefer-Diamanterz: 12/16"));
        eq(false,journal.progress(d,"Abbauen Tiefenschiefer-Diamanterz: 17/16"));
        eq(false,journal.progress(d,"Anderes Ziel: 5/10"));
        eq(false,d.parse("[Quest] Platzieren Zuckerrohr: 3/10",1000,false));
        eq(2,d.quests.size());
        // Movement and time never re-arm the join request.
        for(int i=3000;i<3600000;i+=300)journal.tick(d,i,true,send);
        eq(1,commands[0]);
        eq(true,journal.message(d,"[Quest] Abbauen Tiefenschiefer-Diamanterz: 3/16",3600000));
        eq(true,journal.displayedProgress());
        eq(false,journal.message(d,"Hinweis: 3/16",3600001));
        eq(false,journal.displayedProgress());
        var tile=d.tile("Quests");
        d.put("Quests",new SuiteData.Tile(false,100,80,tile.pos()));
        eq(true,journal.message(d,"[Quest] Tiefenschiefer-Diamanterz abbauen: 4/16",3600100));
        eq(false,journal.displayedProgress());
        eq(4,d.quests.get(ore).done());
        d.put("Quests",tile);
        d.quests.put(ore,d.quests.get(ore).pin());
        eq(true,journal.message(d,"Abbauen Tiefenschiefer-Diamanterz: 5/16",3600200));
        eq(false,journal.displayedProgress());
        eq(true,journal.message(d,"- Abgeben Zuckerrohr: 4/20",3600300));
        eq(true,journal.displayedProgress());
        eq(7,d.quests.get(sugar).done());
        eq(true,journal.progress(d,"Abgeben Zuckerrohr: 5/20 und eine Warnung"));
        eq(false,journal.displayedProgress());
        journal.request(3601000);
        eq(true,journal.manualPending(3601100));
        eq(QuestJournal.Result.UNRELATED,journal.receive(d,title,List.of(b,""),3601150));
        var reversed=List.of(b.replace("0/16","5/16"),a.replace("1/10","4/10"));
        eq(QuestJournal.Result.MANUAL,journal.receive(d,title,reversed,3601200));
        eq(7,d.quests.get(sugar).done());
        eq(5,d.quests.get(ore).done());
        eq(false,d.quests.get(ore).pinned());
        journal.request(3602000);
        eq(QuestJournal.Result.MANUAL,journal.receive(d,title,List.of(a,"Zweite Quest\n- Platzieren Zuckerrohr: 2/10"),3602100));
        eq(false,journal.progress(d,"Platzieren Zuckerrohr: 4/10"));
        eq(false,journal.displayedProgress());
        eq(true,journal.progress(d,"Zweite Quest: Platzieren Zuckerrohr: 6/10"));
        eq(6,d.quests.get("Zweite Quest").done());
        eq(4,d.quests.get(sugar).done());
        eq(false,d.quests.containsKey(ore));
        journal.request(3603000);
        eq(QuestJournal.Result.MANUAL,journal.receive(d,title,List.of("Du hast aktuell keine Quests akzeptiert!"),3603100));
        d.progress("Lokales Ziel",1,2);
        eq(true,journal.message(d,"Quest angenommen: Neue Aufgabe",3604000));
        eq(false,journal.displayedProgress());
        eq(true,journal.message(d,"- Killen Wärter: 0/3",3604100));
        eq(true,journal.message(d,"- Killen Wärter: 1/3",3604200));
        eq(3,d.quests.get("Neue Aufgabe").total());
        journal.tick(d,4000000,true,send);
        eq(1,commands[0]);
        journal.join(5000000);
        journal.tick(d,5002000,true,send);
        journal.tick(d,5011000,true,send);
        journal.tick(d,5999000,true,send);
        eq(2,commands[0]); // No retry on timeout.
        journal.reset();
        eq(false,journal.progress(d,"Killen Wärter: 3/3"));
    }

    private static void questStatusChecks(){
        var cfg=new Settings();
        var data=cfg.suite;
        var hud=new Dashboard(null,cfg,false);
        var journal=new QuestJournal();
        journal.join(0);
        journal.tick(data,2100,true,()->{});
        eq(true,journal.message(data,"Quest angenommen: Der Erzfarmer",2200));
        eq(false,journal.displayedProgress());
        eq("Der Erzfarmer",hud.lines("Quests",2200).getFirst().name());
        eq("Der Erzfarmer · 1 Tag",hud.lines("Quests",2200).getFirst().title());
        eq(true,journal.message(data,"- Abbauen Tiefenschiefer-Diamanterz: 0/16",2210));
        eq("0/16",hud.lines("Quests",2210).getFirst().value());
        // A delayed join response must not erase a newly accepted quest.
        eq(QuestJournal.Result.AUTOMATIC,journal.receive(data,"Tagebuch",List.of("Keine Quests"),2300));
        eq(true,journal.message(data,"[Quests] Abbauen Tiefenschiefer-Diamanterz: 2/16",7000));
        eq(true,journal.message(data,"[Quest] Quest angenommen: Der Erzfarmer",7100));
        eq("2/16",hud.lines("Quests",7100).getFirst().value());
        eq(false,journal.message(data,"Alex: Quest abgeschlossen: Der Erzfarmer",7400));
        eq(true,journal.message(data,"[Quests] **Quest abgeschlossen: DER ERZFARMER**",7500));
        eq(false,journal.displayedProgress());
        var waiting=hud.lines("Quests",7500).getFirst();
        eq(true,waiting.title().startsWith("Der Erzfarmer · in "));
        eq("",waiting.value());
        eq("",waiting.task());
        eq(-1.0,waiting.fraction());
        var completed=data.quests.get("Der Erzfarmer");
        eq(true,completed.ready()>System.currentTimeMillis());
        eq("Der Erzfarmer · in 01:02:03",Dashboard.questTitle("Der Erzfarmer",completed,completed.ready()-3723000));
        eq("in 1 T 00:00:00",Dashboard.delay(86400000));
        eq("in 00:00:01",Dashboard.delay(1));
        eq("Der Erzfarmer · Bereit",Dashboard.questTitle("Der Erzfarmer",completed,completed.ready()));
        eq(completed,cfg.copy().suite.quests.get("Der Erzfarmer"));
        eq(false,journal.progress(data,"Abbauen Tiefenschiefer-Diamanterz: 3/16"));
        eq(false,data.parse("Der Erzfarmer: 3/16",System.currentTimeMillis(),false));
        eq(true,journal.message(data,"Du hast die Quest „Der Erzfarmer“ angenommen!",8000));
        eq(true,data.quests.get("Der Erzfarmer").pinned());
        eq(0,data.quests.get("Der Erzfarmer").done());
        eq("Der Erzfarmer · 1 Tag",hud.lines("Quests",8000).getFirst().title());
        data.quests.computeIfPresent("Der Erzfarmer",(k,q)->q.pin());
        eq(true,journal.message(data,"Du hast die Quest „Der Erzfarmer“ erfolgreich abgeschlossen!",8100));
        eq(true,hud.lines("Quests",8100).isEmpty());
        eq(true,journal.message(data,"Quest angenommen: Wärter des Lichts?",8200));
        eq(true,journal.message(data,"- Killen Wärter: 0/3",8210));
        journal.request(8300);
        eq(true,journal.message(data,"[Quest] Abgebrochen: Wärter des Lichts?",8400));
        eq(QuestJournal.Result.MANUAL,journal.receive(data,"Tagebuch",List.of("Wärter des Lichts?\n- Killen Wärter: 0/3"),8500));
        eq(true,hud.lines("Quests",8500).isEmpty());
        eq(true,journal.message(data,"Quest angenommen: Materialkunde 101",8600));
        eq("Materialkunde 101",hud.lines("Quests",8600).getFirst().title());
        eq(true,journal.message(data,"Quest abgeschlossen: Materialkunde 101",8700));
        eq(true,hud.lines("Quests",8700).isEmpty());
        eq(true,data.importedQuests.isEmpty());
        data.progress("Eigene Aufgabe",1,3);
        eq(false,journal.message(data,"Quest abgebrochen: Eigene Aufgabe",9000));
        eq("Eigene Aufgabe",hud.lines("Quests",9000).getFirst().name());
        journal.tick(data,500000,true,()->{throw new AssertionError("Unexpected diary request");});
    }

    private static void questChecks(){
        questStatusChecks();
        var old=new SuiteData();
        String well="Am Grund des Brunnens";
        old.importedQuests.add(well);
        old.quests.put(well,new SuiteData.Quest(0,0,0,0,true,"Mit Axy sprechen"));
        old.normalize();
        eq("Am Grund des Brunnens · 14 Tage",Dashboard.questTitle(well,old.quests.get(well),0));
        old.quests.put(well,new SuiteData.Quest(0,0,0,0,true));
        old.normalize();
        eq(0,old.quests.get(well).days());
        eq(14,SuiteData.defaultDays("In die Tiefe"));
        eq(14,SuiteData.defaultDays("Wächter des Lichts?"));
        liveQuestChecks();
        var cfg=new Settings();
        var d=cfg.suite;
        for(int p=0;p<SuiteData.PROFILES.size();p++){
            d.switchProfile(cfg,p);
            eq(true,d.tile("Quests").visible());
        }
        var original=d.tile("Quests");
        d.put("Quests",new SuiteData.Tile(false,100,80,original.pos()));
        eq(false,cfg.copy().suite.tile("Quests").visible());
        d.switchProfile(cfg,0);
        var journal=new QuestJournal();
        journal.join(100);
        int[] sent={0};
        Runnable send=()->{sent[0]++;journal.request(2200);};
        journal.tick(d,2099,true,send);
        journal.tick(d,2100,false,send);
        eq(0,sent[0]);
        journal.tick(d,2200,true,send);
        journal.tick(d,3100,true,send);
        eq(1,sent[0]);
        var pages=List.of("§5§lWärter des Lichts?\n- Killen Wärter: 1/3\n",
            "Der Erzfarmer\r\n- Abbauen Tiefenschiefer-Diamanterz: 4 / 16",
            "Ein Löffelchen voll Zucker\n- Platzieren Zuckerrohr: 0/10",
            "Wilde Wesen\n- Sprich mit Humboldt",
            "Mehrere Ziele\n- Steine: 3/7\n- Holz: 2 von 3");
        String title="§dQuest-Tagebuch";
        eq(QuestJournal.Result.UNRELATED,journal.receive(d,"Roman",List.of("Eine Geschichte"),3000));
        eq(QuestJournal.Result.AUTOMATIC,journal.receive(d,title,pages,3200));
        eq(5,d.quests.size());
        eq(5,cfg.copy().suite.importedQuests.size());
        eq(true,d.quests.values().stream().allMatch(SuiteData.Quest::pinned));
        eq(new SuiteData.Quest(1,3,0,14,true,"Wärter töten"),d.quests.get("Wärter des Lichts?"));
        eq(new SuiteData.Quest(4,16,0,1,true,"Tiefenschiefer-Diamanterz abbauen"),d.quests.get("Der Erzfarmer"));
        eq("Mit Humboldt sprechen",d.quests.get("Wilde Wesen").task());
        eq("Tiefenschiefer-Diamanterz abbauen",cfg.copy().suite.quests.get("Der Erzfarmer").pin().task());
        var goals=List.of(new SuiteData.Objective("Steine",3,7),new SuiteData.Objective("Holz",2,3));
        eq(goals,d.quests.get("Mehrere Ziele").objectives());
        eq(goals,cfg.copy().suite.quests.get("Mehrere Ziele").pin().objectives());
        eq(false,journal.progress(d,"Mehrere Ziele: 6/10"));
        var group=new Dashboard(null,cfg,false).lines("Quests",3200).getLast();
        eq("Mehrere Ziele",group.name());
        eq(goals,group.objectives());
        eq(35,group.height());
        eq(3/7.0,goals.getFirst().fraction());
        eq("2/3",goals.getLast().value());
        var lines=List.of(group,group,group);
        var firstPage=Dashboard.questPage(lines,88,1,0);
        var nextPage=Dashboard.questPage(lines,88,1,10000);
        eq(2,firstPage.end());
        eq(firstPage.end(),nextPage.start());
        eq(3,nextPage.end());
        eq(firstPage.height(),nextPage.height());
        eq(firstPage,Dashboard.questPage(lines,88,1,20000));
        var tiny=Dashboard.questPage(lines,40,1.5f,0);
        eq(1,tiny.end());
        eq(true,tiny.height()*tiny.zoom()<=40.01);
        eq(true,journal.progress(d,"Steine: 7/7"));
        var updated=d.quests.get("Mehrere Ziele").objectives();
        eq("7/7",updated.getFirst().value());
        eq(1.0,updated.getFirst().fraction());
        eq(goals.getLast(),updated.getLast());
        eq(true,journal.progress(d,"Steine: 3/7"));
        eq(0,d.quests.get("Wilde Wesen").total());
        eq(5,d.quests.get("Mehrere Ziele").done());
        eq(10,d.quests.get("Mehrere Ziele").total());
        eq(QuestJournal.Result.UNRELATED,journal.receive(d,title,pages,3300));
        d.progress("Lokale Aufgabe",1,2);
        d.finish("Der Erzfarmer",5000);
        journal.join(4000);
        journal.request(4500);
        journal.tick(d,6500,true,send);
        eq(1,sent[0]);
        eq(QuestJournal.Result.MANUAL,journal.receive(d,title,List.of(pages.getFirst()),6600));
        eq(Set.of("Wärter des Lichts?","Lokale Aufgabe","Der Erzfarmer"),d.quests.keySet());
        journal.request(6700);
        eq(QuestJournal.Result.UNRELATED,journal.receive(d,title,List.of(),6800));
        eq(3,d.quests.size());
        eq(QuestJournal.Result.MANUAL,journal.receive(d,title,List.of("Du hast aktuell keine Quests akzeptiert!"),6900));
        eq(Set.of("Lokale Aufgabe","Der Erzfarmer"),d.quests.keySet());
        journal.request(7000);
        eq(QuestJournal.Result.UNRELATED,journal.receive(d,title,pages,16000));
        eq(true,journal.message(d,"Quest angenommen: Ein Löffelchen voll Zucker",16100));
        eq(false,journal.message(d,"Ziele",16120));
        eq(true,journal.message(d,"- Platzieren Zuckerrohr: 0/10",16140));
        eq(new SuiteData.Quest(0,10,0,1,true,"Zuckerrohr platzieren"),d.quests.get("Ein Löffelchen voll Zucker"));
        eq(true,journal.message(d,"Du hast die Quest Ein Löffelchen voll Zucker aufgegeben",16150));
        eq(true,journal.message(d,"Quest angenommen: Test",16151));
        eq(true,journal.message(d,"- Sprich mit Adalbert",16152));
        eq("Mit Adalbert sprechen",d.quests.get("Test").task());
        eq(true,journal.message(d,"- Sammeln Äpfel: 1/5",16153));
        var mixed=d.quests.get("Test").objectives();
        eq("Aktiv",mixed.getFirst().value());
        eq("Mit Adalbert sprechen",mixed.getFirst().task());
        eq("Äpfel sammeln",mixed.getLast().task());
        eq("1/5",mixed.getLast().value());
        eq("Diamanten zu Martin bringen",QuestJournal.instruction("- Liefere Diamanten zu Martin: "));
        eq("Fisch fangen",QuestJournal.instruction("- Fisch fangen:"));
        eq("Werkbank herstellen",QuestJournal.instruction("Herstellen Werkbank"));
        eq(21,new Dashboard.Line("Test","1/3",1/3.0,"Testziel").height());
        eq(13,new Dashboard.Line("Test","Bereit").height());
        eq(false,d.quests.containsKey("Ein Löffelchen voll Zucker"));
        journal.join(20000);
        journal.reset();
        journal.tick(d,30000,true,send);
        eq(1,sent[0]);
    }

    private static void updateChecks() throws Exception {
        questChecks();
        String tag="v2.10.0";
        String json="""
            {"tag_name":"v2.10.0","draft":false,"prerelease":false,
             "assets":[{"name":"b2_KrynsMakros.jar","size":300,"state":"uploaded"},
                       {"name":"b2_KrynsMakros-2.10.0+mc26.3.jar","size":300,"state":"uploaded"}]}
            """;
        String v="2.9.9+mc26.3";
        eq(tag,UpdateHint.candidate(json,v,"26.3").tag());
        String notes="## Neu\r\n- **Weg** planen\r\n\r\n* Größe ändern\n+ Test §";
        var data=com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        data.addProperty("body",notes);
        var release=UpdateHint.candidate(data.toString(),v,"26.3");
        eq(tag,release.tag());
        eq(notes,release.notes());
        eq(java.util.List.of("Neu","• Weg planen","• Größe ändern","• Test"),UpdateHint.paragraphs(release.notes()));
        eq(UpdateHint.NONE,UpdateHint.candidate(data.toString(),v,"26.4"));
        data.add("body",com.google.gson.JsonNull.INSTANCE);
        eq("",UpdateHint.candidate(data.toString(),v,"26.3").notes());
        eq("",UpdateHint.candidate(json,v,"26.3").notes());
        eq(1,UpdateHint.paragraphs("\n \n").size());
        eq(1000,UpdateHint.paragraphs("- Eintrag\n".repeat(1000)).size());
        eq("",UpdateHint.candidate(json,"2.10.0+mc26.3","26.3").tag());
        eq("",UpdateHint.candidate(json,"3.0.0+mc26.3","26.3").tag());
        eq("",UpdateHint.candidate(json,v,"26.4").tag());
        eq("",UpdateHint.candidate(json.replace("uploaded","new"),v,"26.3").tag());
        eq("",UpdateHint.candidate(json.replace("false","true"),v,"26.3").tag());
        eq("",UpdateHint.candidate(json.replace(tag,"v2.10.0-rc1"),v,"26.3").tag());
        eq("",UpdateHint.candidate("not json",v,"26.3").tag());
        eq("",UpdateHint.candidate("{}",v,"26.3").tag());
        var cfg=new Settings();
        eq(true,UpdateHint.show(tag,"",cfg));
        eq(false,UpdateHint.show(tag,tag,cfg));
        eq(true,UpdateHint.show(tag,"",cfg.copy()));
        cfg.skippedRelease=tag;
        eq(false,UpdateHint.show(tag,"",cfg.copy()));
        eq(true,UpdateHint.show("v2.11.0","",cfg.copy()));
        cfg.updates=false;
        eq(false,UpdateHint.show("v2.11.0","",cfg.copy()));
        for(int w:new int[]{320,427,854,1920})for(int h:new int[]{240,321,462,1080}){
            for(int count:new int[]{1,3,7,10,12,30,10000}){
                var card=UpdateHint.card(w,h,count);
                var view=UpdateHint.viewport(card);
                eq(true,card.x()>=0&&card.y()>=0&&card.w()<=w&&card.h()<=h);
                eq(true,view.h()>0&&view.y()+view.h()<UpdateHint.action(card,0).y());
                int last=Math.max(0,count-view.h()/12);
                var start=UpdateHint.thumb(view,count,0);
                var end=UpdateHint.thumb(view,count,last);
                eq(view.y(),start.y());
                eq(view.y()+view.h(),end.y()+end.h());
                eq(true,start.h()==end.h()&&start.h()>0);
            }
            var b=UpdateHint.card(w,h,100);
            eq(true,Math.abs(2*b.x()+b.w()-w)<=1&&Math.abs(2*b.y()+b.h()-h)<=1);
            for(int i=0;i<3;i++){
                var a=UpdateHint.action(b,i);
                eq(true,b.has(a.x(),a.y())&&b.has(a.x()+a.w()-1,a.y()+a.h()-1));
                if(i>0)eq(false,overlap(a,UpdateHint.action(b,i-1)));
            }
        }
    }

    private static void jobsHud(){
        var rewards=new JobRewards();
        eq(true,rewards.accept("§e+53,84$ §7+45,99Xp §6+53,84pts",100));
        eq(JobRewards.SAMPLE,rewards.current(101));
        eq(false,rewards.accept("Holzfällen erhöht auf 96.",200));
        eq(false,rewards.accept("Abbau +53,84$ +45,99Xp +53,84pts",201));
        eq(false,rewards.accept("+45,99 XP",202));
        eq(false,rewards.accept("Behutsame Weihnachten 2026",203));
        eq(JobRewards.SAMPLE,rewards.current(204));
        eq(true,rewards.accept("+5.1 $ | +12 EXP | +5.1 pts",800));
        eq(new JobRewards.Reward("+5.1","+12","+5.1"),rewards.current(4299));
        eq(null,rewards.current(4300));
        rewards.accept("+1$ +2xp +3pts",5000);
        rewards.reset();
        eq(null,rewards.current(5001));
        for(int w:new int[]{320,384,427,640,854,1280})for(boolean occupied:new boolean[]{false,true}){
            for(int zoom:new int[]{50,70,100,150}){
                var tile=new SuiteData.Tile(true,zoom,50,null);
                var box=JobRewards.frame(w,240,tile,occupied,2,true).box();
                var idle=JobRewards.frame(w,240,tile,occupied,2,false).box();
                eq(true,box.x()>=0 && box.y()>=0 && box.x()+box.w()<=w/2-91);
                eq(false,occupied && overlap(box,new Ui.Box(w/2-120,216,29,24)));
                eq(idle.y()+idle.h(),box.y()+box.h());
            }
        }
        var cfg=new Settings();
        eq(true,cfg.suite.tile("Jobs").visible());
        var moved=new SuiteData.Tile(false,90,65,new McMmoHud.Position(0,1));
        cfg.suite.put("Jobs",moved);
        eq(moved,cfg.copy().suite.tile("Jobs"));
        eq("06:00",Dashboard.gameTime(0));
        eq("12:00",Dashboard.gameTime(6000));
        eq("23:59",Dashboard.gameTime(17999));
        eq("00:00",Dashboard.gameTime(18000));
        eq("06:01",Dashboard.gameTime(24017));
        eq("05:59",Dashboard.gameTime(-1));
    }

    private static void sidebarChecks(){
        Settings cfg=new Settings();
        eq(true,cfg.hideServerSidebar);
        cfg.hideServerSidebar=false;
        eq(false,cfg.copy().hideServerSidebar);
        eq(false,SuiteData.WIDGETS.contains("Guthaben"));
        for(String widget:SuiteData.WIDGETS){
            eq(70,cfg.suite.tile(widget).zoom());
            eq(50,cfg.suite.tile(widget).opacity());
        }
        eq(new McMmoHud.Position(0,0),cfg.suite.tile("Quests").pos());
        eq(new McMmoHud.Position(1,0),cfg.suite.tile("mcMMO").pos());
        eq(true,cfg.suite.tile("Server").visible());
        eq(new McMmoHud.Position(1,1),cfg.suite.tile("Server").pos());
        var saved=new SuiteData.Tile(true,85,65,new McMmoHud.Position(0.75,0.9));
        cfg.suite.put("Guthaben",saved);
        cfg.suite.normalize();
        eq(saved,cfg.suite.tile("Server"));
        eq(false,cfg.suite.layouts.get(0).containsKey("Guthaben"));
        var data=new Sidebar();
        eq(false,Sidebar.FIELDS.contains("HotbarRandom"));
        eq(List.of(),Dashboard.jobLines(data,false));
        eq(2,Dashboard.jobLines(data,true).size());
        eq(1,Dashboard.serverLines(data,"",-1,false,"12:00").size());
        eq(5,Dashboard.serverLines(data,"",-1,true,"12:00").size());
        eq(50,Dashboard.serverHeight(Dashboard.serverLines(data,"1h 53m",56500,false,"12:00")));
        eq(37,Dashboard.serverHeight(Dashboard.serverLines(data,"",0,false,"12:00")));
        data.values.putAll(Map.of("Spielzeit","1d 23h","Shopregion","/","Welt","Bauwelt","HotbarRandom","An"));
        data.jobs.put("Woodcutter",Sidebar.Experience.parse("5, 9/150"));
        data.jobs.put("Fischer",Sidebar.Experience.parse("8"));
        data.jobs.put("miner",Sidebar.Experience.parse("19, 1,3k/1,6k"));
        eq(50,Dashboard.serverHeight(Dashboard.serverLines(data,"",-1,false,"12:00")));
        eq(68,Dashboard.serverHeight(Dashboard.serverLines(data,"",0,false,"12:00")));
        data.values.put("Flugzeit","1h 53m");
        eq("1h 53m",Dashboard.serverLines(data,"",-1,false,"12:00").getLast().value());
        var jobs=Dashboard.jobLines(data,false);
        eq(List.of("Miner · 19","Woodcutter · 5"),jobs.stream().map(Dashboard.Line::name).toList());
        eq(List.of("1,3k/1,6k","9/150"),jobs.stream().map(Dashboard.Line::value).toList());
        eq(9/150.0,jobs.getLast().fraction());
        var hud=Dashboard.serverLines(data,"1:53:06",56500,false,"12:00");
        eq(List.of("Ingamezeit","Spielzeit","Mietdauer Shop","Flugzeit","Guthaben"),
            hud.stream().map(Dashboard.Line::name).toList());
        eq(List.of("12:00","1d 23h","/","1:53:06","565,00 BT"),
            hud.stream().map(Dashboard.Line::value).toList());
        eq(true,Dashboard.serverDivider(hud,1));
        eq(true,Dashboard.serverDivider(hud,3));
        eq(false,Dashboard.serverDivider(hud,4));
        eq(123456L,Sidebar.amount(Sidebar.clean("§a▸ Guthaben: §e1.234,56 BT")));
        eq(123456L,Sidebar.amount(Sidebar.clean("BT: 1,234.56")));
        eq(0L,Sidebar.amount("Geld: 0 BT"));
        eq(56500L,Sidebar.amount("Geld: 565 BT"));
        var xp=Sidebar.Experience.parse("19, 1,3k/1,6k");
        eq(19,xp.level());
        eq(1300/1600.0,xp.fraction());
        eq("1,3k/1,6k",xp.xp());
        eq(9/150.0,Sidebar.Experience.parse("5, 9/150").fraction());
        eq(null,Sidebar.Experience.parse("5, 9/0"));
        var flight=new FlightBalance();
        flight.sidebar("1h 53m");
        eq("1h 53m",flight.value(0));
        eq(false,flight.takeQuery());
        flight.flying(true,100);
        eq(true,flight.takeQuery());
        flight.message("Flugzeit von Alex:\n> Stunden: 1\n> Minuten: 53\n> Sekunden: 9","Alex",200);
        flight.sidebar("1h 53m");
        eq("1:53:06",flight.value(3200));
        flight.reset();
        eq("",flight.value(3500));
        eq(800L,Sidebar.amount(Sidebar.clean("$8")));
        var board=new net.minecraft.world.scores.Scoreboard();
        var obj=board.addObjective("test",net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY,
            Component.literal("BlocksTal"),net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER,false,null);
        for(int i=1;i<=19;i++)
            board.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly("row"+i),obj).set(i+1);
        var cash=board.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly("cash"),obj);
        cash.display(Component.literal("Guthaben: "));
        cash.set(1);
        eq(20,Sidebar.rows(obj).size());
        eq(false,Sidebar.rows(obj).stream().anyMatch(row->Sidebar.amount(row)>=0));
        cash.numberFormatOverride(new net.minecraft.network.chat.numbers.FixedFormat(Component.literal("1.234,56 BT")));
        eq(true,Sidebar.rows(obj).stream().anyMatch(row->Sidebar.amount(row)==123456L));
        for(String s:List.of("Level: 42","Welt: Bauwelt","10","Rank-Up: 4h 48m","Guthaben:","Geld: -42","Alex: Guthaben: 411 BT"))
            eq(-1L,Sidebar.amount(Sidebar.clean(s)));
        eq(ServerToggles.State.OFF,ServerToggles.sidebarState("Aus"));
        eq(ServerToggles.State.ON,ServerToggles.sidebarState("An (5)"));
        eq(ServerToggles.State.UNKNOWN,ServerToggles.sidebarState("?"));
        var m=new McMmo();
        m.configure(cfg,0);
        m.sidebar("Powerlevel","1317");
        m.sidebar("Akrobatik","24, 1,5k/1,5k");
        eq(1317,m.levels.get(McMmo.POWER));
        eq(24,m.levels.get("Akrobatik"));
        eq(null,m.progress.get("Akrobatik"));
        m.sidebar("Akrobatik","24, 750/1,5k");
        eq(0.5,m.progress.get("Akrobatik"));
        m.sidebar("Akrobatik","24, 926/1500");
        m.sidebar("Akrobatik","24, 1k/1,5k");
        eq(926/1500.0,m.progress.get("Akrobatik"));
        eq(true,m.gained.isEmpty());
        var homes=new HomeReader();
        homes.start(0);
        homes.message("Wohnorte: main, trialchamber, wald, Bett",List.of(),100);
        eq(List.of("main","trialchamber","wald","bed"),homes.finish(600));
        var sync=new JoinSync();
        sync.start(cfg,0);
        eq("",sync.query(1100,true,false));
        eq("homes",sync.query(1200,true,false));
        sync.sent("homes",1200);
        eq(false,sync.ready(2100));
        eq("",sync.query(2400,true,false));
        eq("",sync.query(5400,true,false));
        sync.received(JoinSync.Step.FLIGHT);
        eq("",sync.query(8600,true,true));
        eq("warps",sync.query(8700,true,false));
        sync.sent("warps",8700);
        eq("bal",sync.query(12000,true,false));
        sync.received(JoinSync.Step.BALANCE);
        eq("",sync.query(12300,true,false));
        sync.reset();
        eq("",sync.query(15000,true,false));
        cfg.autoHomes=cfg.autoPages=false;
        sync.start(cfg,0);
        eq("",sync.query(40000,false,false));
        eq("",sync.query(42000,true,false));
        eq("",sync.query(46000,true,false));
        sync.received(JoinSync.Step.BALANCE);
        eq(FlightBalance.COMMAND,sync.query(56000,true,false));
        sync.sent(FlightBalance.COMMAND,56000);
        eq("",sync.query(58000,true,false));
        cfg.joinSync=false;
        sync.start(cfg,0);
        eq("",sync.query(14000,true,false));
    }
    private static void suiteChecks() throws Exception {
        sidebarChecks();
        Settings cfg=new Settings();
        var d=cfg.suite;
        eq(1250,ToolMenu.volume("250 × 5"));
        eq(120,ToolMenu.volume("4x5x6"));
        eq(0,ToolMenu.volume("0"));
        eq(0,ToolMenu.volume("9999999*9999999"));
        var weights=new LinkedHashMap<String,Integer>();
        weights.put("Kies",5900);
        weights.put("Stein",2000);
        weights.put("Andesit",MixPlan.AUTO);
        weights.put("Bruchstein",MixPlan.AUTO);
        for(int i=1;i<1000;i++){
            var items=SuiteData.calculate(weights,i,Map.of("Stein",1000));
            eq(i,items.stream().mapToInt(SuiteData.Material::need).sum());
            eq(0,items.get(1).missing());
            eq(true,Math.abs(items.get(2).need()-items.get(3).need())<=1);
        }
        eq(0,SuiteData.calculate(Map.of(),100,Map.of()).size());
        eq(123456L,SuiteData.cents("1.234,56"));
        eq(123456L,SuiteData.cents("1,234.56"));
        eq(-1L,SuiteData.cents("-12"));
        eq(100000L,SuiteData.cents("1.000"));
        long time=System.currentTimeMillis();
        eq(true,d.parse("Dein Kontostand beträgt 1.234,56 BT.",time,false));
        eq(123456L,d.balance);
        eq(false,d.parse("Guthaben: 1.234,56 BT",time,false));
        eq(true,d.parse("Kontostand: 1.334,56 BT",time,false));
        eq(true,d.parse("Balance: 1300 BT",time,false));
        eq(2,d.ledger.size());
        eq(10000L,d.total(java.time.LocalDate.now(),true));
        eq(-3456L,d.total(java.time.LocalDate.now(),false));
        eq(false,d.parse("Alex: Guthaben: 14 BT",time,false));
        eq(true,d.parse("Du bist nun Level 7 in Miner.",time,false));
        eq(7,d.jobs.get("Miner"));
        eq(false,d.parse("Server: 7/8",time,false));
        eq(true,d.parse("Froschfabrik: 42/64",time,true));
        eq(false,d.parse("Froschfabrik: 42/64",time,true));
        eq(42,d.quests.get("Froschfabrik").done());
        d.finish("Froschfabrik",time);
        eq(time+86400000L,d.quests.get("Froschfabrik").ready());
        eq(false,d.progress("Test",15,3));
        var vote=Suite.VOTE.matcher("[Vote] Danke an Player für den Vote auf minecraft-server.eu!");
        eq(true,vote.matches());
        var today=java.time.LocalDate.now();
        d.markVote("Test",vote.group(1),vote.group(2),today);
        eq(0,d.votes.size());
        d.markVote("Player",vote.group(1),vote.group(2),today);
        eq(Set.of("minecraft-server.eu"),d.votes);
        d.day(today.plusDays(1));eq(0,d.votes.size());
        d.ads=d.afk=true;
        eq(true,d.hidden("[Werbung] Beispiel"));
        eq(true,d.hidden("* Alex ist wieder da."));
        eq(false,d.hidden("Alex: [Werbung] Beispiel"));
        cfg.homes.addAll(List.of("bed","Mine"));
        d.favorites.add(SuiteData.favorite(Settings.Kind.HOMES,"mine"));
        eq(List.of("Mine","bed"),cfg.ordered(Settings.Kind.HOMES));
        eq("Homes · Mine",Suite.commands(cfg).get("home Mine"));
        eq(true,Suite.commands(cfg).containsKey("mb Toggle"));
        eq(0,Dashboard.snap(3,60,320,List.of(),true));
        eq(260,Dashboard.snap(258,60,320,List.of(),true));
        eq(133,Dashboard.snap(135,60,320,List.of(new Ui.Box(100,20,30,30)),true));
        cfg.mcScale=140;cfg.mcOpacity=45;
        var pos=new McMmoHud.Position(0.13,0.5);
        cfg.mcPosition=pos;
        d.switchProfile(cfg,3);
        eq(false,d.tile("mcMMO").visible());
        eq(true,d.tile("Finanzen").visible());
        d.put("Finanzen",new SuiteData.Tile(true,90,35,pos));
        d.switchProfile(cfg,0);
        eq(pos,cfg.mcPosition);eq(140,cfg.mcScale);eq(45,cfg.mcOpacity);
        eq(false,d.tile("Finanzen").visible());
        d.stores.put("overworld · 1 2 3",new SuiteData.Store(time,Map.of("minecraft:gravel",17)));
        d.shopping.put("Weg",Map.of("minecraft:stone",55));
        d.keys.put(23,"mb Toggle");
        var tmp=Files.createTempDirectory("kryns-v2");
        Path file=tmp.resolve("upgrade.json");
        try {
            cfg.save(file);
            var saved=Settings.load(file);
            eq(cfg.suite.layouts,saved.suite.layouts);
            eq(cfg.suite.keys,saved.suite.keys);
            eq(cfg.suite.ledger,saved.suite.ledger);
            eq(cfg.suite.shopping,saved.suite.shopping);
            eq(cfg.suite.stores,saved.suite.stores);
            eq(cfg.suite.quests,saved.suite.quests);
            saved.suite.switchProfile(saved,3);
            eq(90,saved.suite.tile("Finanzen").zoom());
            Files.writeString(file,"{\"homes\":[\"bed\"],\"mcScale\":115,\"mcOpacity\":70}");
            var old=Settings.load(file);
            eq(115,old.mcScale);eq(70,old.mcOpacity);eq("bed",old.homes.getFirst());
            eq(true,old.suite.tile("mcMMO").visible());
        } finally {Files.deleteIfExists(file);Files.deleteIfExists(tmp);}
    }

    private static void readoutChecks(){
        var cfg=new Settings();
        eq(Theme.CONTRAST,cfg.theme);
        eq(Settings.SkillOrder.HIGH,cfg.mcOrder);
        var progress=new JoinSync();
        progress.start(cfg,100);
        eq(0,progress.progress(100).percent());
        progress.received(JoinSync.Step.HOMES);
        progress.received(JoinSync.Step.HOMES);
        eq(1,progress.progress(200).done());
        for(var step:JoinSync.Step.values())progress.received(step);
        progress.query(500,true,false);
        eq(100,progress.progress(500).percent());
        eq(null,progress.progress(2500));
        var quiet=new QuietReplies();
        Map.of("fly","[Fly] Dein Flugmodus wurde aktiviert.",
            "invfilter toggle","[InvFilter] Der Inventarfilter ist nun eingeschalten (Filterslot 1, Filter %Bergbaudrops%).",
            "invmag toggle","[InvMagnet] Die Funktion (Bauwelt) ist nun aktiviert (Radius 5).",
            "autotool","[AutoTool] Die automatische Werkzeugauswahl wurde deaktiviert.",
            "mb toggle","[MultiBreak] Die Funktion ist nun aktiviert (2x2x2).",
            "back","[Back] Du kehrst zur vorherigen Position zurück.",
            "home bed","Teleportiere zu bed.",
            "pv","✓ Tresor geöffnet: #2.").forEach((cmd,line)->{
                quiet.reset();
                eq(false,quiet.confirmation(line,100));
                quiet.request(cmd,true,110);
                eq(true,quiet.confirmation(line,200));
                eq(false,quiet.confirmation(line+"\nWichtiger Hinweis",200));
                eq(false,quiet.confirmation("[Fly] Du hast 5m an Flugzeit erhalten.",200));
                eq(false,quiet.confirmation("Dazu fehlt dir die Berechtigung!",200));
                quiet.request(cmd,false,220);
                eq(false,quiet.confirmation(line,230));
                quiet.request(cmd,true,300);
                eq(false,quiet.confirmation(line,5500));
            });
        var f=new FlightBalance();
        eq(true,f.message("    [Fly]   \nFlugzeit von Alex:\n> Stunden: 1","Alex",100));
        eq(false,f.message("Server startet neu!","Alex",110));
        eq(true,f.message("> Minuten: 38\n> Sekunden: 32\n[Fly]","Alex",130));
        eq("1:38:32",f.value(130));
        var w=new WarpReader();
        w.request("warps",100);
        eq(true,w.message(header(2,1,1),120));
        eq(false,w.message("Server startet neu!",130));
        eq(true,w.message("shops, city",140));
        eq(List.of("shops","city"),w.finish(600));
        var home=new HomeReader();
        home.start(100);
        eq(true,home.message("Wohnorte: main, Bett",List.of(),200));
        eq(false,home.message("Wichtiger Hinweis!",List.of(),220));
        eq(List.of("main","bed"),home.finish(650));
        var m=new McMmo();
        m.configure(cfg,100);
        eq(true,m.message("Holzfällen erhöht auf 96.","",150));
        eq(true,m.message("Bergbau erhöht auf 192.","",200));
        eq("Bergbau",m.ordered(cfg.mcOrder).getFirst());
        eq(false,m.message("Alex: Bergbau erhöht auf 999.","",220));
        eq(true,m.message("Du hebst deine Axt. (Baumfäller ist für 152s pausiert)","diamond_axe",250));
        eq(1,m.timers.size());
        m.requested(McMmo.STATS,300,true);
        eq(true,m.message("Speerkampf: 0 XP(0/1,020)","",310));
        eq(0,m.levels.get("Speere"));
        var journal=new QuestJournal();
        journal.join(0);
        journal.tick(cfg.suite,2100,true,()->{});
        eq(true,journal.emptyReply(cfg.suite,"[Quests] Du hast keine aktiven Quests.",2300));
        eq(false,journal.emptyReply(cfg.suite,"Keine Quests.",2400));
    }

    private static void chatFeatures() throws Exception {
        String word="x".repeat(256);
        eq(List.of(word),ChatDelivery.split(word));
        eq(List.of(word,"a"),ChatDelivery.split(word+" a"));
        eq(List.of(word,"b"),ChatDelivery.split(word+"b"));
        String first="Hallo "+"w".repeat(243);
        eq(List.of(first,"nächstes Wort"),ChatDelivery.split(first+" nächstes Wort"));
        String almost="ü".repeat(255);
        eq(List.of(almost,"😀z"),ChatDelivery.split(almost+"😀z"));
        eq(8,ChatDelivery.split(word.repeat(8)).size());
        eq(List.of("Zwischen zwei Wörtern"),ChatDelivery.split("  Zwischen  zwei\nWörtern "));
        eq(List.of(),ChatDelivery.split(" /msg Alex "+word));
        eq(true,ChatDelivery.longCommand(" /msg Alex "+word));
        eq(false,ChatDelivery.longCommand(word+"a"));
        eq(true,ChatSearch.matches("Krynlis: Schöne Grüße","SCHÖNE"));
        eq(false,ChatSearch.matches("Weg","Stein"));
        var dir=Files.createTempDirectory("kryn-chat");
        var log=dir.resolve("chat.json");
        try {
            var sample=new ChatArchive.Entry("Ein Test 💬","20:09:19",net.minecraft.client.multiplayer.chat.GuiMessageSource.PLAYER);
            eq(List.of(),ChatArchive.read(log));
            ChatArchive.write(log,Collections.nCopies(1100,sample));
            eq(1024,ChatArchive.read(log).size());
            eq(sample,ChatArchive.read(log).getFirst());
            eq(java.time.LocalTime.of(20,9,19),ChatArchive.read(log).getFirst().timestamp());
            ChatArchive.write(log,List.of());
            eq(List.of(),ChatArchive.read(log));
        } finally {Files.deleteIfExists(log);Files.deleteIfExists(dir);}
        var timer=new EffectPanel.Clock();
        timer.update(1200,0);
        eq(1.0,timer.remaining(1200));
        timer.update(600,0);
        eq(0.5,timer.remaining(600));
        eq(0.0,timer.remaining(0));
        timer.update(800,0);
        eq(1.0,timer.remaining(800));
        timer.update(300,1);
        eq(1.0,timer.remaining(300));
        eq("∞",EffectPanel.duration(-1,20));
        eq(41,EffectPanel.bottom(800,450,4));
        eq(75,EffectPanel.bottom(800,450,5));
        eq("1:00",EffectPanel.duration(1200,20));
        eq("0:01",EffectPanel.duration(1,20));
        eq("1:00:01",EffectPanel.duration(72001,20));
        eq("1629 Items  ·  26/27 Plätze",ShulkerPreview.summary(26,1629));
        eq("1 Item  ·  1/27 Plätze",ShulkerPreview.summary(1,1));
    }

    public static void main(String[] args) throws Exception {
        if(Arrays.equals(args,new String[]{"chatfeatures"})){
            chatFeatures();
            chatHistory();
            System.out.println("Chat, Effekte und Shulker OK: "+checked);
            return;
        }
        if(Arrays.equals(args,new String[]{"timestamps"})){
            chatPreferences();
            chatTimestamps();
            chatHistory();
            System.out.println("Chat timestamps + history OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"progress"})){
            progressAnimation();
            mcMmoBars();
            System.out.println("Progress animation + cooldowns + pixel heights OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"bossbars"})){
            liveSkills();
            mcMmoPosition();
            mcMmoScaling();
            mcMmoExperience();
            System.out.println("mcMMO boss bars + XP OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"jobs"})){
            jobsHud();
            sidebarChecks();
            System.out.println("Jobs + Uhr + Sidebar OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"tour"})){
            tour();
            System.out.println("Tour OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"weather"})){
            weather();
            System.out.println("Weather OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"shortcuts"})){
            shortcuts();
            System.out.println("Petshop + inventory layout OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"phoenix"})){
            var file=java.nio.file.Files.createTempFile("phoenix-profile",".json");
            try {
                var defaults=new Settings().suite;
                eq(true,defaults.askPhoenix());
                eq(false,defaults.phoenix);
                java.nio.file.Files.writeString(file,"{\"suite\":{\"phoenix\":false}}");
                var cfg=Settings.load(file);
                eq(true,cfg.suite.askPhoenix());
                eq(false,cfg.suite.phoenix);
                cfg.suite.sharePhoenix(false);
                cfg.save(file);
                eq(false,Settings.load(file).suite.askPhoenix());
                cfg.suite.sharePhoenix(true);
                eq(true,cfg.copy().suite.phoenix);
                eq(false,cfg.suite.askPhoenix());
                cfg.suite.sharePhoenix(false);
                cfg.save(file);
                eq(false,Settings.load(file).suite.askPhoenix());
                eq(false,Settings.load(file).suite.phoenix);
                java.nio.file.Files.writeString(file,"{\"suite\":{\"phoenix\":true}}");
                var joined=Settings.load(file).suite;
                eq(false,joined.askPhoenix());
                eq(true,joined.phoenix);
                var art=Ui.class.getResource("/assets/inventarmakros/textures/gui/icephoenix.png");
                var logo=javax.imageio.ImageIO.read(Objects.requireNonNull(art));
                int blue=0;
                for(int y=0;y<logo.getHeight();y++)for(int x=0;x<logo.getWidth();x++){
                    int c=logo.getRGB(x,y);
                    if((c>>>24)>128 && (c&255)>(c>>16&255)+40)blue++;
                }
                eq(true,blue>100);
            } finally {java.nio.file.Files.deleteIfExists(file);}
            var motion=new UiMotion();
            var b=new Ui.Box(1,2,30,12);
            motion.begin(100,1,true);
            eq(0f,motion.sample(UiMotion.Kind.BUTTON,b,1));
            progressAnimation();
            motion.begin(157,1,true);
            float hover=motion.sample(UiMotion.Kind.BUTTON,b,1);
            eq(true,hover>0 && hover<1);
            eq(hover,motion.sample(UiMotion.Kind.BUTTON,b,0));
            motion.begin(310,1,true);
            eq(0f,motion.sample(UiMotion.Kind.BUTTON,b,0));
            motion.begin(311,1,false);
            eq(1f,motion.sample(UiMotion.Kind.BUTTON,b,1));
            shortcuts();
            System.out.println("Phoenix + UI transitions + Pet layout OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"chat"})){
            var cfg=new Settings();
            eq(false,cfg.suite.reworkChat);
            cfg.suite.reworkChat=true;
            eq(true,cfg.copy().suite.reworkChat);
            eq(false,cfg.copy().suite.phoenix);
            var style=Style.EMPTY.withInsertion("/home ");
            var interactive=RichLine.read(net.minecraft.util.FormattedCharSequence.forward("Home",style),true);
            var face=new java.awt.Font("SansSerif",java.awt.Font.PLAIN,12);
            eq(style,interactive.styleAt(face,16,150,6));
            eq(true,interactive.styleAt(face,16,150,145)==null);
            chatHistory();
            chatScale();
            typography();
            shortcuts();
            System.out.println("Chat + Pet shortcuts OK");
            return;
        }
        if(Arrays.equals(args,new String[]{"quests"})){
            questChecks();
            var sync=new JoinSync();
            sync.start(new Settings(),0);
            for(var step:JoinSync.Step.values())if(step!=JoinSync.Step.QUESTS)sync.received(step);
            eq("Quests bei Bewegung",sync.progress(3000).label());
            sync.sent(QuestJournal.COMMAND,3100);
            eq("Lade · Quests",sync.progress(3200).label());
            System.out.println("Quest checks OK: "+checked);
            return;
        }
        readoutChecks();
        if(Arrays.equals(args,new String[]{"readouts"})){
            System.out.println("Readout checks OK: "+checked);
            return;
        }
        suiteChecks();
        updateChecks();
        mcMmo();
        progressAnimation();
        mcMmoBars();
        mcMmoScaling();
        mcMmoPosition();
        liveSkills();
        mcMmoExperience();
        minecraftInventory();
        mixSearch();
        mixSliders();
        mixes();
        cornerMasks();
        eq("Baumix · Wege",Ui.switchLabel("Baumix","Wege"));
        eq("Baumix · Mauern",Ui.switchLabel("Baumix","Mauern"));
        eq("Baumix",Ui.switchLabel("Baumix",""));
        eq("Magnet",Ui.switchLabel("Magnet","   "));
        enderCursor();
        buildingMix();
        serverToggles();
        radiusMenu();
        appearances();
        typography();
        chatScale();
        iconMasks();
        shortcuts();
        chatPreferences();
        chatTimestamps();
        chatFeatures();
        chatHistory();
        var left=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
        var right=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0));
        var middle=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_MIDDLE,0));
        eq(true,MacroInput.left(left));
        eq(false,MacroInput.right(left));
        eq(false,MacroInput.left(right));
        eq(true,MacroInput.right(right));
        eq(false,MacroInput.right(middle));
        eq(false,MacroInput.left(middle));
        eq(true,MacroInput.middle(middle));
        eq(false,MacroInput.middle(left));
        eq(false,MacroInput.middle(right));
        eq(false,MacroInput.left(new MouseButtonEvent(10,10,new MouseButtonInfo(0,0))));
        eq(false,FontCache.valid(new byte[87996]));
        eq(50,Settings.slider(-1));
        eq(100,Settings.slider(0.5));
        eq(150,Settings.slider(2));
        eq(true,Rules.server("BlocksTal.de"));
        eq(true,Rules.server("BLOCKSTAL.DE.:25565"));
        for (String bad:List.of("x.BlocksTal.de","example.org","blockstal.de:25566","blockstal.de.net","127.0.0.1","","blockstal.de@host"))
            eq(false,Rules.server(bad));
        eq(false,Rules.server(null));
        for (int i=1;i<=9;i++) eq("invfilter Select-Slot "+i,Rules.command("filter",Integer.toString(i)));
        rejects(() -> Rules.command("filter","10"));
        rejects(() -> Rules.command("warp","farm\nspawn"));
        rejects(() -> Rules.command("home","one two"));
        rejects(() -> Rules.command("other","spawn"));
        for (String cmd:List.of("home","sethome","delhome")) eq(cmd+" Berg",Rules.command(cmd,"Berg"));
        warps();
        homes();
        Settings s=new Settings();
        eq("Bett",Rules.homeLabel("bed","de_de"));
        eq("Bett",Rules.homeLabel("BED","de_ch"));
        eq("Bett",Rules.homeLabel("Bed","de_at"));
        eq("Bed",Rules.homeLabel("bed","en_us"));
        eq("Bed",Rules.homeLabel("bed","en_gb"));
        eq("Bedrock",Rules.homeLabel("bedrock","de_de"));
        eq("Äpfel",Rules.homeLabel("äpfel","de_de"));
        eq("MeinHaus",Rules.homeLabel("meinHaus","en_us"));
        eq("2_Lager",Rules.capitalized("2_lager"));
        eq("Bed",s.display(false,"bed"));
        eq("Bahnhof",s.display(false,"bahnhof"));
        s.rename(false,"stadt","mein Platz");
        eq("Mein Platz",s.display(false,"stadt"));
        s.rename(true,"1","mein Filter");
        eq("mein Filter",s.display(true,"1"));
        eq("home bed",Rules.command("home","bed"));
        eq("delhome bed",Rules.command("delhome","bed"));
        eq("warp stadt",Rules.command("warp","stadt"));
        Settings sorted=new Settings();
        var homesKind=Settings.Kind.HOMES;
        var warpsKind=Settings.Kind.WARPS;
        var slotsKind=Settings.Kind.FILTERS;
        sorted.homes=List.of("A","B","C");
        sorted.warps=List.of("markt","zoo");
        sorted.rename(true,"9","Erze");
        sorted.rename(false,"zoo","Tiere");
        eq(true,sorted.move(homesKind,"C",0));
        eq(true,sorted.move(warpsKind,"markt",1));
        eq(true,sorted.move(slotsKind,"9",0));
        sorted=sorted.copy();
        eq(List.of("C","A","B"),sorted.ordered(homesKind));
        eq(List.of("A","B","C"),sorted.homes);
        eq(List.of("zoo","markt"),sorted.ordered(warpsKind));
        eq("invfilter Select-Slot 9",Rules.command("filter",sorted.ordered(slotsKind).getFirst()));
        eq("warp zoo",Rules.command("warp",sorted.ordered(warpsKind).getFirst()));
        sorted.homes=List.of("D","B","c");
        eq(List.of("c","B","D"),sorted.ordered(homesKind));
        eq(false,sorted.move(homesKind,"A",0));
        eq(false,sorted.move(homesKind,"B",-1));
        eq(false,sorted.move(slotsKind,"9",9));
        sorted.reset(homesKind);
        eq(sorted.homes,sorted.ordered(homesKind));
        eq(true,sorted.custom(warpsKind));
        eq(true,sorted.custom(slotsKind));
        sorted.reset(slotsKind);
        eq("1",sorted.ordered(slotsKind).getFirst());
        eq("Erze",sorted.display(true,"9"));
        eq("zoo",sorted.ordered(warpsKind).getFirst());
        sorted.reset(warpsKind);
        eq("markt",sorted.ordered(warpsKind).getFirst());
        eq("Tiere",sorted.display(false,"zoo"));
        eq(MacroFonts.Face.REGULAR,s.face);
        eq(0x80232E37,s.panelColor());
        eq(Set.copyOf(InventoryKind.ALL),s.inventories);
        eq(true,s.hideHud);
        eq(InventoryKind.CHEST,InventoryKind.storage(3,"chest","container.chest"));
        eq(InventoryKind.DOUBLE_CHEST,InventoryKind.storage(6,"","container.chestDouble"));
        eq(InventoryKind.BARREL,InventoryKind.storage(3,"barrel",""));
        eq(InventoryKind.BARREL,InventoryKind.storage(3,"","container.barrel"));
        eq(InventoryKind.TRAPPED,InventoryKind.storage(3,"trapped_chest","container.chest"));
        eq(InventoryKind.DOUBLE_TRAPPED,InventoryKind.storage(6,"trapped_chest","container.chestDouble"));
        for (String wax:List.of("","waxed_")) for (String state:List.of("","exposed_","weathered_","oxidized_")) {
            String id=wax+state+"copper_chest";
            eq(InventoryKind.COPPER,InventoryKind.storage(3,id,"container.chest"));
            eq(InventoryKind.DOUBLE_COPPER,InventoryKind.storage(6,id,"container.chestDouble"));
        }
        eq(InventoryKind.ENDER,InventoryKind.storage(3,"ender_chest",""));
        eq(InventoryKind.CHEST_BOAT,InventoryKind.storage(3,"oak_chest_boat",""));
        eq(InventoryKind.CHEST_RAFT,InventoryKind.storage(3,"bamboo_chest_raft",""));
        eq(InventoryKind.CHEST_CART,InventoryKind.storage(3,"chest_minecart",""));
        eq(InventoryKind.ENDER,InventoryKind.storage(6,"/ec",""));
        eq(InventoryKind.BACKPACK,InventoryKind.storage(4,"/pv",""));
        eq(InventoryKind.QUESTS,InventoryKind.storage(6,"/quests",""));
        eq(InventoryKind.ROW_5,InventoryKind.storage(5,"barrel",""));
        for (int n=1;n<=6;n++) eq(InventoryKind.valueOf("ROW_"+n),InventoryKind.storage(n,"",""));
        for (String id:List.of("horse","donkey","mule","llama","trader_llama","skeleton_horse","zombie_horse",
                "camel","camel_husk","nautilus","zombie_nautilus"))
            eq(InventoryKind.valueOf(id.toUpperCase(Locale.ROOT)),InventoryKind.mount(id));
        for (int i=0;i<=16;i++) eq(20+5*i,Settings.opacitySlider(i/16.0));
        eq(20,Settings.opacitySlider(-1));
        eq(100,Settings.opacitySlider(2));
        eq("6",Rules.selectedSlot("invfilter Select-Slot 6"));
        eq("9",Rules.selectedSlot("INVFILTER   select-slot  9"));
        for (String invalid:List.of("invfilter toggle","invfilter Select-Slot 0","invfilter Select-Slot 10","warp 1"))
            eq(null,Rules.selectedSlot(invalid));
        eq(83,OverlayLayout.metrics(462).top());
        eq(4,OverlayLayout.of(640,176).controls(640,324,s).filterRows());
        eq(1,OverlayLayout.of(640,176).controls(640,240,s).filterRows());
        eq(1,OverlayLayout.of(422,176).controls(422,240,s).filterRows());
        eq(true,OverlayLayout.of(576,176).grouped());
        eq(false,OverlayLayout.of(576,276).grouped());
        eq(232,OverlayLayout.of(644,176).chatWidth());
        for (int width:new int[]{422,442,491,574,576,598,624,640,854}) {
            OverlayLayout layout=OverlayLayout.of(width,176);
            int margin=(width-176)/2;
            eq(true,layout.rightWidth()<=margin-2);
            eq(true,layout.chatWidth()<=margin-2);
            var columns=layout.controls(width,324,s);
            eq(layout.travelWidth(),columns.homes().w()+columns.warps().w());
            eq(columns.warps().x(),columns.homes().x()+columns.homes().w());
            eq(width,columns.warps().x()+columns.warps().w());
            if (layout.grouped()) eq(width,layout.toolsX()+layout.rightWidth());
        }
        int rows=s.travelRows(373);
        eq(18,rows);
        eq(14,s.travelRows(324));
        s.scale=75;
        var full=OverlayLayout.of(854,176).controls(854,462,s);
        eq(238,full.rail().w());
        eq(9,full.filterRows());
        eq(30,s.travelRows(462));
        eq(new Ui.Box(0,280,232,182),OverlayLayout.Chat.of(232,462,0,s.chatScale,s.chatLines).panel());
        s.scale=50;
        eq(2*rows,s.travelRows(373));
        eq(9,OverlayLayout.of(640,176).controls(640,324,s).filterRows());
        s.face=MacroFonts.Face.ARCHIVO;
        s.warps.add("Farm");
        s.rename(false,"Farm","Meine Felder");
        s.rename(true,"9","Erze");
        Path tmp=Files.createTempDirectory("inventarmakros-test");
        Path file=tmp.resolve("settings.json");
        try {
            Files.writeString(file,"""
                {"warps":["Spawn","markt","FARM","Nether","endfarm"],
                 "homes":["Spawn","Farm","Nether"],"warpNames":{"farm":"Felder","markt":"Farm"},
                 "order":{"WARPS":["farm","endfarm","nether","markt","spawn"]}}
                """);
            Settings migrated=Settings.load(file);
            eq(Theme.CONTRAST,migrated.theme);
            migrated.theme=Theme.GRAY;
            eq(List.of("markt","endfarm"),migrated.listed(warpsKind));
            eq(List.of("endfarm","markt"),migrated.ordered(warpsKind));
            eq(List.of("Spawn","Farm","Nether"),migrated.ordered(homesKind));
            eq("Farm",migrated.display(false,"markt"));
            eq(false,migrated.move(warpsKind,"FARM",0));
            eq(true,migrated.move(warpsKind,"markt",0));
            eq(false,migrated.custom(warpsKind));
            migrated.save(file);
            eq(Theme.GRAY,Settings.load(file).theme);
            eq(List.of("markt","endfarm"),Settings.load(file).ordered(warpsKind));
            eq(5,Settings.load(file).warps.size());
            migrated.warps=List.of("spawn","farm","nether");
            eq(List.of(),migrated.ordered(warpsKind));
            Files.writeString(file,"{\"chatScale\":1000,\"chatLines\":999}");
            eq(150,Settings.load(file).chatScale);
            eq(50,Settings.load(file).chatLines);
            Files.writeString(file,"{\"chatScale\":-20,\"chatLines\":-1}");
            eq(50,Settings.load(file).chatScale);
            eq(1,Settings.load(file).chatLines);
            Files.writeString(file,"{\"scale\":85,\"face\":\"PACK\"}");
            Settings old=Settings.load(file);
            eq(100,old.chatScale);
            eq(70,old.mcScale);
            eq(50,old.mcOpacity);
            eq(new McMmoHud.Position(1,0),old.mcPosition);
            eq(true,old.mcXp);
            eq(Settings.SkillOrder.HIGH,old.mcOrder);
            eq(Map.of(),old.skillProgress);
            old.mcXp=false;
            old.mcOrder=Settings.SkillOrder.ZA;
            old.skillLevels.put("Angeln",55);
            old.skillProgress.put("Angeln",0.75);
            old.mcPosition=new McMmoHud.Position(0.35,0.75);
            eq(old.mcPosition,old.copy().mcPosition);
            Files.writeString(file,"{\"mcScale\":-20,\"mcOpacity\":145}");
            eq(50,Settings.load(file).mcScale);
            eq(100,Settings.load(file).mcOpacity);
            Files.writeString(file,"{\"mcScale\":200,\"mcOpacity\":-10}");
            eq(150,Settings.load(file).mcScale);
            eq(20,Settings.load(file).mcOpacity);
            old.mcScale=115;
            old.mcOpacity=35;
            eq(115,old.copy().mcScale);
            eq(35,old.copy().mcOpacity);
            eq(11,old.chatLines);
            old.chatLines=17;
            old.chatScale=135;
            eq(135,old.copy().chatScale);
            eq(17,old.copy().chatLines);
            eq(MacroFonts.Face.REGULAR,old.face);
            eq(50,old.opacity);
            eq(-1,old.mixSlot);
            eq(Map.of(),old.mixes.current());
            old.mixSlot=7;
            old.mixes.create("Wege",Map.of("minecraft:gravel",5900,"minecraft:stone",MixPlan.AUTO));
            eq(Set.copyOf(InventoryKind.ALL),old.inventories);
            eq(true,old.hideHud);
            old.inventories.clear();
            old.opacity=80;
            old.hideHud=false;
            old.save(file);
            eq(7,Settings.load(file).mixSlot);
            eq(old.mixes.current(),Settings.load(file).mixes.current());
            eq(80,Settings.load(file).opacity);
            eq(115,Settings.load(file).mcScale);
            eq(35,Settings.load(file).mcOpacity);
            eq(old.mcPosition,Settings.load(file).mcPosition);
            eq(false,Settings.load(file).mcXp);
            eq(Settings.SkillOrder.ZA,Settings.load(file).mcOrder);
            eq(0.75,Settings.load(file).skillProgress.get("Angeln"));
            eq(135,Settings.load(file).chatScale);
            eq(17,Settings.load(file).chatLines);
            eq(85,Settings.load(file).scale);
            eq(false,Settings.load(file).hideHud);
            eq(Set.of(),Settings.load(file).inventories);
            for (InventoryKind selected:InventoryKind.ALL) {
                old.inventories.clear();
                old.inventories.add(selected);
                eq(Set.of(selected),old.copy().inventories);
            }
            old.inventories.addAll(InventoryKind.ALL);
            old.save(file);
            eq(new HashSet<>(InventoryKind.ALL),Settings.load(file).inventories);
            eq(85,old.scale);
            old.opacity=20;
            eq(0x33232E37,old.panelColor());
            old.opacity=100;
            eq(0xFF232E37,old.panelColor());
            s.opacity=65;
            s.move(slotsKind,"5",0);
            s.save(file);
            Settings restored=Settings.load(file);
            eq("5",restored.ordered(slotsKind).getFirst());
            eq(65,restored.opacity);
            eq(50,restored.scale);
            eq(MacroFonts.Face.ARCHIVO,restored.face);
            eq("Meine Felder",restored.display(false,"farm"));
            eq("warp Farm",Rules.command("warp",restored.warps.getFirst()));
            eq("Erze",restored.display(true,"9"));
            eq("invfilter Select-Slot 9",Rules.command("filter","9"));
            Settings copy=restored.copy();
            copy.rename(true,"9","");
            eq("Slot 9",copy.display(true,"9"));
            eq("Erze",restored.display(true,"9"));
            copy.warps.clear();
            copy.save(file);
            eq("Meine Felder",Settings.load(file).display(false,"Farm"));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(tmp);
        }
        System.out.println("OK - "+checked+" checks");
    }
}
