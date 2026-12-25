package de.inventarmakros;

import java.net.URI;
import java.util.*;
import net.fabricmc.fabric.api.client.screen.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.input.*;
import static de.inventarmakros.Ui.*;

final class Panel {
    static final URI DONATE=URI.create("https://github.com/sponsors/Krynlis");
    static final URI REPO=URI.create("https://github.com/Krynlis/Inventarmakros");
    static final URI ISSUES=URI.create("https://github.com/Krynlis/Inventarmakros/issues/new");
    private record Action(Box box,String label,String command) {}
    private final Minecraft mc=Minecraft.getInstance();
    private final Screen screen;
    private final Inventarmakros mod;
    private final OverlayLayout layout;
    private final List<Action> actions;
    private final Links links;
    private final Box footer;
    private final InventoryChat chat;
    private final Section homes,warps,filters;
    private final List<Section> sections;
    private Section drag;
    private SortDrag sorting;
    private int dragOffset,held=-1;
    private Editor editor;
    private String hint="";

    private Box travelButton(int row) {
        return new Box(screen.width-layout.travelWidth(),row*Settings.TRAVEL_STEP,layout.travelWidth(),Settings.TRAVEL_STEP-1);
    }

    Panel(Inventarmakros mod, Screen screen) {
        this.screen=screen;
        this.mod=mod;
        layout=Inventarmakros.layout(screen);
        int tools=layout.toolsX(), width=layout.toolsWidth(), column=layout.columnWidth();
        int center=screen.width/2, right=screen.width-layout.travelWidth(), bottom=screen.height;
        Settings cfg=mod.settings;
        int rows=cfg.travelRows(bottom);
        int top=Settings.TRAVEL_TOP;
        int filterRows=cfg.filterRows(bottom);
        int filterHeight=21+filterRows*cfg.rowHeight(15);
        int questsY=top+filterHeight+1;
        actions=List.of(
            new Action(new Box(tools,0,width,16),"Magnet","invmag toggle"),
            new Action(new Box(tools,17,width,16),"Autotool","autotool"),
            new Action(new Box(tools,34,width,16),"Filter an/aus","invfilter toggle"),
            new Action(new Box(tools,questsY,width,16),"Angenomme Quests","quests tagebuch"),
            new Action(layout.grouped()?new Box(tools,questsY+17,width,16):new Box(center-73,0,72,16),"Rucksack","pv"),
            new Action(layout.grouped()?new Box(tools,questsY+34,width,16):new Box(center+1,0,72,16),"Enderchest","ec"),
            new Action(travelButton(0),"Spawn","spawn"),
            new Action(travelButton(1),"Farmwelt","warp farm"),
            new Action(travelButton(2),"Nether","warp nether"));
        chat=new InventoryChat(mod,screen,layout.grouped()?0:questsY+19);
        int travelHeight=bottom-top-Settings.LINKS_HEIGHT;
        homes=new Section(Settings.Kind.HOMES,"home",new Box(right,top,column,travelHeight),rows,cfg.rowHeight(12));
        warps=new Section(Settings.Kind.WARPS,"warp",new Box(right+column+1,top,column,travelHeight),rows,cfg.rowHeight(12));
        filters=new Section(Settings.Kind.FILTERS,"filter",new Box(tools,top,width,filterHeight),filterRows,cfg.rowHeight(15));
        sections=List.of(homes,warps,filters);
        links=new Links(new Box(right,bottom-17,layout.travelWidth()-42,17),
            new Box(screen.width-41,bottom-17,20,17),new Box(screen.width-20,bottom-17,20,17));
        footer=new Box(center-88,bottom-30,176,30);
    }

