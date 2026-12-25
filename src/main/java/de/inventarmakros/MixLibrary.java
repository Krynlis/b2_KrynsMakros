package de.inventarmakros;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import static de.inventarmakros.Ui.*;

/** Modal profile picker. Only commit a modified settings copy after explicit user action. */
final class MixLibrary {
    private enum View { EDIT, LIST, SAVE_AS, RENAME, DELETE, UNSAVED }
    private static final int ROWS=6;
    private final Inventarmakros mod;
    private final Screen screen;
    private final Box area,dialog;
    private final Map<String,Integer> draft;
    private final Consumer<Map<String,Integer>> reload;
    private View view=View.EDIT;
    private String name,target="",error="";
    private EditBox field;
    private List<String> names=List.of();
    private boolean quick,afterSaveList;
    private int offset;
    private double wheel;

    MixLibrary(Inventarmakros mod,Screen screen,Box area,Map<String,Integer> draft,
               Consumer<Map<String,Integer>> reload,boolean quick) {
        this.mod=mod;
        this.screen=screen;
        this.area=area;
        this.draft=draft;
        this.reload=reload;
        this.quick=quick;
        dialog=area.part((area.w()-288)/2,61,288,106);
        name=mod.settings.mixes.selected();
        if (quick) list();
    }

    boolean open() { return view!=View.EDIT; }
    String name() { return name; }
    String error() { return error; }
    void clearError() { error=""; }
    boolean dirty() { return !draft.equals(mod.settings.mixes.recipe(name)); }
    private Box create() { return area.part(area.w()-77,7,69,18); }
    private Box back() { return area.part(8,201,76,19); }
    private Box page(int direction) { return area.part(area.w()-(direction<0?86:29),201,21,19); }
    private Box row(int i) { return area.part(8,44+23*i,area.w()-20,21); }
    private Box rename(int i) { return row(i).part(area.w()-140,2,68,17); }
    private Box delete(int i) { return row(i).part(area.w()-70,2,48,17); }
    private Box input() { return dialog.part(10,27,268,22); }
    private Box cancel() { return dialog.part(10,76,80,20); }
    private Box discard() { return dialog.part(99,76,84,20); }
    private Box confirm() { return dialog.part(192,76,86,20); }

    private void list() {
        releaseField();
        view=View.LIST;
        names=mod.settings.mixes.names();
        offset=Math.clamp(names.indexOf(mod.settings.mixes.selected())-2,0,Math.max(0,names.size()-ROWS));
        wheel=0;
        error="";
    }
    private void load(String selected) {
        name=selected;
        reload.accept(mod.settings.mixes.recipe(name));
        error="";
    }
    void releaseField() {
        Ui.releaseInput(screen,field);
        field=null;
    }
    private void askName(View kind,String original) {
        view=kind;
        target=original;
        error="";
        field=Ui.input(mod.settings.face.select(Minecraft.getInstance().font),input(),original,"Name der Mischung");
        field.setMaxLength(40);
        field.setCursorPosition(original.length());
        field.setHighlightPos(0);
        field.setResponder(text->error="");
    }
    private boolean cancelAction() {
        releaseField();
        error="";
        if (view==View.RENAME || view==View.DELETE) view=View.LIST;
        else if (view==View.LIST && quick) return true;
        else view=View.EDIT;
        return false;
    }

    // The editor and the picker both use true to mean "return to the inventory".
    boolean leave(boolean toList) {
        afterSaveList=toList;
        if (dirty()) { error=""; view=View.UNSAVED; return false; }
        if (toList) list();
        return !toList;
    }
    boolean save(boolean asCopy) {
        afterSaveList=false;
        if (!asCopy && !dirty()) return true;
        return saveDraft(asCopy);
    }
    private boolean saveDraft(boolean asCopy) {
        if (!new MixPlan(draft).ready()) return false;
        if (asCopy || name.isEmpty()) { askName(View.SAVE_AS,""); return false; }
        return store(mixes->mixes.update(draft),"Mischung gespeichert");
    }
    private boolean store(Consumer<MixProfiles> change,String message) {
        Settings next=mod.settings.copy();
        try {
            change.accept(next.mixes);
        } catch (IllegalArgumentException ex) {
            error=ex.getMessage();
            return false;
        }
        if (!mod.save(next)) { error="Speichern fehlgeschlagen."; return false; }
        releaseField();
        if (message!=null) mod.mix.changedRecipe(message);
        load(next.mixes.selected());
        if (view==View.RENAME || view==View.DELETE || afterSaveList) {
            afterSaveList=false;
            list();
            return false;
        }
        view=View.EDIT;
        return true;
    }
    private boolean confirmAction() {
        return switch (view) {
            case SAVE_AS -> store(m->m.create(field.getValue(),draft),"Mischung gespeichert");
            case RENAME -> store(m->m.rename(target,field.getValue()),null);
            case DELETE -> store(m->m.delete(target),
                target.equals(mod.settings.mixes.selected())?"Mischung gelöscht":null);
            case UNSAVED -> saveDraft(false);
            default -> false;
        };
    }

