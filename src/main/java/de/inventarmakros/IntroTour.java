package de.inventarmakros;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.KeyEvent;
import static de.inventarmakros.Ui.*;

/** A read-only tour. Only navigation buttons are interactive while it is open. */
final class IntroTour extends OverlayDialog {
    record Step(Box target,String title,String first,String second) {}
    record Layout(Box card,Box back,Box next,Box exit,int dx,int dy) {}
    private static final int HEIGHT=100, PAD=5, DISTANCE=20;
    private final List<Step> steps;
    private final int width,height;
    private int index;

    IntroTour(int width,int height,List<Step> steps){
        this.width=width;
        this.height=height;
        this.steps=List.copyOf(steps);
    }

    static List<Step> steps(Box hub,Box multi,OverlayLayout.Controls controls,OverlayLayout.Pets pets,
                            Box add,Box reload,Box chat){
        var pages=new ArrayList<Step>();
        pages.add(new Step(hub,"Willkommen bei Kryn´s Makros",
            "Hier findest du deine Werkzeuge und diese Tour.",
            "Rechtsklick auf Übersicht öffnet den HUD-Editor."));
        pages.add(new Step(multi,"MultiBreak",
            "Ein Klick schaltet MultiBreak um. Mit Rechtsklick",
            "stellst du die Fläche und den Filter ein."));
        pages.add(new Step(action(controls,ServerToggles.MAGNET),"Magnet",
            "Schalte den Magneten mit einem Klick um.",
            "Rechtsklick öffnet den Regler für den Radius."));
        pages.add(new Step(action(controls,ServerToggles.TOOL),"Autotool",
            "Hier aktivierst du die Werkzeugauswahl des Servers.",
            "Am Schalter erkennst du den zuletzt gemeldeten Stand."));
        pages.add(new Step(action(controls,ServerToggles.FILTER),"Inventarfilter",
            "Schalte den Filter ein und wähle unten einen Slot.",
            "Rechtsklick auf einen Slot ändert seinen Anzeigenamen."));
        pages.add(new Step(controls.mixSwitch(),"Baumix",
            "Rechtsklick öffnet deine Mischungen. Markiere einen",
            "Hotbar-Slot per Mittelklick und aktiviere Baumix."));
        pages.add(new Step(action(controls,ServerToggles.FLY),"Fliegen",
            "Hier schaltest du den Flugmodus um. Mit Flugzeit",
            "rufst du dein verbleibendes Guthaben ab."));
        pages.add(new Step(add,"Homes",
            "Mit dem Plus setzt du ein Home. Ein Klick auf einen",
            "Namen bringt dich hin. Rechtsklick öffnet die Optionen."));
        pages.add(new Step(reload,"Warps",
            "Der Pfeil lädt die Warps neu. Mit Rechtsklick kannst",
            "du sie umbenennen, mit Mittelklick verschieben."));
        pages.add(new Step(action(controls,"pv"),"Rucksack und Enderchest",
            "Öffne hier deinen Rucksack oder die Enderchest.",
            "Die Schaltflächen führen /pv und /ec aus."));
        pages.add(new Step(action(controls,"quests tagebuch"),"Angenommene Quests",
            "Ein Klick öffnet das Tagebuch. Im Quest-HUD siehst",
            "du deine Aufgaben und den Fortschritt je Ziel."));
        pages.add(new Step(action(controls,"wb"),"Werkstationen",
            "Hier öffnest du die Werkbank. Direkt darunter",
            "findest du Steinsäge und Schmiedetisch."));
        pages.add(new Step(pets.compactMenu()!=null?pets.compactMenu():pets.actions().getFirst().box(),
            "MyPet",pets.compactMenu()!=null?"Öffne das Pet-Menü für Shop, Lager und Skilltree.":"Hier öffnest du den Petshop. Darunter kannst du",
            pets.compactMenu()!=null?"Du kannst dort auch dein Pet rufen.":"dein Pet rufen, sein Lager und den Skilltree öffnen."));
        if(chat!=null)pages.add(new Step(chat,"Chat im Inventar",
            "Klicke ins Feld oder drücke Tab. Beim Schreiben",
            "ergänzt Tab Befehle. Mit ↑ und ↓ blätterst du zurück."));
        pages.add(new Step(controls.settings(),"Einstellungen",
            "Das Zahnrad öffnet die Einstellungen für Schrift,",
            "Animationen, Inventare, Phoenix und dein HUD."));
        pages.add(new Step(controls.links().themes(),"Themes",
            "Mit der Palette probierst du die 20 Farbthemen aus.",
            "Übernehmen speichert das ausgewählte Design."));
        pages.add(new Step(controls.links().donate(),"Danke fürs Ausprobieren!",
            "Gefällt dir die Mod? Hier kannst du mich unterstützen.",
            "Mit herzlichen Grüßen und viel Spaß – Krynlis"));
        return List.copyOf(pages);
    }

