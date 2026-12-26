package de.inventarmakros;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import static de.inventarmakros.Ui.*;

final class ConfigScreen extends Screen {
    private static final String[] TABS={"Allgemein","Filter","Warps","Sortierung","Inventare","mcMMO","Phoenix"};
    private static final int INVENTORIES=4, MCMMO=5, PHOENIX=6, PER_PAGE=12;
    private static final int PAGES=Math.ceilDiv(InventoryKind.ALL.size(),PER_PAGE);
    private static final String[] SWITCHES={"Makros auf BlocksTal.de","Homes per Tab laden","Alle Warp-Seiten abrufen","Hinweise unter dem Inventar"};
    private final Screen parent;
    private final Runnable returnToInventory;
    private Box themeButton(){return returnToInventory==null?links.themes():card.control(221,201,74);}
    private final Inventarmakros mod;
    private final Settings draft;
    private final List<String> listedWarps;
    private int tab,offset,page,editing=-1;
    private Box card;
    private Links links;
    private ThemeMenu themes;
    private McMmoEditor placement;
    private Dashboard dashboard;
    private Box updateSwitch(){return card.control(122,6,82);}
    private Box hudEdit(){return card.control(208,6,87);}
    private EditBox field;
    private String error="";
    private double wheel;
    private enum Slider {
        LIST("Listenschrift",100), CHAT("Chatschrift",100),
        LINES("Chatzeilen",Settings.DEFAULT_CHAT_LINES), OPACITY("Deckkraft",Settings.DEFAULT_OPACITY),
        WEATHER("Regen & Schnee",100),
        MC_SIZE("HUD-Größe",Settings.DEFAULT_HUD_SCALE), MC_ALPHA("HUD-Deckkraft",Settings.DEFAULT_HUD_OPACITY);
        static final List<Slider> GENERAL=List.of(LIST,CHAT,LINES,OPACITY,WEATHER);
        static final List<Slider> HUD=List.of(MC_SIZE,MC_ALPHA);
        final String label;
        final int normal;
        Slider(String label,int normal) { this.label=label; this.normal=normal; }

        int value(Settings cfg) {
            return switch (this) {
                case LIST -> cfg.scale;
                case CHAT -> cfg.chatScale;
                case LINES -> cfg.chatLines;
                case OPACITY -> cfg.opacity;
                case WEATHER -> cfg.weatherSize;
                case MC_SIZE -> cfg.mcScale;
                case MC_ALPHA -> cfg.mcOpacity;
            };
        }
        double ratio(int value) {
            return switch (this) {
                case LIST, CHAT, MC_SIZE -> (value-50)/100.0;
                case LINES -> (value-1.0)/(Settings.MAX_CHAT_LINES-1);
                case OPACITY, MC_ALPHA -> (value-20)/80.0;
                case WEATHER -> value/100.0;
            };
        }
        void set(Settings cfg,double ratio) {
            switch (this) {
                case LIST -> cfg.scale=Settings.slider(ratio);
                case CHAT -> cfg.chatScale=Settings.slider(ratio);
                case LINES -> cfg.chatLines=Settings.lineSlider(ratio);
                case OPACITY -> cfg.opacity=Settings.opacitySlider(ratio);
                case WEATHER -> cfg.weatherSize=Settings.weatherSlider(ratio);
                case MC_SIZE -> cfg.mcScale=Settings.slider(ratio);
                case MC_ALPHA -> cfg.mcOpacity=Settings.opacitySlider(ratio);
            }
        }
        void step(Settings cfg,int direction) { set(cfg,ratio(value(cfg)+direction*(this==LINES?1:5))); }
    }
    private Slider focused,dragging;

    ConfigScreen(Screen parent) { this(parent,null); }

    ConfigScreen(Screen parent,Runnable returnToInventory) {
        super(Component.literal("Kryn´s Makros"));
        this.returnToInventory=returnToInventory;
        this.parent=parent;
        this.mod=Inventarmakros.instance;
        draft=mod.config().copy();
        listedWarps=draft.listed(Settings.Kind.WARPS);
    }
    @Override protected void init() {
        card=new Box((width-304)/2,(height-222)/2,304,222);
        themes=null;
        if (placement!=null) placement.resize(width,height);
        links=new Links(card.control(163,201,63),card.control(228,201,21),card.control(251,201,21),card.control(274,201,21));
        stopEditing();
    }

    private Box tab(int i) {
        int start=i*288/TABS.length;
        return card.control(9+start,26,(i+1)*288/TABS.length-start-GAP);
    }

