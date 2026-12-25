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
    private static final String[] TABS={"Allgemein","Filter","Warps","Sortierung","Inventare"};
    private static final int INVENTORIES=4, PER_PAGE=12;
    private static final int PAGES=Math.ceilDiv(InventoryKind.ALL.size(),PER_PAGE);
    private static final String[] SWITCHES={"Makros auf BlocksTal.de","Homes per Tab laden","Alle Warp-Seiten abrufen","Hinweise unter dem Inventar"};
    private final Screen parent;
    private final Inventarmakros mod;
    private final Settings draft;
    private final List<String> listedWarps;
    private int tab,offset,page,editing=-1;
    private Box card;
    private Links links;
    private ThemeMenu themes;
    private EditBox field;
    private String error="";
    private double wheel;
    private enum Slider {
        LIST("Listenschrift",100), CHAT("Chatschrift",100),
        LINES("Chatzeilen",Settings.DEFAULT_CHAT_LINES), OPACITY("Deckkraft",Settings.DEFAULT_OPACITY);
        final String label;
        final int normal;
        Slider(String label,int normal) { this.label=label; this.normal=normal; }

        int value(Settings cfg) {
            return switch (this) {
                case LIST -> cfg.scale;
                case CHAT -> cfg.chatScale;
                case LINES -> cfg.chatLines;
                case OPACITY -> cfg.opacity;
            };
        }
        double ratio(int value) {
            return switch (this) {
                case LIST, CHAT -> (value-50)/100.0;
                case LINES -> (value-1.0)/(Settings.MAX_CHAT_LINES-1);
                case OPACITY -> (value-20)/80.0;
            };
        }
        void set(Settings cfg,double ratio) {
            switch (this) {
                case LIST -> cfg.scale=Settings.slider(ratio);
                case CHAT -> cfg.chatScale=Settings.slider(ratio);
                case LINES -> cfg.chatLines=Settings.lineSlider(ratio);
                case OPACITY -> cfg.opacity=Settings.opacitySlider(ratio);
            }
        }
        void step(Settings cfg,int direction) { set(cfg,ratio(value(cfg)+direction*(this==LINES?1:5))); }
    }
    private Slider focused,dragging;

    ConfigScreen(Screen parent) {
        super(Component.literal("Kryn´s Makros"));
        this.parent=parent;
        this.mod=Inventarmakros.instance;
        draft=mod.config().copy();
        listedWarps=draft.listed(Settings.Kind.WARPS);
    }
    @Override protected void init() {
        card=new Box((width-304)/2,(height-222)/2,304,222);
        themes=null;
        links=new Links(card.part(163,193,63,21),card.part(228,193,21,21),card.part(251,193,21,21),card.part(274,193,21,21));
        stopEditing();
    }

    private Box tab(int i) { return card.part(8+58*i,25,56,18); }
    private Box hideHud() { return card.part(9,46,166,19); }
    private Box allOn() { return card.part(177,46,57,19); }
    private Box allOff() { return card.part(236,46,59,19); }
    private Box inventory(int i) { return card.part(9+144*(i%2),68+17*(i/2),142,16); }
    private Box previous() { return card.part(190,172,26,18); }
    private Box next() { return card.part(269,172,26,18); }
    private void turnPage(int change) { page=Math.clamp(page+change,0,PAGES-1); }
    private void drawInventories(Ui ui) {
        Box hud=hideHud();
        ui.fill(hud,ui.over(hud)?HOVER:ROW);
        ui.small("Spiel-HUD ausblenden (F1)",hud.x()+5,hud.y()+6,130,TEXT);
        ui.center(hud.part(135,0,31,19),draft.hideHud?"An":"Aus",draft.hideHud?ACCENT:MUTED);
        ui.button(allOn(),"Alle an",ACCENT);
        ui.button(allOff(),"Alle aus",TEXT);
        for (int i=0;i<PER_PAGE && page*PER_PAGE+i<InventoryKind.ALL.size();i++) {
            InventoryKind kind=InventoryKind.ALL.get(page*PER_PAGE+i);
            Box b=inventory(i);
            boolean on=draft.inventories.contains(kind);
            ui.fill(b,ui.over(b)?HOVER:ROW);
            ui.small(kind.label,b.x()+5,b.y()+5,106,on?TEXT:MUTED);
            ui.center(b.part(112,0,30,16),on?"An":"Aus",on?ACCENT:MUTED);
        }
        String status=draft.inventories.size()+" von "+InventoryKind.ALL.size()+" aktiv";
        ui.small(error.isEmpty()?status:error,card.x()+11,card.y()+178,176,error.isEmpty()?MUTED:RED);
        ui.button(previous(),"<",page>0?TEXT:BORDER);
        ui.center(card.part(216,172,53,18),(page+1)+" / "+PAGES,TEXT);
        ui.button(next(),">",page+1<PAGES?TEXT:BORDER);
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
    private Box reset(Settings.Kind kind) { return orderRow(kind).part(185,4,97,21); }
    private Box row(int i) { return card.part(8,51+20*i,274,19); }
    private Box toggle(int i) { return card.part(9,45+i*14,286,13); }
    private Box control(Slider s) { return card.part(9,115+s.ordinal()*15,286,14); }
    private Box track(Slider s) { return control(s).part(124,0,152,14); }
    private void adjust(double x) {
        Box bar=track(dragging);
        dragging.set(draft,(x-bar.x())/(bar.w()-1));
    }
    private void drawSlider(Ui ui,Slider s) {
        Box row=control(s),bar=track(s);
        int value=s.value(draft);
        ui.fill(row,ui.over(row)?HOVER:ROW);
        ui.fit(row.part(6,0,70,row.h()),s.label,TEXT,0.93f);
        ui.center(row.part(77,0,42,row.h()),s==Slider.LINES?Integer.toString(value):value+" %",focused==s?ACCENT:TEXT);
        int position=(int)Math.round(s.ratio(value)*(bar.w()-1));
        ui.fill(bar.part(0,6,bar.w(),2),BORDER);
        ui.fill(bar.part(0,6,position,2),ACCENT);
        int normal=(int)Math.round((bar.w()-1)*s.ratio(s.normal));
        ui.fill(bar.part(normal,4,1,6),MUTED);
        ui.fill(bar.part(position-2,2,5,10),focused==s||ui.over(row)?TEXT:ACCENT);
    }
    private Box save() { return card.part(8,193,74,21); }
    private Box cancel() { return card.part(85,193,74,21); }
    private Box up() { return card.part(284,51,14,18); }
    private Box down() { return card.part(284,152,14,18); }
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
        g.fill(0,0,width,height,0xFF101215);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta) {
        Theme preview=themes==null?draft.theme:themes.palette(draft.theme);
        Ui ui=new Ui(g,draft.face.select(font),themes==null?mx:-1,themes==null?my:-1,PANEL,preview);
        ui.frame(card,PANEL);
        ui.logo(card.x()+7,card.y()+2);
        ui.text("Kryn´s Makros",card.x()+31,card.y()+9,185,TEXT);
        ui.text("BlocksTal.de",card.x()+223,card.y()+9,78,MUTED);
        for (int i=0;i<TABS.length;i++) {
            ui.button(tab(i),TABS[i],i==tab?ACCENT:TEXT);
            if (i==tab) ui.fill(tab(i).part(0,17,tab(i).w(),1),ACCENT);
        }
        String info="Nur auf BlocksTal.de aktiv";
        if (tab==0) {
            boolean[] values={draft.enabled,draft.autoHomes,draft.autoPages,draft.hints};
            for (int i=0;i<SWITCHES.length;i++) {
                Box b=toggle(i);
                ui.fill(b,ui.over(b)?HOVER:ROW);
                ui.fit(b.part(6,0,225,b.h()),SWITCHES[i],TEXT,0.95f);
                ui.center(b.part(232,0,54,b.h()),values[i]?"An":"Aus",values[i]?ACCENT:MUTED);
            }
            Box choose=toggle(4);
            ui.fill(choose,ui.over(choose)?HOVER:ROW);
            ui.fit(choose.part(6,0,112,choose.h()),"Schriftart",TEXT,0.95f);
            MacroFonts.Face active=draft.face.effective();
            ui.center(choose.part(123,0,163,choose.h()),active.loaded?active.label:"Unicode",ACCENT);
            Slider previewSlider=focused;
            for (Slider s:Slider.values()) {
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
            ui.fill(sample,0xFF77969B);
            ui.fill(sample,draft.panelColor());
            ui.fit(sample.part(6,0,61,sample.h()),chatPreview?"Hallo!":"Basis",TEXT,scale);
            if (ui.over(choose)) info=draft.face.next()==active
                ? "Keine weitere Schrift verfügbar" : "Weiter zu "+draft.face.next().label;
            if (ui.over(control(Slider.OPACITY))) info="100 % = deckend";
            ui.fit(card.part(86,175,209,17),error.isEmpty()?info:error,error.isEmpty()?MUTED:RED,0.9f);
        } else if (tab==INVENTORIES) {
            drawInventories(ui);
        } else if (tab==3) {
            ui.small("Im Inventar mit gedrücktem Mausrad verschieben.",card.x()+11,card.y()+55,282,TEXT);
            for (Settings.Kind kind:Settings.Kind.values()) {
                Box b=orderRow(kind);
                boolean custom=draft.custom(kind);
                ui.fill(b,ROW);
                ui.text(kind.title,b.x()+6,b.y()+5,172,TEXT);
                String original=kind==Settings.Kind.FILTERS?"Slot 1 bis 9":"Serverreihenfolge";
                ui.small(custom?"Eigene Reihenfolge":original,b.x()+6,b.y()+17,172,custom?ACCENT:MUTED);
                if (custom) ui.button(reset(kind),"Zurücksetzen",ACCENT);
                else ui.center(reset(kind),"Standard",MUTED);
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
                    ui.fill(r,ui.over(r)?HOVER:ROW);
                    ui.text(tab==1?"Slot "+id:"/warp "+id,r.x()+5,r.y()+6,103,MUTED);
                    Box input=input(i);
                    ui.fill(input,INPUT);
                    if (i==editing) {
                        g.outline(input.x(),input.y(),input.w(),input.h(),ACCENT);
                        field.extractRenderState(g,mx,my,delta);
                    } else ui.text(draft.display(tab==1,id),input.x()+4,input.y()+5,152,TEXT);
                }
                if (count()>6) {
                    ui.button(up(),"▲",offset>0?TEXT:BORDER);
                    ui.button(down(),"▼",offset+6<count()?TEXT:BORDER);
                    ui.fill(card.part(290,73,2,75),BORDER);
                    int size=Math.max(6,75*6/count());
                    ui.fill(card.part(289,73+offset*(75-size)/(count()-6),4,size),ACCENT);
                }
                for (int i=0;i<6 && offset+i<count();i++) {
                    if (ui.over(row(i))) info="/"+Rules.command(tab==1?"filter":"warp",id(i+offset));
                }
            }
        }
        if (tab!=0 && tab!=INVENTORIES) ui.center(card.part(9,174,286,15),error.isEmpty()?info:error,error.isEmpty()?MUTED:RED);
        ui.button(save(),"Speichern",ACCENT);
        ui.button(cancel(),"Abbrechen",TEXT);
        ui.linkHint(ui.links(links,true),card.x()+card.w()/2,links.report().y()-2,286);
        if (themes!=null) {
            g.nextStratum();
            themes.draw(new Ui(g,draft.face.select(font),mx,my,PANEL,preview),width,height);
        } else if (ui.over(links.themes())) {
            Box tip=card.part(83,168,205,20);
            ui.rounded(tip,ROW);
            ui.center(tip,"Themes · "+draft.theme.label,ACCENT);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (!MacroInput.left(e)) return false;
        double x=e.x(),y=e.y();
        focused=dragging=null;
        if (themes!=null) {
            if (themes.click(x,y)) themes=null;
            return true;
        }
        if (links.themes().has(x,y)) {
            stopEditing();
            themes=new ThemeMenu(width,height,draft.theme,theme->{ draft.theme=theme; return true; });
            return true;
        }
        if (tab==0) for (Slider s:Slider.values()) if (control(s).has(x,y)) {
            focused=s;
            if (track(s).has(x,y)) { dragging=s; adjust(x); }
            return true;
        }
        if (editing>=0 && input(editing).has(x,y)) { field.mouseClicked(e,twice); return true; }
        stopEditing();
        for (int i=0;i<TABS.length;i++) if (tab(i).has(x,y)) {
            tab=i; offset=0; wheel=0; return true;
        }
        if (save().has(x,y)) {
            // A pending server reply may have arrived while this screen was open.
            draft.homes=new ArrayList<>(mod.config().homes);
            draft.warps=new ArrayList<>(mod.config().warps);
            if (mod.save(draft)) onClose();
            else error="Speichern fehlgeschlagen. Siehe Log.";
            return true;
        }
        if (cancel().has(x,y)) { onClose(); return true; }
        var url=links.at(x,y);
        if (url!=null) { ConfirmLinkScreen.confirmLinkNow(this,url,false); return true; }
        if (tab==0) {
            if (toggle(0).has(x,y)) draft.enabled=!draft.enabled;
            if (toggle(1).has(x,y)) draft.autoHomes=!draft.autoHomes;
            if (toggle(2).has(x,y)) draft.autoPages=!draft.autoPages;
            if (toggle(3).has(x,y)) draft.hints=!draft.hints;
            if (toggle(4).has(x,y)) draft.face=draft.face.next();
        } else if (tab==INVENTORIES) {
            clickInventories(x,y);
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
        if (dragging!=null && MacroInput.left(e)) { adjust(e.x()); return true; }
        return field!=null && field.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging!=null && MacroInput.left(e)) { adjust(e.x()); dragging=null; return true; }
        return field!=null && field.mouseReleased(e);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (themes!=null) return true;
        if (tab==0) for (Slider s:Slider.values()) if (control(s).has(x,y)) {
            focused=s;
            s.step(draft,(int)Math.signum(dy));
            return true;
        }
        if (tab==0 || tab==3 || !card.has(x,y)) return false;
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
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
