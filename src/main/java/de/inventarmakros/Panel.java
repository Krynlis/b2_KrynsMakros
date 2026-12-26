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
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import de.inventarmakros.mixin.ContainerAccessor;
import net.minecraft.client.input.*;
import static de.inventarmakros.Ui.*;

final class Panel {
    static final URI DONATE=URI.create("https://github.com/sponsors/Krynlis");
    static final URI REPO=URI.create("https://github.com/Krynlis/b2_KrynsMakros");
    static final URI ISSUES=URI.create(REPO+"/issues/new");
    private final Minecraft mc=Minecraft.getInstance();
    private final Screen screen;
    private final Inventarmakros mod;
    private final OverlayLayout layout;
    private OverlayLayout.Controls controls;
    private ConfigScreen config;
    private final Links links;
    private final Box footer,hub,multi;
    private final OverlayLayout.Pets pets;
    private InventoryChat chat;
    private Section homes,warps,filters;
    private List<Section> sections;
    private Section drag;
    private SortDrag sorting;
    private int dragOffset,held=-1;
    private Editor editor;
    private MixEditor mixEditor;
    private OverlayDialog popup;
    private ChatSearch search;
    private String hint="";

    Panel(Inventarmakros mod, Screen screen) {
        this.screen=screen;
        this.mod=mod;
        layout=Inventarmakros.layout(screen);
        pets=layout.pets(screen.height);
        int center=screen.width/2, bottom=screen.height;
        layoutContent();
        links=controls.links();
        int barY=layout.grouped()?5:14;
        int left=layout.grouped()?pets.rail().w()+5:pets.compactMenu().x()+pets.compactMenu().w()+GAP;
        int right=screen.width-layout.rightWidth()-2;
        int span=Math.min(170,right-left), start=Math.clamp(center-span/2,left,right-span);
        hub=new Box(start,barY,span/2-4,BUTTON_H);
        multi=new Box(start+hub.w()+3,barY,span-hub.w()-3,BUTTON_H);
        footer=new Box(center-88,bottom-32,176,28);
    }

    private void layoutContent(){
        Settings cfg=mod.settings;
        controls=layout.controls(screen.width,screen.height,cfg);
        var next=new InventoryChat(mod,screen,layout.chat(screen.height,controls.chatTop(),cfg));
        if(chat!=null)next.restoreDraft(chat.draft());
        chat=next;
        homes=new Section(Settings.Kind.HOMES,"home",controls.homes(),cfg.rowHeight(18));
        warps=new Section(Settings.Kind.WARPS,"warp",controls.warps(),cfg.warpHeight());
        filters=new Section(Settings.Kind.FILTERS,"filter",controls.filters(),controls.filterHeight());
        var previous=sections;
        sections=List.of(homes,warps,filters);
        if(previous!=null)for(int i=0;i<sections.size();i++){
            var section=sections.get(i);
            section.offset=Math.min(previous.get(i).offset,section.limit());
        }
    }

    // Keep vanilla's container screen installed so a server inventory stays open.
    private void openConfig(){
        Settings before=mod.settings;
        config=new ConfigScreen(screen,()->{
            config=null;
            if(mod.settings!=before)layoutContent();
        });
        config.init(screen.width,screen.height);
    }