    private void drawPhoenix(Ui ui) {
        var d=draft.suite;
        ui.setting(toggle(0),"Phoenix anzeigen und teilen",d.phoenix);
        ui.logo(card.x()+10,card.y()+67);
        ui.heading(card.part(35,67,256,20),d.phoenix?"Gegenseitige Erkennung":"Phoenix ausgeschaltet");
        ui.fill(card.part(9,102,286,1),BORDER);
        ui.small("Nur wer den Phoenix aktiviert, sieht andere Teilnehmer und wird erkannt.",card.x()+11,card.y()+110,282,TEXT);
        ui.small("Krynlis betreibt server.blame-two.de. Der Dienst sieht deine IP,",card.x()+11,card.y()+123,282,MUTED);
        ui.small("eine tägliche Kennung aus deiner UUID und eine Sitzungskennung.",card.x()+11,card.y()+135,282,MUTED);
        ui.small("Der Eintrag gilt 12 Minuten ab der letzten Meldung.",card.x()+11,card.y()+147,282,MUTED);
        ui.small("Du kannst das Teilen hier jederzeit wieder ausschalten.",card.x()+11,card.y()+159,282,MUTED);
    }
    private Box mmo(int index) {
        return index==3||index==5?card.control(index==3?9:153,98,142):card.control(index==2 || index==4?153:9,
            index==0 || index==4?47:64,142);
    }
    private Box ordering(Settings.SkillOrder order) { return card.control(9+order.ordinal()*58,81,54); }
    private Box moveHud() { return card.control(9,177,116); }
    private Box hudPreview() { return card.part(132,146,163,45); }
    private void drawMmo(GuiGraphicsExtractor g,Ui ui) {
        ui.setting(mmo(0),"Skill-Level im Spiel",draft.mcLevels);
        ui.setting(mmo(1),"Abklingzeiten im Spiel",draft.mcCooldowns);
        ui.setting(mmo(4),"XP-Balken",draft.mcXp);
        ui.setting(mmo(2),"Automatisch abfragen",draft.mcAuto);
        for (var order:Settings.SkillOrder.values()) ui.choice(ordering(order),order.label,draft.mcOrder==order);
        ui.setting(mmo(3),"Sidebar lokal ausblenden",draft.hideServerSidebar);
        ui.setting(mmo(5),"Startabgleich",draft.joinSync);
        ui.fill(card.part(9,113,286,1),BORDER);
        for (Slider slider:sliders()) drawSlider(ui,slider);
        McMmoHud.preview(g,ui,draft,hudPreview());
        if (ui.over(hudPreview())) ui.hand();
        ui.fit(card.part(14,147,113,13),"Vorschau",ACCENT,TITLE);
        ui.fit(card.part(14,161,113,12),error.isEmpty()?"Zum Verschieben ziehen":error,error.isEmpty()?MUTED:RED,BODY);
        ui.button(moveHud(),"Position ändern");
    }
    private Box hideHud() { return card.control(9,46,166); }
    private Box allOn() { return card.control(177,46,57); }
    private Box allOff() { return card.control(236,46,59); }
    private Box inventory(int i) { return card.control(9+144*(i%2),68+17*(i/2),142); }
    private Box previous() { return card.control(190,175,26); }
    private Box next() { return card.control(269,175,26); }
    private void turnPage(int change) { page=Math.clamp(page+change,0,PAGES-1); }
    private void drawInventories(Ui ui) {
        ui.setting(hideHud(),"Spiel-HUD ausblenden (F1)",draft.hideHud);
        ui.fill(card.part(9,63,286,1),BORDER);
        ui.button(allOn(),"Alle an");
        ui.button(allOff(),"Alle aus");
        for (int i=0;i<PER_PAGE && page*PER_PAGE+i<InventoryKind.ALL.size();i++) {
            InventoryKind kind=InventoryKind.ALL.get(page*PER_PAGE+i);
            ui.setting(inventory(i),kind.label,draft.inventories.contains(kind));
        }
        String status=draft.inventories.size()+" von "+InventoryKind.ALL.size()+" aktiv";
        ui.small(error.isEmpty()?status:error,card.x()+11,card.y()+178,176,error.isEmpty()?MUTED:RED);
        ui.button(previous(),"‹",page>0);
        ui.caption(card.control(216,175,53),(page+1)+" / "+PAGES,TEXT);
        ui.button(next(),"›",page+1<PAGES);
    }