    private static Box action(OverlayLayout.Controls controls,String command){
        return controls.actions().stream().filter(a->a.command().equals(command))
            .findFirst().orElseThrow().box();
    }

    // Place the card on the side with room for it. Aim at the actual button even in split mode.
    static Layout place(Box b,int width,int height){
        int left=b.x(),right=width-b.x()-b.w(),above=b.y(),below=height-b.y()-b.h();
        int cx=b.x()+b.w()/2,cy=b.y()+b.h()/2;
        boolean horizontal=Math.max(left,right)>=235+DISTANCE+PAD || Math.max(above,below)<HEIGHT+DISTANCE+PAD;
        int w=Math.min(250,horizontal?Math.max(left,right)-DISTANCE-PAD:width-2*PAD);
        int dx=horizontal?(left>=right?1:-1):0,dy=horizontal?0:(above>=below?1:-1);
        int x=horizontal?(dx==1?left-DISTANCE-w:left+b.w()+DISTANCE):Math.clamp(cx-w/2,PAD,width-w-PAD);
        int y=horizontal?Math.clamp(cy-HEIGHT/2,PAD,height-HEIGHT-PAD)
            :(dy==1?above-DISTANCE-HEIGHT:above+b.h()+DISTANCE);
        Box card=new Box(x,y,w,HEIGHT);
        return new Layout(card,card.control(8,80,54),card.control(w-62,80,54),
            card.control((w-58)/2,80,58),dx,dy);
    }

    int index(){return index;}
    private Layout layout(){return place(steps.get(index).target(),width,height);}
    private boolean advance(){
        if(index==steps.size()-1)return true;
        index++;
        return false;
    }
    @Override boolean click(double x,double y){
        var l=layout();
        if(index<steps.size()-1&&l.exit().has(x,y))return true;
        if(l.next().has(x,y))return advance();
        if(l.back().has(x,y)&&index>0)index--;
        return false;
    }
    @Override boolean key(KeyEvent key){
        if(key.isEscape())return true;
        if(key.isRight()||key.isConfirmation())return advance();
        if(key.isLeft()&&index>0)index--;
        return false;
    }
    @Override void draw(Ui ui,int width,int height){
        var step=steps.get(index);
        var l=layout();
        var b=step.target();
        int x=b.x(),y=b.y(),r=x+b.w(),bottom=y+b.h();
        int shade=0xB005090F;
        ui.fill(new Box(0,0,width,y),shade);
        ui.fill(new Box(0,bottom,width,height-bottom),shade);
        ui.fill(new Box(0,y,x,b.h()),shade);
        ui.fill(new Box(r,y,width-r,b.h()),shade);
        ui.fill(new Box(x-1,y-1,b.w()+2,1),ACCENT);
        ui.fill(new Box(x-1,bottom,b.w()+2,1),ACCENT);
        ui.fill(new Box(x-1,y,1,b.h()),ACCENT);
        ui.fill(new Box(r,y,1,b.h()),ACCENT);
        int dx=l.dx(),dy=l.dy();
        int tipX=x+(dx==0?b.w()/2:dx>0?-4:b.w()+3);
        int tipY=y+(dy==0?b.h()/2:dy>0?-4:b.h()+3);
        for(int i=0;i<14;i++){
            int side=i<5?i:1;
            ui.fill(new Box(tipX-dx*i-Math.abs(dy)*side,tipY-dy*i-Math.abs(dx)*side,
                1+Math.abs(dy)*2*side,1+Math.abs(dx)*2*side),ACCENT);
        }
        var card=l.card();
        int w=card.w();
        ui.dialog(card,73);
        ui.fit(card.part(8,3,w-56,15),step.title(),ACCENT,TITLE);
        ui.right(card.part(w-48,3,40,15),(index+1)+" / "+steps.size(),MUTED,CAPTION);
        ui.fill(card.part(8,24,w-16,1),BORDER);
        ui.fill(card.part(8,24,(w-16)*(index+1)/steps.size(),1),ACCENT);
        ui.fit(card.part(8,32,w-16,15),step.first(),TEXT,BODY);
        ui.fit(card.part(8,48,w-16,15),step.second(),index==steps.size()-1?ACCENT:TEXT,BODY);
        ui.button(l.back(),"Zurück",index>0);
        if(index<steps.size()-1)ui.button(l.exit(),"Beenden");
        ui.button(l.next(),index==steps.size()-1?"Fertig":"Weiter");
    }
}