    void attach() {
        ScreenEvents.remove(screen).register(s -> {
            chat.blur();
            closeEditor();
        });
        ScreenEvents.afterExtract(screen).register((s,g,x,y,t) -> draw(g,x,y,t));
        ScreenMouseEvents.allowMouseClick(screen).register((s,e) -> {
            if (!Inventarmakros.visible(s)) return true;
            if (sorting!=null || drag!=null) return false;
            if (editor==null && chat.clickSuggestion(e)) {
                held=e.button();
                return false;
            }
            boolean chatTarget=editor==null && chat.hit(e.x(),e.y());
            boolean chatShortcut=editor==null && !chatTarget && chat.mouseShortcut(e);
            if (!chatTarget) chat.blur();
            if (!chatTarget && !chatShortcut && !hit(e.x(),e.y()) && editor==null) return true;
            held=e.button();
            if (!((MenuAccess<?>)screen).getMenu().getCarried().isEmpty()) {
                mod.notifyUser("Lege zuerst den Gegenstand ab.");
                return false;
            }
            if (chatShortcut) chat.focusFromMouse();
            else if (chatTarget) chat.click(e);
            else click(e);
            return false;
        });
        ScreenMouseEvents.allowMouseDrag(screen).register((s,e,dx,dy) -> {
            if (held!=e.button()) return true;
            if (drag!=null) drag.move(e.y()-dragOffset);
            else if (chat.focused()) chat.drag(e,dx,dy);
            else if (editor!=null && editor.field!=null) editor.field.mouseDragged(e,dx,dy);
            return false;
        });
        ScreenMouseEvents.allowMouseRelease(screen).register((s,e) -> {
            if (e.button()!=held) return true;
            held=-1;
            drag=null;
            if (sorting!=null) {
                SortDrag finished=sorting;
                sorting=null;
                if (MacroInput.middle(e) && Inventarmakros.visible(s) && mc.gui.screen()==screen)
                    finished.drop(e.x(),e.y());
                return false;
            }
            if (chat.focused()) chat.release(e);
            else if (editor!=null && editor.field!=null) editor.field.mouseReleased(e);
            return false;
        });
        ScreenMouseEvents.allowMouseScroll(screen).register((s,x,y,dx,dy) -> {
            if (!Inventarmakros.visible(s)) return true;
            if (editor!=null) return false;
            if (chat.scroll(x,y,dy)) return false;
            for (Section section:sections) if (section.box.has(x,y)) {
                section.scroll(dy);
                return false;
            }
            return !hit(x,y);
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,e) -> {
            if (sorting!=null && e.isEscape()) { sorting=null; return false; }
            if (!Inventarmakros.visible(s)) return true;
            if (editor==null) return sorting!=null || drag!=null || !chat.key(e);
            if (e.isEscape()) closeEditor();
            else if (e.isConfirmation()) {
                if (editor.field!=null) editor.apply();
            } else if (editor.field!=null) editor.field.keyPressed(e);
            return false;
        });
        ScreenKeyboardEvents.allowKeyRelease(screen).register((s,e) -> !chat.keyReleased(e));
        ScreenKeyboardEvents.allowCharType(screen).register((s,e) -> {
            if (!Inventarmakros.visible(s)) return true;
            if (editor==null) return !chat.character(e);
            if (editor.field!=null) editor.field.charTyped(e);
            return false;
        });
    }

    private void closeEditor() {
        if (editor!=null) Ui.releaseInput(screen,editor.field);
        editor=null;
    }

    private boolean hit(double x,double y) {
        if (links.at(x,y)!=null) return true;
        for (Action action:actions) if (action.box.has(x,y)) return true;
        for (Section section:sections) if (section.box.has(x,y)) return true;
        return false;
    }

