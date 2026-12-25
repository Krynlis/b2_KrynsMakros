package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import java.nio.file.*;
import java.util.*;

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
        eq(List.of((page1+", "+page2).split(", ")),w.finish(1800));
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

    public static void main(String[] args) throws Exception {
        var left=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
        var right=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT,0));
        var middle=new MouseButtonEvent(10,10,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_MIDDLE,0));
        eq(true,MacroInput.left(left));
        eq(false,MacroInput.right(left));
        eq(false,MacroInput.left(right));
        eq(true,MacroInput.right(right));
        eq(false,MacroInput.right(middle));
        eq(false,MacroInput.left(middle));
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
        int rows=s.travelRows(326);
        eq(24,rows);
        s.scale=50;
        eq(2*rows,s.travelRows(326));
        eq(9,s.filterRows());
        s.face=MacroFonts.Face.ARCHIVO;
        s.warps.add("Farm");
        s.rename(false,"Farm","Meine Felder");
        s.rename(true,"9","Erze");
        Path tmp=Files.createTempDirectory("inventarmakros-test");
        Path file=tmp.resolve("settings.json");
        try {
            s.save(file);
            Settings restored=Settings.load(file);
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