    void attach() {
        ScreenEvents.remove(screen).register(s -> {
            if (mod.active()) mod.inventories.leavingPanel(mc);
            if(search!=null){search.dispose();search=null;}
            chat.blur();
            config=null;
            closeEditor();
            closeMix();
            if(popup instanceof ToolMenu tools)tools.dispose();
            popup=null;
        });
        ScreenEvents.afterExtract(screen).register((s,g,x,y,t) -> draw(g,x,y,t));
        ScreenMouseEvents.allowMouseClick(screen).register((s,e) -> {
            if (!Inventarmakros.visible(s)) return true;
            if(search!=null){held=e.button();if(search.click(e))search=null;return false;}
            if(config!=null){
                held=e.button();
                config.mouseClicked(e,false);
                return false;
            }
            if (sorting!=null || drag!=null) return false;
            if (popup!=null) {
                held=e.button();
                if (MacroInput.left(e)) {
                    if(popup instanceof ToolMenu tools){
                        if(tools.press(e))popup=null;
                        else if(tools.tourRequested())popup=new IntroTour(screen.width,screen.height,
                            IntroTour.steps(hub,multi,controls,pets,homes.add,warps.reload,chat.tourTarget()));
                    } else if(popup.click(e.x(),e.y()))popup=null;
                }
                return false;
            }
            if (mixEditor!=null) {
                if (!MacroInput.left(e)) return false;
                held=e.button();
                if (mixEditor.click(e)) closeMix();
                return false;
            }
            if(editor==null&&MacroInput.right(e)&&e.hasShiftDown()&&screen instanceof ContainerAccessor acc){
                var slot=acc.inventarmakros$hoveredSlot();
                if(slot!=null&&slot.hasItem()&&((MenuAccess<?>)screen).getMenu().getCarried().isEmpty()){
                    held=e.button();chat.blur();
                    mod.submit(screen,"shs "+slot.getItem().getItem().getDefaultInstance().getHoverName().getString());
                    return false;
                }
            }
            if (editor==null && MacroInput.middle(e) && screen instanceof InventoryScreen) {
                int index=hotbarAt(e.x(),e.y());
                if (index>=0) {
                    held=e.button();
                    chat.blur();
                    if (mc.player.inventoryMenu.getCarried().isEmpty()) mod.mix.mark(index);
                    else mod.notifyUser("Lege zuerst den Gegenstand ab.");
                    return false;
                }
            }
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
            if(search!=null)return false;
            if(config!=null){config.mouseDragged(e,dx,dy);return false;}
            if (popup!=null) {
                if(popup instanceof ToolMenu tools)tools.move(e.x(),e.y());
                else if (MacroInput.left(e)) popup.drag(e.x());
                return false;
            }
            if (mixEditor!=null) {
                if (held==e.button()) mixEditor.drag(e,dx,dy);
                return false;
            }
            if (held!=e.button()) return true;
            if (drag!=null) drag.move(e.y()-dragOffset);
            else if (chat.focused()) chat.drag(e,dx,dy);
            else if (editor!=null && editor.field!=null) editor.field.mouseDragged(e,dx,dy);
            return false;
        });
        ScreenMouseEvents.allowMouseRelease(screen).register((s,e) -> {
            if(config!=null){held=-1;config.mouseReleased(e);return false;}
            if (e.button()!=held) return mixEditor==null && popup==null;
            held=-1;
            drag=null;
            if (popup!=null) { popup.release(); return false; }
            if (mixEditor!=null) { mixEditor.release(e); return false; }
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
            if(search!=null){search.scroll(dy);return false;}
            if(config!=null){config.mouseScrolled(x,y,dx,dy);return false;}
            if (!Inventarmakros.visible(s)) return true;
            if (popup!=null) { popup.scroll(dy); return false; }
            if (mixEditor!=null) { mixEditor.scroll(dy); return false; }
            if (editor!=null) return false;
            if (chat.scroll(x,y,dy)) return false;
            for (Section section:sections) if (section.box.has(x,y)) {
                section.scroll(dy);
                return false;
            }
            return !hit(x,y);
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register((s,e) -> {
            if(search!=null){if(search.key(e))search=null;return false;}
            if(config!=null){config.keyPressed(e);return false;}
            if (sorting!=null && e.isEscape()) { sorting=null; return false; }
            if (!Inventarmakros.visible(s)) return true;
            if (popup!=null) {
                if (popup.key(e)) popup=null;
                return false;
            }
            if (mixEditor!=null) {
                if (mixEditor.key(e)) closeMix();
                return false;
            }
            if(editor==null && chat.focused() && ChatSearch.shortcut(e)){search=chat.search();return false;}
            if (editor==null) return sorting!=null || drag!=null || !chat.key(e);
            if (e.isEscape()) closeEditor();
            else if (e.isConfirmation()) {
                if (editor.field!=null) editor.apply();
            } else if (editor.field!=null) editor.field.keyPressed(e);
            return false;
        });
        ScreenKeyboardEvents.allowKeyRelease(screen).register((s,e) -> config==null && popup==null && mixEditor==null && !chat.keyReleased(e));
        ScreenKeyboardEvents.allowCharType(screen).register((s,e) -> {
            if(search!=null){search.character(e);return false;}
            if(config!=null){config.charTyped(e);return false;}
            if (!Inventarmakros.visible(s)) return true;
            if (popup instanceof ToolMenu tools){tools.character(e);return false;}
            if (popup!=null) return false;
            if (mixEditor!=null) { mixEditor.character(e); return false; }
            if (editor==null) return !chat.character(e);
            if (editor.field!=null) editor.field.charTyped(e);
            return false;
        });
    }

    private void closeMix() {
        if (mixEditor!=null) mixEditor.dispose();
        mixEditor=null;
    }

    private Box hotbar(int index) {
        var inv=mc.player.getInventory();
        var menu=mc.player.inventoryMenu;
        int id=menu.findSlot(inv,index).orElse(-1);
        if (id<0) return null;
        var slot=menu.getSlot(id);
        var origin=(ContainerAccessor)screen;
        return new Box(origin.inventarmakros$leftPos()+slot.x-1,origin.inventarmakros$topPos()+slot.y-1,18,18);
    }
    private int hotbarAt(double x,double y) {
        if (!(screen instanceof InventoryScreen) || mc.player==null) return -1;
        for (int i=0;i<9;i++) {
            Box b=hotbar(i);
            if (b!=null && b.has(x,y)) return i;
        }
        return -1;
    }
    private void drawMix(Ui ui,int mx,int my) {
        int marked=mod.settings.mixSlot;
        boolean on=mod.mix.active();
        Box toggle=controls.mixSwitch();
        ui.switchKey(toggle,Icon.CUBE,"Baumix",mod.settings.mixes.selected(),
            on?ServerToggles.State.ON:ServerToggles.State.OFF);
        if (ui.over(toggle)) hint="Rechtsklick für Einstellungen   Mittelklick markiert Hotbar-Slot";
        if (screen instanceof InventoryScreen && mc.player!=null) {
            if (marked>=0) {
                Box b=hotbar(marked);
                if (b!=null) ui.fill(b.part(1,b.h()-2,b.w()-2,2),on?ACCENT:MUTED);
            }
            int index=hotbarAt(mx,my);
            if (index>=0) hint=index==marked?"Baumix · Slot "+(index+1)+(on?" · an":" · aus"):
                "Mittelklick   Slot "+(index+1)+" für Baumix markieren";
        }
    }

    private void closeEditor() {
        if (editor!=null) Ui.releaseInput(screen,editor.field);
        editor=null;
    }

    private boolean hit(double x,double y) {
        if(pets.menuAt(x,y)||pets.at(x,y)!=null)return true;
        if(hub.has(x,y)||multi.has(x,y)||controls.settings().has(x,y))return true;
        if (controls.mixSwitch().has(x,y)) return true;
        if (links.themes().has(x,y) || links.at(x,y)!=null) return true;
        if (controls.at(x,y)!=null) return true;
        for (Section section:sections) if (section.box.has(x,y)) return true;
        return false;
    }

    private void draw(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (!Inventarmakros.visible(screen)) return;
        g.nextStratum();
        if(config!=null){
            g.fill(0,0,screen.width,screen.height,0x99050910);
            config.extractRenderState(g,mx,my,delta);
            return;
        }
        var font=mod.settings.face.select(mc.font);
        Theme preview=popup==null?mod.settings.theme:popup.palette(mod.settings.theme);
        Ui ui=new Ui(g,font,mx,my,mod.settings.panelColor(),preview);
        Ui modal=ui;
        if (popup!=null || mixEditor!=null || editor!=null)
            ui=new Ui(g,font,-1,-1,mod.settings.panelColor(),preview);
        hint="";
        if (sorting!=null) sorting.update(mx,my);
        Box rail=controls.rail();
        ui.rail(rail);
        if(layout.grouped())ui.rounded(new Box(hub.x()-3,hub.y()-3,hub.w()+multi.w()+9,BUTTON_H+6),mod.settings.panelColor());
        int top=controls.homes().y();
        ui.fill(rail.part(0,0,rail.w(),top-1),0x24192128);
        ui.fill(rail.part(0,top-1,rail.w(),1),BORDER);
        if (controls.tools()!=null) ui.rail(controls.tools());
        int lineY=homes.box.y()+homes.box.h();
        ui.fill(new Box(rail.x(),lineY,rail.w(),1),BORDER);
        if (layout.grouped()) ui.fill(homes.box.part(0,0,1,homes.box.h()),BORDER);
        ui.fill(warps.box.part(0,0,1,warps.box.h()),BORDER);
        int gap=OverlayLayout.metrics(screen.height).pad();
        if (controls.storageY()>0)
            ui.fill(new Box(layout.toolsX()+gap,controls.storageY()-gap,layout.toolsWidth()-2*gap,1),BORDER);
        ui.fill(new Box(layout.toolsX()+gap,controls.questsY()-gap,layout.toolsWidth()-2*gap,1),BORDER);
        ui.fill(new Box(layout.toolsX()+gap,controls.stationsY()-gap,layout.toolsWidth()-2*gap,1),BORDER);
        for (var action:controls.actions()) {
            var state=mod.toggles.state(action.command());
            String balance=action.command().equals(FlightBalance.COMMAND)?mod.flightBalance.value(Inventarmakros.now()):"";
            if (state==ServerToggles.State.NOT_TOGGLE) ui.key(action,balance);
            else ui.switchKey(action.box(),action.icon(),action.label(),"",state);
            if (ui.over(action.box())) {
                String help=action.icon()==Icon.MAGNET?"   Rechtsklick für Radius":switch (state) {
                    case UNKNOWN -> action.command().equals(ServerToggles.FLY)?"   Noch keine Servermeldung":"   Warte auf die Sidebar";
                    case ON -> "   Zuletzt aktiviert";
                    case OFF -> "   Zuletzt deaktiviert";
                    case NOT_TOGGLE -> "";
                };
                if (!balance.isEmpty()) {
                    boolean flying=mod.toggles.state(ServerToggles.FLY)==ServerToggles.State.ON;
                    help=(flying?"   Restzeit · ":"   Guthaben · ")+balance+"   Klick zum Aktualisieren";
                }
                if(action.command().equals("back"))help="   Rechtsklick · Verlauf /bt";
                if(action.command().equals("quests tagebuch"))help="   Rechtsklick · Anheften";
                hint="/"+action.command()+help;
            }
        }
        for (Section section:sections) section.draw(ui);
        drawMix(ui,mx,my);
        ui.buttonBase(hub);
        for(int i=0;i<4;i++)ui.rounded(hub.part(5+(i%2)*5,2+(i/2)*5,3,3),ACCENT);
        if(hub.w()>=45)ui.fit(hub.part(18,0,hub.w()-21,hub.h()),"Übersicht",TEXT,BODY);
        ui.switchKey(multi,Icon.PICK,"MultiBreak","",mod.suite.mb);
        if(ui.over(multi))hint="MultiBreak   Rechtsklick · Fläche und Filter";
        if(ui.over(hub))hint="Werkzeuge und Profile   Rechtsklick · HUD";
        drawPets(ui);
        EffectPanel.inventory(screen,g,ui,mx,my);
        chat.draw(ui,g,font,mx,my,delta);
        if(search!=null){search.draw(g,mx,my,delta);return;}
        boolean enabled=editor==null && mixEditor==null && popup==null && sorting==null && drag==null;
        ui.settingsButton(controls.settings(),enabled);
        if(enabled&&ui.over(controls.settings()))hint="Einstellungen";
        URI hovered=ui.links(links,enabled);
        if (popup!=null) {
            if(popup instanceof ToolMenu tools)tools.render(modal,g,mx,my,delta);
            else {
                if(popup instanceof IntroTour)g.nextStratum();
                popup.draw(modal,screen.width,screen.height);
            }
            return;
        }
        if (mixEditor!=null) {
            mixEditor.draw(modal,g,mx,my,delta);
            return;
        }
        mod.mix.drawNotice(g);
        if (editor==null && ui.over(links.themes())) hint="Themes   "+mod.settings.theme.label;
        if (hovered!=null) {
            int width=Math.clamp(screen.width-2*Math.max(chat.width()+2,layout.rightWidth()+2),176,286);
            int bottom=screen.width/2+width/2>links.report().x()?links.report().y()-1:screen.height;
            ui.linkHint(hovered,screen.width/2,bottom,width);
            return;
        }
        if (editor!=null) editor.draw(modal,g,mx,my,delta);
        if (editor==null && sorting==null && drag==null && mod.status().isEmpty() && mod.settings.hints
                && ui.over(controls.mixSwitch()) && !mod.settings.mixes.selected().isEmpty()) {
            ui.mixHint(footer,mod.settings.mixes.selected(),"Rechtsklick · Einstellungen");
            return;
        }
        String info=sorting!=null ? sorting.hint() : editor==null && !mod.status().isEmpty() ? mod.status() :
            (mod.settings.hints || editor!=null ? hint : "");
        if (!info.isEmpty()) {
            ui.rounded(footer,PANEL);
            int cut=info.indexOf("   ");
            if (cut<0 && font.width(info)>166) {
                int n=font.plainSubstrByWidth(info,166).length();
                cut=info.lastIndexOf(' ',n);
            }
            if (cut>0) {
                ui.caption(footer.part(0,2,176,12),info.substring(0,cut),TEXT);
                ui.caption(footer.part(0,15,176,12),info.substring(cut).strip(),MUTED);
            } else ui.caption(footer,info,MUTED);
        }
    }

    private void drawPets(Ui ui) {
        var rail=pets.rail();
        if (rail!=null) {
            ui.rail(rail);
            int pad=OverlayLayout.metrics(screen.height).pad();
            ui.fit(rail.part(pad, pad,64,BUTTON_H),"MyPet",ACCENT,TITLE);
            for (var pet:pets.actions()) {
                ui.key(pet,"");
                if (ui.over(pet.box())) hint="/"+pet.command()+"   Rechtsklick · MyPet";
            }
        } else {
            ui.button(pets.compactMenu(),"MyPet");
            if (ui.over(pets.compactMenu())) hint="MyPet · Lager, Skilltree und Petshop";
        }
    }

    private void click(MouseButtonEvent e) {
        if (editor!=null) { editor.click(e); return; }
        var pet=pets.at(e.x(),e.y());
        if (pets.menuAt(e.x(),e.y()) || pet!=null) {
            if (MacroInput.right(e) || pet==null && MacroInput.left(e)) popup=new ToolMenu(mod,screen,10);
            else if (MacroInput.left(e)) mod.submit(screen,pet.command());
            return;
        }
        if(hub.has(e.x(),e.y())){popup=new ToolMenu(mod,screen,MacroInput.right(e)?12:-1);return;}
        if(multi.has(e.x(),e.y())){
            if(MacroInput.right(e))popup=new ToolMenu(mod,screen,1);
            else if(MacroInput.left(e))mod.submit(screen,"mb Toggle");
            return;
        }
        if (controls.mixSwitch().has(e.x(),e.y())) {
            if (MacroInput.right(e)) mixEditor=new MixEditor(mod,screen,e.hasShiftDown());
            else if (MacroInput.left(e)) mod.mix.toggle();
            return;
        }
        var action=controls.at(e.x(),e.y());
        if(MacroInput.right(e)&&action!=null){
            if(action.command().equals("back")){mod.submit(screen,"bt");return;}
            if(action.command().equals("quests tagebuch")){popup=new ToolMenu(mod,screen,8);return;}
        }
        if (MacroInput.right(e) && action!=null && action.icon()==Icon.MAGNET) {
            popup=new MagnetMenu(screen.width,screen.height,mod.toggles.lastRadius(),mod::magnetRadii,
                command->mod.submit(screen,command));
            return;
        }
        if (MacroInput.left(e)) {
            if(controls.settings().has(e.x(),e.y())){openConfig();return;}
            if (links.themes().has(e.x(),e.y())) {
                popup=new ThemeMenu(screen.width,screen.height,mod.settings.theme,chosen->{
                    Settings next=mod.settings.copy();
                    next.theme=chosen;
                    return mod.save(next);
                });
                return;
            }
            URI url=links.at(e.x(),e.y());
            if (url!=null) {
                ConfirmLinkScreen.confirmLinkNow(screen,url,false);
                return;
            }
            if (action!=null) {
                mod.submit(screen,action.command());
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

        Section(Settings.Kind kind,String verb,Box box,int rowH) {
            this.kind=kind; this.title=kind.title; this.verb=verb; this.box=box;
            this.visible=Math.max(1,(box.h()-OverlayLayout.HEADER)/rowH);
            this.rowH=rowH;
            reload=box.control(box.w()-15,3,12);
            add=box.control(box.w()-29,3,12);
            track=box.part(box.w()-5,OverlayLayout.HEADER,5,rowH*visible);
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
        Box row(int i) { return box.part(3,OverlayLayout.HEADER+i*rowH,box.w()-(limit()>0?8:6),rowH); }
        String titleFor(String id) {
            return this==homes ? Rules.homeLabel(id,mc.getLanguageManager().getSelected()) : mod.settings.display(this==filters,id);
        }
        void draw(Ui ui) {
            int space=this==filters?6:this==homes?31:17;
            ui.fill(box.part(1,1,box.w()-2,16),0x0FFFFFFF);
            ui.fit(box.part(5,0,box.w()-5-space,18),title,ACCENT,BODY);
            if (this!=filters) {
                ui.glyphButton(reload,Icon.REFRESH,this!=warps || !mod.warps.busy());
                if (ui.over(reload)) hint=this==homes?"/homes   Liste aktualisieren":"/warps   Liste aktualisieren";
                if (this==homes) {
                    if (ui.over(add)) hint="Home am aktuellen Standort setzen";
                    ui.glyphButton(add,Icon.ADD,true);
                } else if (mod.warps.busy()) {
                    ui.fill(box.part(4,17,box.w()-8,1),ACCENT);
                    if (ui.over(box)) hint=mod.warps.progress();
                }
            }
            ui.fill(box.part(4,18,box.w()-8,1),BORDER);
            ui.fill(box.part(4,18,Math.min(14,box.w()-8),1),ACCENT);
            List<String> entries=items();
            offset=Math.clamp(offset,0,limit());
            if (entries.isEmpty()) {
                if ((this!=warps || !mod.warps.busy()) && ui.over(box) && !ui.over(box.part(0,0,box.w(),OverlayLayout.HEADER)))
                    ui.hand();
                ui.caption(box.part(2,29,box.w()-4,14),this==homes?"Keine Homes":"Keine Warps",MUTED);
                ui.caption(box.part(2,43,box.w()-4,14),this==homes?"/homes":"/warps",ACCENT);
            }
            for (int i=0;i<visible && offset+i<entries.size();i++) {
                String id=entries.get(i+offset);
                Box r=row(i);
                boolean hot=ui.over(r) && editor==null && sorting==null;
                boolean pinned=mod.settings.suite.favorites.contains(SuiteData.favorite(kind,id));
                boolean selected=pinned||this==filters && id.equals(mod.toggles.filterSlot());
                if(!selected&&!hot&&i%2==1)ui.fill(r,0x0AFFFFFF);
                ui.listRow(r,selected,hot);
                if (sorting!=null && sorting.section==this) {
                    if (sorting.id.equals(id)) ui.fill(r,ROW);
                    if (i+offset==sorting.target) {
                        ui.fill(r,HOVER);
                        int line=entries.indexOf(sorting.id)<sorting.target?r.h()-1:0;
                        ui.fill(r.part(1,line,r.w()-2,1),ACCENT);
                    }
                }
                if (hot) {
                    String cmd="/"+Rules.command(verb,id);
                    String label=titleFor(id);
                    hint=(label.equals(id)?"":ui.clip(label,70)+"  ")+cmd+
                        (this==homes?"   Rechtsklick zum Löschen":"   Rechtsklick zum Umbenennen");
                }
                if(hot&&this!=filters)hint+=" · Umschalt+Klick "+(pinned?"lösen":"anheften");
                float scale=mod.settings.scale*0.01f;
                int y=r.y()+Math.max(0,Math.round((rowH-8*scale)/2f));
                int dx=4;
                if (this==filters) {
                    int side=Math.min(11,rowH-1);
                    ui.badge(r.part(dx,(rowH-side)/2,side,side),id,hot||selected);
                    dx+=side+4;
                } else if (this==homes) {
                    int side=Math.min(9,rowH-1);
                    ui.glyph(id.equalsIgnoreCase("bed")?Icon.BED:Icon.HOME,r.x()+dx,r.y()+(rowH-side)/2,side);
                    dx+=side+4;
                }
                ui.scaled(titleFor(id),r.x()+dx,y,r.w()-dx-2,hot||selected?HIGHLIGHT:LIST_TEXT,scale);
            }
            if (limit()>0) {
                if (ui.over(track)) ui.hand();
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
                if (items().isEmpty() && y>=box.y()+OverlayLayout.HEADER) {
                    if (this!=warps || !mod.warps.busy()) mod.submit(screen,this==homes?"homes":"warps");
                    return;
                }
            }
            for (int i=0;i<visible && i+offset<items().size();i++) if (row(i).has(x,y)) {
                String id=items().get(i+offset);
                if(this!=filters&&MacroInput.left(e)&&e.hasShiftDown()){
                    var favorites=mod.settings.suite.favorites;
                    String key=SuiteData.favorite(kind,id);
                    if(!favorites.add(key))favorites.remove(key);
                    rendered=null;offset=0;mod.save(mod.settings);return;
                }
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
            area=new Box(x,section.box.y(),133,81);
            input=area.part(5,25,123,20);
            cancel=area.control(5,60,60);
            ok=area.control(68,60,60);
            if (section!=homes || id.isEmpty()) {
                field=Ui.input(mod.settings.face.select(mc.font),input,id.isEmpty()?"":section.titleFor(id),"Name");
            }
        }

        void draw(Ui ui,GuiGraphicsExtractor g,int x,int y,float t) {
            boolean home=section==homes;
            String title=home?(field==null?(replace?"Hier ersetzen?":"Home löschen?"):"Home setzen"):
                (section==filters?"Slot "+id:"Warp-Name");
            ui.dialog(area,52);
            ui.heading(area.part(6,3,121,19),title);
            if (field==null) {
                ui.center(input,section.titleFor(target),TEXT);
                hint="/"+Rules.command(replace?"sethome":"delhome",target);
            } else {
                ui.dialogInput(input,true);
                field.extractRenderState(g,x,y,t);
                hint=home?"Name ohne Leerzeichen   Schließen zum Abbrechen":
                    "/"+Rules.command(section.verb,id)+"   Leeren setzt den Namen zurück";
                if (home && !field.getValue().isBlank() && !Rules.name(field.getValue().strip()))
                    hint="Erlaubt sind Buchstaben, Ziffern und _ . + -";
            }
            ui.button(cancel,"Schließen");
            ui.button(ok,field==null?(replace?"Ersetzen":"Löschen"):(home?"Setzen":"Speichern"));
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