    private void clickInventories(double x,double y) {
        if (hideHud().has(x,y)) draft.hideHud=!draft.hideHud;
        else if (allOn().has(x,y)) draft.inventories.addAll(InventoryKind.ALL);
        else if (allOff().has(x,y)) draft.inventories.clear();
        else if (previous().has(x,y)) turnPage(-1);
        else if (next().has(x,y)) turnPage(1);
        else for (int i=0;i<PER_PAGE && page*PER_PAGE+i<InventoryKind.ALL.size();i++) {
            if (!inventory(i).has(x,y)) continue;
            InventoryKind kind=InventoryKind.ALL.get(page*PER_PAGE+i);
            if (!draft.inventories.remove(kind)) draft.inventories.add(kind);
            return;
        }
    }
    private Box orderRow(Settings.Kind kind) { return card.part(9,74+32*kind.ordinal(),286,29); }
    private Box reset(Settings.Kind kind) { return orderRow(kind).control(185,8,97); }
    private Box row(int i) { return card.part(8,51+20*i,274,19); }
    private Box toggle(int i) { return card.control(9,45+i*(BUTTON_H+GAP),i==2||i==3?176:286); }
    private Box timestampSwitch() { return card.control(188,45+2*(BUTTON_H+GAP),107); }
    private Box motionSwitch() { return card.control(188,45+3*(BUTTON_H+GAP),107); }
    private List<Slider> sliders() {
        return switch (tab) {
            case 0 -> Slider.GENERAL;
            case MCMMO -> Slider.HUD;
            default -> List.of();
        };
    }
    private Box control(Slider s) {
        int step=tab==0?12:15;
        return card.part(9,115+sliders().indexOf(s)*step,286,Math.min(step,14));
    }
    private Box track(Slider s) {
        Box row=control(s);
        return row.part(124,0,152,row.h());
    }
    private void adjust(double x) {
        Box bar=track(dragging);
        dragging.set(draft,(x-bar.x())/(bar.w()-1));
    }
    private void drawSlider(Ui ui,Slider s) {
        Box row=control(s),bar=track(s);
        int value=s.value(draft);
        ui.fit(row.part(6,0,70,row.h()),s.label,TEXT,BODY);
        String label=s==Slider.LINES?Integer.toString(value):value+" %";
        if(s==Slider.WEATHER)label=switch(value){case 0 -> "Aus"; case 100 -> "Vanilla"; default -> label;};
        ui.caption(row.part(77,0,42,row.h()),label,focused==s?ACCENT:TEXT);
        int position=(int)Math.round(s.ratio(value)*(bar.w()-1));
        int normal=(int)Math.round((bar.w()-1)*s.ratio(s.normal));
        ui.fill(bar.part(normal,bar.h()/2-3,1,6),MUTED);
        ui.slider(bar,bar.x(),bar.x()+bar.w()-1,bar.x()+position,focused==s || ui.over(row));
    }
    private Box save() { return card.control(8,201,74); }
    private Box cancel() { return card.control(85,201,74); }
    private Box up() { return card.control(284,54,14); }
    private Box down() { return card.control(284,155,14); }
    private Box input(int i) { return row(i).part(112,1,160,17); }
    private int count() { return tab==1?9:listedWarps.size(); }
    private String id(int i) { return tab==1?Integer.toString(i+1):listedWarps.get(i); }

    private void stopEditing() {
        if (field!=null) field.setFocused(false);
        field=null; editing=-1;
    }