    private void draw(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (!Inventarmakros.visible(screen)) return;
        g.nextStratum();
        var font=mod.settings.face.select(mc.font);
        Ui ui=new Ui(g,font,mx,my,mod.settings.panelColor());
        hint="";
        if (sorting!=null) sorting.update(mx,my);
        for (Action action:actions)
            if (ui.button(action.box,action.label,TEXT)) hint="/"+action.command;
        for (Section section:sections) section.draw(ui);
        chat.draw(ui,g,font,mx,my,delta);
        URI hovered=ui.links(links,editor==null && sorting==null && drag==null);
        if (hovered!=null) {
            int width=Math.clamp(screen.width-2*Math.max(chat.width()+2,layout.rightWidth()+2),176,286);
            int bottom=screen.width/2+width/2>links.report().x()?links.report().y()-1:screen.height;
            ui.linkHint(hovered,screen.width/2,bottom,width);
            return;
        }
        if (editor!=null) editor.draw(ui,g,mx,my,delta);
        String info=sorting!=null ? sorting.hint() : editor==null && !mod.status().isEmpty() ? mod.status() :
            (mod.settings.hints || editor!=null ? hint : "");
        if (!info.isEmpty()) {
            ui.panel(footer);
            int cut=info.indexOf("   ");
            if (cut<0 && font.width(info)>166) {
                int n=font.plainSubstrByWidth(info,166).length();
                cut=info.lastIndexOf(' ',n);
            }
            if (cut>0) {
                ui.center(footer.part(0,2,176,12),info.substring(0,cut),TEXT);
                ui.center(footer.part(0,15,176,12),info.substring(cut).strip(),MUTED);
            } else ui.center(footer,info,MUTED);
        }
    }

    private void click(MouseButtonEvent e) {
        if (editor!=null) { editor.click(e); return; }
        if (MacroInput.left(e)) {
            URI url=links.at(e.x(),e.y());
            if (url!=null) {
                ConfirmLinkScreen.confirmLinkNow(screen,url,false);
                return;
            }
            for (Action action:actions) if (action.box.has(e.x(),e.y())) {
                mod.submit(screen,action.command);
                return;
            }
        }
        for (Section section:sections) if (section.box.has(e.x(),e.y())) {
            section.click(e);
            return;
        }
    }

    private final class SortDrag {
        final Section section;
        final String id;
        final double startY;
        int target=-1;
        long scrollAt=Inventarmakros.now()+350;
        SortDrag(Section section,String id,double startY) {
            this.section=section; this.id=id; this.startY=startY;
        }
        int index(double x,double y) {
            Box area=section.track;
            if (!section.box.has(x,y) || y<area.y() || section.items().isEmpty()) return -1;
            int row=Math.min(section.visible-1,(int)(y-area.y())/section.rowH);
            return Math.min(section.items().size()-1,section.offset+row);
        }
        void update(int x,int y) {
            long now=Inventarmakros.now();
            if (index(x,y)>=0 && Math.abs(y-startY)>2 && now>=scrollAt) {
                Box area=section.track;
                int edge=Math.min(8,section.rowH);
                if (y<area.y()+edge) section.offset=Math.max(0,section.offset-1);
                else if (y>=area.y()+area.h()-edge) section.offset=Math.min(section.limit(),section.offset+1);
                scrollAt=now+145;
            }
            target=index(x,y);
        }
        String hint() {
            return section.titleFor(id)+"   "+(target<0?"Loslassen zum Abbrechen":"Auf Platz "+(target+1)+" verschieben");
        }
        void drop(double x,double y) {
            int to=index(x,y);
            if (to<0) return;
            Settings changed=mod.config().copy();
            if (changed.move(section.kind,id,to) && mod.save(changed) && changed.hints)
                mod.notifyUser(section.title+"   Reihenfolge gespeichert");
        }
    }

    private final class Section {
        final Settings.Kind kind;
        private Settings rendered;
        private List<String> original,display;
        final String title,verb;
        final Box box,reload,add,track;
        final int visible,rowH;
        int offset;
        double wheel;