    void scroll(double delta) {
        if (view!=View.LIST) return;
        wheel+=delta;
        int n=(int)wheel;
        wheel-=n;
        offset=Math.clamp(offset-n,0,Math.max(0,names.size()-ROWS));
    }
    void character(CharacterEvent event) { if (field!=null) field.charTyped(event); }
    void drag(MouseButtonEvent e,double dx,double dy) { if (field!=null) field.mouseDragged(e,dx,dy); }
    void release(MouseButtonEvent e) { if (field!=null) field.mouseReleased(e); }
    boolean key(KeyEvent event) {
        if (event.isEscape()) return cancelAction();
        if (field!=null) {
            if (event.isConfirmation()) return confirmAction();
            field.keyPressed(event);
        } else if (event.isUp() || event.isDown()) scroll(event.isUp()?1:-1);
        return false;
    }
    boolean click(MouseButtonEvent event) {
        double x=event.x(),y=event.y();
        if (view!=View.LIST) {
            if (field!=null && input().has(x,y)) field.mouseClicked(event,false);
            if (cancel().has(x,y)) return cancelAction();
            if (confirm().has(x,y)) return confirmAction();
            if (view==View.UNSAVED && discard().has(x,y)) {
                if (!afterSaveList) return true;
                load(mod.settings.mixes.selected());
                afterSaveList=false;
                list();
            }
            return false;
        }
        if (back().has(x,y)) return cancelAction();
        if (create().has(x,y)) {
            quick=false;
            load("");
            view=View.EDIT;
            return false;
        }
        for (int d:new int[]{-1,1}) if (page(d).has(x,y)) scroll(-d*ROWS);
        for (int i=0;i<ROWS && offset+i<names.size();i++) {
            if (!row(i).has(x,y)) continue;
            target=names.get(offset+i);
            if (rename(i).has(x,y)) askName(View.RENAME,target);
            else if (delete(i).has(x,y)) { view=View.DELETE; error=""; }
            else if (x<rename(i).x()) {
                if (target.equals(mod.settings.mixes.selected())) {
                    load(target);
                    view=View.EDIT;
                    return quick;
                }
                afterSaveList=false;
                return store(m->m.select(target),"Mischung gewählt") && quick;
            }
            break;
        }
        return false;
    }

    void draw(Ui ui,GuiGraphicsExtractor g,int mx,int my,float delta) {
        if (view==View.LIST) {
            ui.rounded(area,0xFF192128);
            ui.heading(area.part(10,6,180,20),"Mischungen · "+names.size());
            ui.button(create(),"+ Neu",ACCENT);
            ui.fit(area.part(10,26,area.w()-20,15),"Name anklicken zum Wechseln · Der Hotbar-Slot bleibt gleich.",MUTED,0.76f);
            if (names.isEmpty()) ui.center(row(2),"Mit + Neu erstellst du deine erste Mischung.",MUTED);
            for (int i=0;i<ROWS && offset+i<names.size();i++) {
                String label=names.get(offset+i);
                boolean current=label.equals(mod.settings.mixes.selected());
                Box b=row(i);
                ui.rounded(b,ui.over(b)?HOVER:current?SELECTED:ROW);
                if (current) ui.fill(b.part(1,4,2,13),ACCENT);
                ui.fit(b.part(7,0,b.w()-173,21),label,current?HIGHLIGHT:TEXT,0.86f);
                int count=mod.settings.mixes.recipe(label).size();
                ui.fit(b.part(b.w()-163,0,39,21),count+(count==1?" Block":" Blöcke"),MUTED,0.71f);
                ui.button(rename(i),"Umbenennen",MUTED);
                ui.button(delete(i),"Löschen",RED);
            }
            String info=error.isEmpty()?"Beim Wechsel schaltet sich der Baumix aus.":error;
            ui.fit(area.part(10,182,area.w()-20,16),info,error.isEmpty()?MUTED:RED,0.78f);
            ui.button(back(),quick?"Schließen":"Zurück",MUTED);
            if (names.size()>ROWS) {
                ui.center(area.part(88,201,area.w()-178,19),(offset+1)+"–"+Math.min(offset+ROWS,names.size())+" / "+names.size(),MUTED);
                ui.button(page(-1),"<",offset>0?TEXT:MUTED);
                ui.button(page(1),">",offset+ROWS<names.size()?TEXT:MUTED);
            }
            return;
        }
        boolean deleting=view==View.DELETE,unsaved=view==View.UNSAVED;
        ui.rounded(dialog,0xFF192128);
        ui.heading(dialog.part(10,3,267,21),switch (view) {
            case RENAME -> "Mischung umbenennen";
            case DELETE -> "Mischung löschen?";
            case UNSAVED -> "Ungespeicherte Änderungen";
            default -> "Mischung speichern als";
        });
        if (field!=null) {
            ui.rounded(input(),INPUT);
            field.extractRenderState(g,mx,my,delta);
        } else ui.fit(input(),deleting?target:name.isEmpty()?"Neue Mischung":name,TEXT,0.95f);
        String note=deleting?"Die gespeicherte Mischung wird entfernt.":unsaved?"Änderungen vor dem Verlassen speichern?":
            "Wähle einen eindeutigen Namen, z. B. Wege oder Mauern.";
        boolean allowed=true;
        if (unsaved) {
            var plan=new MixPlan(draft);
            allowed=plan.ready();
            if (!allowed) note=draft.isEmpty()?"Zum Speichern zuerst Blöcke auswählen.":plan.error;
        }
        ui.fit(dialog.part(10,51,268,17),error.isEmpty()?note:error,error.isEmpty() && allowed?MUTED:RED,0.8f);
        ui.button(cancel(),"Abbrechen",MUTED);
        if (unsaved) ui.button(discard(),"Verwerfen",RED);
        ui.button(confirm(),deleting?"Löschen":view==View.RENAME?"Umbenennen":"Speichern",deleting?RED:allowed?ACCENT:MUTED);
    }
}