    private void edit(int i) {
        stopEditing();
        editing=i;
        boolean filter=tab==1;
        String id=id(offset+i);
        field=Ui.input(draft.face.select(font),input(i),draft.display(filter,id),"Anzeigename");
        field.setResponder(value -> draft.rename(filter,id,value));
    }
    private void scroll(int steps) {
        stopEditing();
        offset=Math.clamp(offset+steps,0,Math.max(0,count()-6));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (placement==null) g.fill(0,0,width,height,0xFF101215);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        Theme preview=themes==null?draft.theme:themes.palette(draft.theme);
        Ui ui=new Ui(g,draft.face.select(font),themes==null?mx:-1,themes==null?my:-1,PANEL,preview);
        if(dashboard!=null){dashboard.draw(g,ui,mx,my,Inventarmakros.now());return;}
        if (placement!=null) {
            if (minecraft.level==null) g.fillGradient(0,0,width,height,0xFF37424A,0xFF172027);
            else g.fill(0,0,width,height,0x40000000);
            placement.draw(g,ui);
            return;
        }
        ui.dialog(card,194);
        ui.logo(card.x()+7,card.y()+2);
        ui.heading(card.part(31,2,88,20),"Kryn´s Makros 2.0");
        ui.setting(updateSwitch(),"Updates",draft.updates);
        ui.button(hudEdit(),"HUD bearbeiten");
        for (int i=0;i<TABS.length;i++) ui.choice(tab(i),TABS[i],i==tab);
        String info="Nur auf BlocksTal.de aktiv";
        if (tab==0) {
            boolean[] values={draft.enabled,draft.autoHomes,draft.autoPages,draft.hints};
            for (int i=0;i<SWITCHES.length;i++) ui.setting(toggle(i),SWITCHES[i],values[i]);
            ui.setting(motionSwitch(),"Animationen",draft.animations);
            ui.setting(timestampSwitch(),"Zeitstempel",draft.chatTimestamps);
            Box choose=toggle(4);
            ui.buttonBase(choose);
            ui.fit(choose.part(5,0,112,choose.h()),"Schriftart",TEXT,BODY);
            MacroFonts.Face active=draft.face.effective();
            ui.caption(choose.part(165,0,115,choose.h()),active.loaded?active.label:"Unicode",TEXT);
            Slider previewSlider=focused;
            for (Slider s:sliders()) {
                drawSlider(ui,s);
                if (ui.over(control(s))) previewSlider=s;
            }
            if (dragging!=null) previewSlider=dragging;
            boolean chatPreview=previewSlider==Slider.CHAT || previewSlider==Slider.LINES;
            float scale=draft.scale*0.01f;
            info=draft.travelRows(height)+" Warps sichtbar";
            if (chatPreview) {
                var layout=OverlayLayout.of(width,176);
                var chat=layout.chat(height,layout.controls(width,height,draft).chatTop(),draft);
                scale=chat.textScale();
                info=chat.rows()<draft.chatLines
                    ? "Hier passen "+chat.rows()+" von "+draft.chatLines+" Zeilen"
                    : chat.rows()==1?"1 Chatzeile sichtbar":chat.rows()+" Chatzeilen sichtbar";
            }
            Box sample=card.part(9,175,69,17);
            ui.rounded(sample,0xFF77969B);
            ui.rounded(sample,draft.panelColor());
            ui.fit(sample.part(6,0,61,sample.h()),chatPreview?"Hallo!":"Basis",TEXT,scale);
            if (ui.over(choose)) info=draft.face.next()==active
                ? "Keine weitere Schrift verfügbar" : "Weiter zu "+draft.face.next().label;
            if (ui.over(control(Slider.OPACITY))) info="100 % = deckend";
            else if (previewSlider==Slider.WEATHER && !ui.over(choose)) info="Größe · Aus bis Vanilla · nur lokal";
            ui.fit(card.part(86,175,209,17),error.isEmpty()?info:error,error.isEmpty()?MUTED:RED,0.9f);
        } else if (tab==INVENTORIES) {
            drawInventories(ui);
        } else if (tab==MCMMO) {
            drawMmo(g,ui);
        } else if (tab==PHOENIX) {
            drawPhoenix(ui);
            info=mod.active()?"Aktuelle Verbindung · "+PhoenixTab.status():"Nur auf BlocksTal.de aktiv";
        } else if (tab==3) {
            ui.small("Im Inventar mit gedrücktem Mausrad verschieben.",card.x()+11,card.y()+55,282,TEXT);
            for (Settings.Kind kind:Settings.Kind.values()) {
                Box b=orderRow(kind);
                boolean custom=draft.custom(kind);
                ui.rounded(b,ROW);
                ui.heading(b.part(6,1,172,14),kind.title);
                String original=kind==Settings.Kind.FILTERS?"Slot 1 bis 9":"Serverreihenfolge";
                ui.small(custom?"Eigene Reihenfolge":original,b.x()+6,b.y()+17,172,custom?ACCENT:MUTED);
                if (custom) ui.button(reset(kind),"Zurücksetzen");
                else ui.caption(reset(kind),"Standard",MUTED);
            }
            info="Anzeigenamen bleiben erhalten.";
        } else {
            info="Name anklicken zum Bearbeiten. Leer = Standard";
            if (count()==0) {
                ui.center(card.part(6,87,292,16),"Noch keine Warps gespeichert",TEXT);
                ui.center(card.part(6,106,292,16),"Gib auf BlocksTal.de /warps ein.",MUTED);
                info="";
            } else {
                for (int i=0;i<6 && offset+i<count();i++) {
                    Box r=row(i);
                    String id=id(offset+i);
                    ui.listRow(r,i==editing,ui.over(r));
                    ui.fit(r.part(5,0,103,r.h()),tab==1?"Slot "+id:"/warp "+id,MUTED,BODY);
                    Box input=input(i);
                    ui.dialogInput(input,i==editing);
                    if (i==editing) {
                        field.extractRenderState(g,mx,my,delta);
                    } else ui.fit(input.part(4,0,152,input.h()),draft.display(tab==1,id),TEXT,BODY);
                }
                if (count()>6) {
                    ui.button(up(),"▲",offset>0);
                    ui.button(down(),"▼",offset+6<count());
                    ui.fill(card.part(290,73,2,75),BORDER);
                    int size=Math.max(6,75*6/count());
                    ui.fill(card.part(289,73+offset*(75-size)/(count()-6),4,size),ACCENT);
                }
                for (int i=0;i<6 && offset+i<count();i++) {
                    if (ui.over(row(i))) info="/"+Rules.command(tab==1?"filter":"warp",id(i+offset));
                }
            }
        }
        if (tab!=0 && tab!=INVENTORIES && tab!=MCMMO) ui.caption(card.part(9,174,286,15),error.isEmpty()?info:error,error.isEmpty()?MUTED:RED);
        ui.button(save(),"Speichern");
        ui.button(cancel(),"Abbrechen");
        if(returnToInventory==null)ui.linkHint(ui.links(links,true),card.x()+card.w()/2,links.report().y()-2,286);
        else ui.button(themeButton(),"Themes");
        if (themes!=null) {
            g.nextStratum();
            themes.draw(new Ui(g,draft.face.select(font),mx,my,PANEL,preview),width,height);
        } else if (ui.over(themeButton())) {
            Box tip=card.part(83,168,205,20);
            ui.rounded(tip,ROW);
            ui.center(tip,"Themes · "+draft.theme.label,ACCENT);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (!MacroInput.left(e)) return false;
        double x=e.x(),y=e.y();
        focused=dragging=null;
        if(dashboard!=null){if(dashboard.click(x,y))dashboard=null;return true;}
        if(placement==null&&themes==null&&updateSwitch().has(x,y)){
            stopEditing();draft.updates=!draft.updates;return true;
        }
        if(placement==null&&themes==null&&hudEdit().has(x,y)){
            stopEditing();dashboard=new Dashboard(mod,draft,true);return true;
        }
        if (placement!=null) {
            if (placement.click(x,y)) placement=null;
            return true;
        }
        if (themes!=null) {
            if (themes.click(x,y)) themes=null;
            return true;
        }
        if (themeButton().has(x,y)) {
            stopEditing();
            themes=new ThemeMenu(width,height,draft.theme,theme->{ draft.theme=theme; return true; });
            return true;
        }
        for (Slider s:sliders()) if (control(s).has(x,y)) {
            focused=s;
            if (track(s).has(x,y)) { dragging=s; adjust(x); }
            return true;
        }
        if (editing>=0 && input(editing).has(x,y)) { field.mouseClicked(e,twice); return true; }
        stopEditing();
        for (int i=0;i<TABS.length;i++) if (tab(i).has(x,y)) {
            tab=i; offset=0; wheel=0; focused=null; return true;
        }
        if (save().has(x,y)) {
            // A pending server reply may have arrived while this screen was open.
            draft.homes=new ArrayList<>(mod.config().homes);
            draft.warps=new ArrayList<>(mod.config().warps);
            draft.skillLevels=new LinkedHashMap<>(mod.config().skillLevels);
            draft.skillProgress=new LinkedHashMap<>(mod.config().skillProgress);
            draft.skillXp=new LinkedHashMap<>(mod.config().skillXp);
            var latest=mod.config().copy().suite;
            latest.layouts=draft.suite.layouts;
            latest.phoenix=draft.suite.phoenix;
            latest.phoenixChoice=draft.suite.phoenixChoice;
            draft.suite=latest;
            if (mod.save(draft)) onClose();
            else error="Speichern fehlgeschlagen. Siehe Log.";
            return true;
        }
        if (cancel().has(x,y)) { onClose(); return true; }
        var url=returnToInventory==null?links.at(x,y):null;
        if (url!=null) { ConfirmLinkScreen.confirmLinkNow(this,url,false); return true; }
        if (tab==0) {
            if (toggle(0).has(x,y)) draft.enabled=!draft.enabled;
            if (toggle(1).has(x,y)) draft.autoHomes=!draft.autoHomes;
            if (toggle(2).has(x,y)) draft.autoPages=!draft.autoPages;
            if (toggle(3).has(x,y)) draft.hints=!draft.hints;
            if (motionSwitch().has(x,y)) draft.animations=!draft.animations;
            if (timestampSwitch().has(x,y)) draft.chatTimestamps=!draft.chatTimestamps;
            if (toggle(4).has(x,y)) draft.face=draft.face.next();
        } else if (tab==INVENTORIES) {
            clickInventories(x,y);
        } else if (tab==PHOENIX) {
            if(toggle(0).has(x,y))draft.suite.sharePhoenix(!draft.suite.phoenix);
        } else if (tab==MCMMO) {
            if (mmo(0).has(x,y)) draft.mcLevels=!draft.mcLevels;
            if (mmo(1).has(x,y)) draft.mcCooldowns=!draft.mcCooldowns;
            if (mmo(2).has(x,y)) draft.mcAuto=!draft.mcAuto;
            if (mmo(3).has(x,y)) draft.hideServerSidebar=!draft.hideServerSidebar;
            if (mmo(5).has(x,y)) draft.joinSync=!draft.joinSync;
            if (mmo(4).has(x,y)) draft.mcXp=!draft.mcXp;
            for (var order:Settings.SkillOrder.values()) if (ordering(order).has(x,y)) draft.mcOrder=order;
            if (moveHud().has(x,y) || hudPreview().has(x,y)) {
                placement=new McMmoEditor(draft,mod.mmo.data,mod.mmo.defaultTop(minecraft),
                    width,height,Inventarmakros.now(),hudPreview().has(x,y));
            }
        } else if (tab==3) {
            for (Settings.Kind kind:Settings.Kind.values()) if (reset(kind).has(x,y)) draft.reset(kind);
        } else {
            if (up().has(x,y)) scroll(-1);
            if (down().has(x,y)) scroll(1);
            for (int i=0;i<6 && offset+i<count();i++) if (row(i).has(x,y)) { edit(i); break; }
        }
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if(dashboard!=null){dashboard.drag(e.x(),e.y());return true;}
        if (placement!=null) {
            if (MacroInput.left(e)) placement.drag(e.x(),e.y());
            return true;
        }
        if (dragging!=null && MacroInput.left(e)) { adjust(e.x()); return true; }
        return field!=null && field.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if(dashboard!=null){dashboard.release();return true;}
        if (placement!=null) {
            if (MacroInput.left(e)) placement.release(e.x(),e.y());
            return true;
        }
        if (dragging!=null && MacroInput.left(e)) { adjust(e.x()); dragging=null; return true; }
        return field!=null && field.mouseReleased(e);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (dashboard!=null || themes!=null || placement!=null) return true;
        for (Slider s:sliders()) if (control(s).has(x,y)) {
            focused=s;
            s.step(draft,(int)Math.signum(dy));
            return true;
        }
        if (tab==0 || tab==3 || tab==MCMMO || tab==PHOENIX || !card.has(x,y)) return false;
        wheel+=dy;
        int n=(int)wheel;
        wheel-=n;
        if (n!=0) {
            if (tab==INVENTORIES) turnPage(-Integer.signum(n));
            else scroll(-n);
        }
        return true;
    }
    @Override public boolean keyPressed(KeyEvent key) {
        if(dashboard!=null){if(key.isEscape()||key.isConfirmation())dashboard=null;return true;}
        if (placement!=null) {
            if (placement.key(key)) placement=null;
            return true;
        }
        if (themes!=null) {
            if (themes.key(key)) themes=null;
            return true;
        }
        if (tab==INVENTORIES && (key.isLeft() || key.isRight())) {
            turnPage(key.isLeft()?-1:1);
            return true;
        }
        if (focused!=null && (key.isLeft() || key.isRight())) {
            focused.step(draft,key.isLeft()?-1:1);
            return true;
        }
        if (field==null) return super.keyPressed(key);
        if (key.isConfirmation() || key.isEscape()) stopEditing();
        else field.keyPressed(key);
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) { return field!=null && field.charTyped(e); }
    @Override public void onClose() {
        stopEditing();
        if(returnToInventory!=null)returnToInventory.run();
        else minecraft.gui.setScreen(parent);
    }
}