        Section(Settings.Kind kind,String verb,Box box,int visible,int rowH) {
            this.kind=kind; this.title=kind.title; this.verb=verb; this.box=box;
            this.visible=visible; this.rowH=rowH;
            reload=box.part(box.w()-16,2,16,16);
            add=box.part(box.w()-32,2,16,16);
            track=box.part(box.w()-5,20,5,rowH*visible);
        }
        List<String> items() {
            if (rendered!=mod.settings || original!=mod.settings.source(kind)) {
                rendered=mod.settings;
                original=rendered.source(kind);
                display=rendered.ordered(kind);
            }
            return display;
        }
        int limit() { return Math.max(0,items().size()-visible); }
        void scroll(double dy) {
            wheel+=dy;
            int steps=(int)wheel;
            wheel-=steps;
            offset=Math.clamp(offset-steps,0,limit());
        }
        Box thumb() {
            int length=Math.max(9,track.h()*visible/Math.max(visible,items().size()));
            int top=(track.h()-length)*offset/Math.max(1,limit());
            return track.part(2,top,1,length);
        }
        void move(double top) {
            int range=track.h()-thumb().h();
            if (range>0) offset=Math.clamp(Math.round((top-track.y())*limit()/range),0,limit());
        }
        Box row(int i) { return box.part(0,20+i*rowH,box.w()-(limit()>0?5:0),rowH); }
        String titleFor(String id) {
            return this==homes ? Rules.homeLabel(id,mc.getLanguageManager().getSelected()) : mod.settings.display(this==filters,id);
        }
        void draw(Ui ui) {
            ui.panel(box);
            ui.small(title,box.x()+3,box.y()+6,this==filters?box.w()-6:box.w()-35,ACCENT);
            if (this!=filters) {
                ui.refresh(reload);
                if (ui.over(reload)) hint=this==homes?"/homes   Liste aktualisieren":"/warps   Liste aktualisieren";
                if (this==homes) {
                    if (ui.over(add)) { ui.fill(add,HOVER); hint="Home am aktuellen Standort setzen"; }
                    ui.center(add,"+",TEXT);
                } else if (mod.warps.busy()) {
                    ui.text("...",box.x()+34,box.y()+5,15,ACCENT);
                    if (ui.over(box)) hint=mod.warps.progress();
                }
            }
            ui.fill(box.part(3,18,box.w()-6,1),BORDER);
            List<String> entries=items();
            offset=Math.clamp(offset,0,limit());
            if (entries.isEmpty()) {
                ui.center(box.part(2,29,box.w()-4,14),this==homes?"Keine Homes":"Keine Warps",MUTED);
                ui.center(box.part(2,43,box.w()-4,14),this==homes?"/homes":"/warps",ACCENT);
            }
            for (int i=0;i<visible && offset+i<entries.size();i++) {
                String id=entries.get(i+offset);
                Box r=row(i);
                boolean hot=ui.over(r) && editor==null && sorting==null;
                if (sorting!=null && sorting.section==this) {
                    if (sorting.id.equals(id)) ui.fill(r,0xBB285147);
                    if (i+offset==sorting.target) {
                        ui.fill(r,HOVER);
                        int line=entries.indexOf(sorting.id)<sorting.target?r.h()-1:0;
                        ui.fill(r.part(1,line,r.w()-2,1),ACCENT);
                    }
                }
                if (hot) {
                    ui.fill(r,HOVER);
                    String cmd="/"+Rules.command(verb,id);
                    String label=titleFor(id);
                    hint=(label.equals(id)?"":ui.clip(label,70)+"  ")+cmd+
                        (this==homes?"   Rechtsklick zum Löschen":"   Rechtsklick zum Umbenennen");
                }
                float scale=mod.settings.scale*0.0095f;
                int y=r.y()+Math.max(0,Math.round((rowH-8*scale)/2f));
                boolean slot=this==filters;
                if (slot) ui.scaled(id,r.x()+3,y,11,ACCENT,scale);
                ui.scaled(titleFor(id),r.x()+(slot?15:3),y,r.w()-(slot?17:5),hot?ACCENT:TEXT,scale);
            }
            if (limit()>0) {
                ui.fill(track.part(2,0,1,track.h()),BORDER);
                ui.fill(thumb(),ui.over(track)||drag==this?ACCENT:MUTED);
            }
        }

