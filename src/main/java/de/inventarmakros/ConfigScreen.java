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
    private static final String[] TABS={"Allgemein","Filter","Warps"};
    private static final String[] SWITCHES={"Makros auf BlocksTal.de","Homes per Tab laden","Alle Warp-Seiten abrufen","Hinweise unter dem Inventar"};
    private final Screen parent;
    private final Inventarmakros mod;
    private final Settings draft;
    private int tab,offset,editing=-1;
    private Box card;
    private EditBox field;
    private String error="";
    private double wheel;

    ConfigScreen(Screen parent) {
        super(Component.literal("Inventarmakros"));
        this.parent=parent;
        this.mod=Inventarmakros.instance;
        draft=mod.config().copy();
    }
    @Override protected void init() {
        card=new Box((width-304)/2,(height-222)/2,304,222);
        stopEditing();
    }

    private Box tab(int i) { return card.part(8+97*i,25,94,18); }
    private Box row(int i) { return card.part(8,51+20*i,274,19); }
    private Box toggle(int i) { return card.part(9,53+i*27,286,23); }
    private Box save() { return card.part(8,193,96,21); }
    private Box cancel() { return card.part(109,193,94,21); }
    private Box donate() { return card.part(229,195,66,17); }
    private Box up() { return card.part(284,51,14,18); }
    private Box down() { return card.part(284,152,14,18); }
    private Box input(int i) { return row(i).part(112,1,160,17); }
    private int count() { return tab==1?9:draft.warps.size(); }
    private String id(int i) { return tab==1?Integer.toString(i+1):draft.warps.get(i); }

    private void stopEditing() {
        if (field!=null) field.setFocused(false);
        field=null; editing=-1;
    }

    private void edit(int i) {
        stopEditing();
        editing=i;
        boolean filter=tab==1;
        String id=id(offset+i);
        field=Ui.input(font,input(i),draft.display(filter,id),"Anzeigename");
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
        Ui ui=new Ui(g,font,mx,my);
        ui.frame(card,PANEL);
        ui.text("Inventarmakros",card.x()+9,card.y()+9,160,TEXT);
        ui.text("BlocksTal.de",card.x()+223,card.y()+9,78,MUTED);
        for (int i=0;i<TABS.length;i++) {
            ui.button(tab(i),TABS[i],i==tab?ACCENT:TEXT);
            if (i==tab) ui.fill(tab(i).part(0,17,94,1),ACCENT);
        }
        String info="Nur auf BlocksTal.de aktiv";
        if (tab==0) {
            boolean[] values={draft.enabled,draft.autoHomes,draft.autoPages,draft.hints};
            for (int i=0;i<SWITCHES.length;i++) {
                Box b=toggle(i);
                ui.fill(b,ui.over(b)?HOVER:ROW);
                ui.text(SWITCHES[i],b.x()+6,b.y()+8,225,TEXT);
                ui.center(b.part(232,0,54,b.h()),values[i]?"An":"Aus",values[i]?ACCENT:MUTED);
            }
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
        ui.text(error.isEmpty()?info:error,card.x()+10,card.y()+177,284,error.isEmpty()?MUTED:RED);
        ui.button(save(),"Speichern",ACCENT);
        ui.button(cancel(),"Abbrechen",TEXT);
        ui.button(donate(),"Spenden",MUTED);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        if (e.button()!=0) return false;
        double x=e.x(),y=e.y();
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
        if (donate().has(x,y)) { ConfirmLinkScreen.confirmLinkNow(this,Panel.DONATE,false); return true; }
        if (tab==0) {
            if (toggle(0).has(x,y)) draft.enabled=!draft.enabled;
            if (toggle(1).has(x,y)) draft.autoHomes=!draft.autoHomes;
            if (toggle(2).has(x,y)) draft.autoPages=!draft.autoPages;
            if (toggle(3).has(x,y)) draft.hints=!draft.hints;
        } else {
            if (up().has(x,y)) scroll(-1);
            if (down().has(x,y)) scroll(1);
            for (int i=0;i<6 && offset+i<count();i++) if (row(i).has(x,y)) { edit(i); break; }
        }
        return true;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        return field!=null && field.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) {
        return field!=null && field.mouseReleased(e);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (tab==0 || !card.has(x,y)) return false;
        wheel+=dy;
        int n=(int)wheel;
        wheel-=n;
        if (n!=0) scroll(-n);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent key) {
        if (field==null) return super.keyPressed(key);
        if (key.isConfirmation() || key.isEscape()) stopEditing();
        else field.keyPressed(key);
        return true;
    }
    @Override public boolean charTyped(CharacterEvent e) { return field!=null && field.charTyped(e); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
}