        void click(MouseButtonEvent e) {
            double x=e.x(),y=e.y();
            offset=Math.min(offset,limit());
            if (MacroInput.left(e)) {
                if (this==homes && add.has(x,y)) { editor=new Editor(this,""); return; }
                if (this!=filters && reload.has(x,y)) {
                    if (this==warps && mod.warps.busy()) return;
                    mod.submit(screen,this==homes?"homes":"warps");
                    return;
                }
                if (limit()>0 && track.has(x,y)) {
                    drag=this;
                    Box thumb=thumb();
                    dragOffset=y>=thumb.y() && y<thumb.y()+thumb.h() ? (int)y-thumb.y() : thumb.h()/2;
                    move(y-dragOffset);
                    return;
                }
                if (items().isEmpty() && y>=box.y()+20) {
                    if (this!=warps || !mod.warps.busy()) mod.submit(screen,this==homes?"homes":"warps");
                    return;
                }
            }
            for (int i=0;i<visible && i+offset<items().size();i++) if (row(i).has(x,y)) {
                String id=items().get(i+offset);
                if (MacroInput.left(e)) mod.submit(screen,Rules.command(verb,id));
                else if (MacroInput.right(e)) editor=new Editor(this,id);
                else if (MacroInput.middle(e)) sorting=new SortDrag(this,id,y);
                return;
            }
        }
    }

    private final class Editor {
        final Section section;
        final String id;
        final Box area,input,cancel,ok;
        EditBox field;
        boolean replace;
        String target;

        Editor(Section section,String id) {
            this.section=section;
            this.id=id;
            target=id;
            int x=section==filters?layout.toolsX():screen.width-133;
            area=new Box(x,Settings.TRAVEL_TOP,133,81);
            input=area.part(5,25,123,20);
            cancel=area.part(5,54,60,20);
            ok=area.part(68,54,60,20);
            if (section!=homes || id.isEmpty()) {
                field=Ui.input(mod.settings.face.select(mc.font),input,id.isEmpty()?"":section.titleFor(id),"Name");
            }
        }

        void draw(Ui ui,GuiGraphicsExtractor g,int x,int y,float t) {
            boolean home=section==homes;
            String title=home?(field==null?(replace?"Hier ersetzen?":"Home löschen?"):"Home setzen"):
                (section==filters?"Slot "+id:"Warp-Name");
            ui.frame(area,ROW);
            ui.text(title,area.x()+6,area.y()+8,121,ACCENT);
            if (field==null) {
                ui.center(input,section.titleFor(target),TEXT);
                hint="/"+Rules.command(replace?"sethome":"delhome",target);
            } else {
                ui.fill(input,INPUT);
                field.extractRenderState(g,x,y,t);
                hint=home?"Name ohne Leerzeichen   Schließen zum Abbrechen":
                    "/"+Rules.command(section.verb,id)+"   Leeren setzt den Namen zurück";
                if (home && !field.getValue().isBlank() && !Rules.name(field.getValue().strip()))
                    hint="Erlaubt sind Buchstaben, Ziffern und _ . + -";
            }
            ui.button(cancel,"Schließen",MUTED);
            ui.button(ok,field==null?(replace?"Ersetzen":"Löschen"):(home?"Setzen":"Speichern"),field==null?RED:TEXT);
        }

        void click(MouseButtonEvent e) {
            if (!MacroInput.left(e)) return;
            if (cancel.has(e.x(),e.y())) { closeEditor(); return; }
            if (ok.has(e.x(),e.y())) { apply(); return; }
            if (field!=null && input.has(e.x(),e.y())) field.mouseClicked(e,false);
        }

        void apply() {
            if (field==null) mod.submit(screen,Rules.command(replace?"sethome":"delhome",target));
            else if (section==homes) {
                target=field.getValue().strip();
                if (!Rules.name(target)) return;
                if (mod.settings.homes.stream().anyMatch(target::equalsIgnoreCase)) {
                    Ui.releaseInput(screen,field);
                    field=null;
                    replace=true;
                    return;
                }
                mod.submit(screen,Rules.command("sethome",target));
            } else {
                Settings changed=mod.config().copy();
                changed.rename(section==filters,id,field.getValue());
                mod.save(changed);
            }
            closeEditor();
        }
    }
}
