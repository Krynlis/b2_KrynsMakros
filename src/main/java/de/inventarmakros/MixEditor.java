package de.inventarmakros;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import static de.inventarmakros.Ui.*;

/** Material editor and profile picker on the open inventory. */
final class MixEditor {
    private static final String[] TABS={"Vorrat","Auswahl","Alle"};
    private record Entry(String id,String name,ItemStack icon,int count,String terms) {}
    private final Inventarmakros mod;
    private final Screen screen;
    private final MixLayout layout;
    private final Box area;
    private final List<Entry> all=new ArrayList<>();
    private final Map<String,Integer> draft=new LinkedHashMap<>();
    private final MixLibrary library;
    private final int initialTab;
    private final Map<String,String> typed=new HashMap<>();
    private List<Entry> shown;
    private MixPlan plan;
    private int tab,offset;
    private double wheel;
    private String query="",editing;
    private EditBox field;
    private String focusedSlider;
    private record Drag(String id,Box bar,double start,double grabOffset,boolean onThumb) {}
    private Drag dragging;

    MixEditor(Inventarmakros mod,Screen screen,boolean quick) {
        this.mod=mod;
        this.screen=screen;
        layout=MixLayout.of(screen.width,screen.height);
        area=layout.area();
        library=new MixLibrary(mod,screen,area,draft,this::loadDraft,quick);
        var player=Minecraft.getInstance().player;
        var stock=BuildingMix.inventory(player.getInventory(),mod.settings.mixSlot,true);
        var remaining=new LinkedHashSet<String>();
        for (String name:mod.settings.mixes.names()) remaining.addAll(mod.settings.mixes.recipe(name).keySet());
        var search=MixSearch.current();
        for (Item item:BuiltInRegistries.ITEM) if (item instanceof BlockItem) {
            String id=BuildingMix.id(item);
            var icon=item.getDefaultInstance();
            String name=icon.getHoverName().getString();
            all.add(new Entry(id,name,icon,stock.getOrDefault(id,0),search.terms(id,name,item.getDescriptionId())));
            remaining.remove(id);
        }
        for (String id:remaining) all.add(new Entry(id,id,ItemStack.EMPTY,0,MixSearch.normalize(id)));
        all.sort(Comparator.comparing((Entry e)->e.count==0).thenComparing(e->e.name,String.CASE_INSENSITIVE_ORDER));
        initialTab=stock.isEmpty()?2:0;
        loadDraft(mod.settings.mixes.current());
    }

    private void loadDraft(Map<String,Integer> recipe) {
        closeField();
        draft.clear();
        draft.putAll(recipe);
        typed.clear();
        query="";
        offset=0;
        wheel=0;
        dragging=null;
        focusedSlider=null;
        plan=new MixPlan(draft);
        tab=draft.isEmpty()?initialTab:1;
        filter();
    }

    private Box picker() { return area.part(53,3,area.w()-151,18); }
    private Box saveAs() { return area.part(area.w()-95,3,87,18); }
    private Box search() { return area.part(8,24,area.w()-171,18); }
    private Box tab(int i) { return area.part(area.w()-160+51*i,24,49,18); }
    private Box close() { return area.part(8,201,76,19); }
    private Box save() { return area.part(area.w()-90,201,82,19); }
    private Box page(int direction) { return area.part(area.w()/2+(direction<0?-62:34),201,21,19); }
    private void filter() {
        String term=MixSearch.normalize(query);
        shown=all.stream().filter(e -> tab==2 || (tab==0?e.count>0:draft.containsKey(e.id)))
            .filter(e -> e.terms.contains(term)).toList();
        offset=Math.clamp(offset,0,Math.max(0,shown.size()-layout.rows()));
    }
    void dispose() {
        closeField();
        library.releaseField();
    }
    private void closeField() {
        Ui.releaseInput(screen,field);
        field=null; editing=null;
    }
    private void edit(Box box,String id,String value) {
        closeField();
        editing=id;
        field=Ui.input(mod.settings.face.select(Minecraft.getInstance().font),box,value,
            id.isEmpty()?"Block suchen (DE/EN)":"Prozent");
        field.setMaxLength(id.isEmpty()?128:6);
        field.setCursorPosition(value.length());
        field.setHighlightPos(0);
        field.setResponder(s -> {
            library.clearError();
            if (id.isEmpty()) { query=s; offset=0; filter(); }
            else {
                typed.put(id,s);
                draft.put(id,MixPlan.parse(s));
                plan=new MixPlan(draft);
            }
        });
    }
    private String value(String id) {
        return typed.getOrDefault(id,MixPlan.number(draft.get(id)));
    }
    private void adjust(String id,int percent) {
        int next=plan.sliderValue(id,percent);
        if (next==draft.get(id)) return;
        typed.remove(id);
        draft.put(id,next);
        plan=new MixPlan(draft);
        library.clearError();
    }
    private void move(double x) {
        // Clicking an existing thumb must not round a typed value or turn Rest into a fixed share.
        if (dragging.onThumb) {
            if (Math.abs(x-dragging.start)<0.5) return;
            dragging=new Drag(dragging.id,dragging.bar,dragging.start,dragging.grabOffset,false);
        }
        adjust(dragging.id,MixLayout.percentAt(dragging.bar,x-dragging.grabOffset));
    }
    void drag(MouseButtonEvent e,double dx,double dy) {
        if (library.open()) { library.drag(e,dx,dy); return; }
        if (dragging!=null && MacroInput.left(e)) move(e.x());
        else if (field!=null) field.mouseDragged(e,dx,dy);
    }
    void release(MouseButtonEvent e) {
        if (library.open()) { library.release(e); return; }
        if (dragging!=null && MacroInput.left(e)) {
            move(e.x());
            dragging=null;
        } else if (field!=null) field.mouseReleased(e);
    }
    void scroll(double delta) {
        if (library.open()) { library.scroll(delta); return; }
        if (dragging!=null) return;
        wheel+=delta;
        int n=(int)wheel;
        wheel-=n;
        if (n!=0) {
            closeField();
            focusedSlider=null;
            offset=Math.clamp(offset-n,0,Math.max(0,shown.size()-layout.rows()));
        }
    }
    void character(CharacterEvent event) {
        if (library.open()) { library.character(event); return; }
        if (field==null) return;
        if (editing.isEmpty() || "0123456789.,".contains(event.codepointAsString())) field.charTyped(event);
    }
    boolean key(KeyEvent event) {
        if (library.open()) return library.key(event);
        if (event.isEscape()) {
            if (field==null) { dragging=null; return library.leave(false); }
            closeField();
        } else if (event.isConfirmation()) closeField();
        else if (field!=null) field.keyPressed(event);
        else if (focusedSlider!=null && dragging==null && (event.isLeft() || event.isRight()))
            adjust(focusedSlider,(int)Math.round(plan.share(focusedSlider)/100)+(event.isLeft()?-1:1));
        else if (event.isUp() || event.isDown()) scroll(event.isUp()?1:-1);
        return false;
    }

    boolean click(MouseButtonEvent e) {
        if (!MacroInput.left(e)) return false;
        if (library.open()) return library.click(e);
        focusedSlider=null;
        dragging=null;
        double x=e.x(),y=e.y();
        if (close().has(x,y) || picker().has(x,y)) {
            closeField();
            return library.leave(picker().has(x,y));
        }
        if (search().has(x,y)) {
            if ("".equals(editing)) field.mouseClicked(e,false);
            else edit(search(),"",query);
            return false;
        }
        if (save().has(x,y) || saveAs().has(x,y)) {
            closeField();
            return plan.ready() && library.save(saveAs().has(x,y));
        }
        for (int i=0;i<layout.rows() && i+offset<shown.size();i++) {
            if (!layout.row(i).has(x,y)) continue;
            String id=shown.get(offset+i).id;
            Box bar=layout.slider(i);
            if (draft.containsKey(id) && bar.has(x,y)) {
                closeField();
                focusedSlider=id;
                double dx=x-MixLayout.thumb(bar,plan.share(id));
                boolean onThumb=Math.abs(dx)<=3.5;
                dragging=new Drag(id,bar,x,onThumb?dx:0,onThumb);
                move(x);
                return false;
            }
            if (draft.containsKey(id) && layout.percent(i).has(x,y)) {
                if (id.equals(editing)) field.mouseClicked(e,false);
                else edit(layout.percent(i),id,draft.get(id)==MixPlan.AUTO?"":value(id));
                return false;
            }
            closeField();
            if (!draft.containsKey(id) || layout.rest(i).has(x,y)) draft.put(id,MixPlan.AUTO);
            else if (layout.row(i).part(0,0,183,18).has(x,y)) draft.remove(id);
            else return false;
            typed.remove(id);
            plan=new MixPlan(draft);
            library.clearError();
            filter();
            return false;
        }
        closeField();
        for (int i=0;i<TABS.length;i++) if (tab(i).has(x,y)) {
            tab=i; offset=0; query=""; filter();
        }
        for (int d:new int[]{-1,1}) if (page(d).has(x,y)) {
            offset=Math.clamp(offset+d*layout.rows(),0,Math.max(0,shown.size()-layout.rows()));
        }
        return false;
    }

    private void drawSlider(Ui ui,int i,String id,boolean auto) {
        Box bar=layout.slider(i);
        int x=MixLayout.thumb(bar,plan.share(id));
        int y=bar.y()+bar.h()/2;
        boolean hot=ui.over(bar) || id.equals(focusedSlider);
        int color=auto?ACCENT:TEXT;
        ui.fill(new Box(bar.x()+5,y-1,bar.w()-10,2),0xFF536969);
        if (x>bar.x()+5) ui.fill(new Box(bar.x()+5,y-1,x-bar.x()-5,2),color);
        if (hot) ui.rounded(new Box(x-5,y-5,10,10),0x554DB897);
        ui.rounded(new Box(x-3,y-4,6,8),hot?HIGHLIGHT:color);
    }

    void draw(Ui ui,GuiGraphicsExtractor g,int mx,int my,float delta) {
        g.nextStratum();
        ui.fill(new Box(0,0,screen.width,screen.height),0x80090E14);
        if (library.open()) { library.draw(ui,g,mx,my,delta); return; }
        ui.rounded(area,0xFF192128);
        ui.heading(area.part(9,2,42,20),"Baumix");
        Box picker=picker();
        String label=library.name().isEmpty()?"Mischungen":"Mischungen · "+library.name();
        ui.rounded(picker,ui.over(picker)?HOVER:SELECTED);
        ui.fit(picker.part(5,0,picker.w()-21,18),ui.clip(label+(library.dirty()?" *":""),picker.w()-12),HIGHLIGHT,0.85f);
        for (int i=0;i<3;i++) ui.fill(picker.part(picker.w()-11+i,8+i,5-2*i,1),ACCENT);
        ui.button(saveAs(),"Speichern als",plan.ready()?TEXT:MUTED);
        ui.rounded(search(),INPUT);
        if (!"".equals(editing)) ui.text(query.isEmpty()?"Block suchen (DE/EN)":query,search().x()+5,search().y()+5,search().w()-10,query.isEmpty()?MUTED:TEXT);
        for (int i=0;i<TABS.length;i++) {
            ui.rounded(tab(i),i==tab?SELECTED:ui.over(tab(i))?HOVER:ROW);
            ui.center(tab(i),TABS[i],i==tab?ACCENT:TEXT);
        }
        ui.fit(area.part(10,43,142,14),"Block anklicken zum Auswählen",MUTED,0.71f);
        ui.fit(area.part(159,43,32,14),"Anzahl",MUTED,0.69f);
        ui.fit(area.part(195,43,area.w()-206,14),"Regler ziehen oder Zahl anklicken",MUTED,0.71f);
        int rows=layout.rows();
        if (shown.isEmpty()) ui.center(layout.row(2),tab==1?"Unter Vorrat oder Alle Blöcke hinzufügen.":"Keine passenden Blöcke.",MUTED);
        for (int i=0;i<rows && i+offset<shown.size();i++) {
            Entry item=shown.get(offset+i);
            Box row=layout.row(i);
            boolean on=draft.containsKey(item.id);
            ui.rounded(row,ui.over(row)?HOVER:on?0xFF233F3D:ROW);
            ui.center(row.part(0,0,14,19),on?"−":"+",on?ACCENT:MUTED);
            if (!item.icon.isEmpty()) g.item(item.icon,row.x()+15,row.y()+1);
            ui.small(item.name,row.x()+35,row.y()+6,113,on?HIGHLIGHT:TEXT);
            ui.center(row.part(149,0,34,19),Integer.toString(item.count),item.count==0?RED:MUTED);
            if (!on) continue;
            boolean auto=draft.get(item.id)==MixPlan.AUTO;
            drawSlider(ui,i,item.id,auto);
            Box percent=layout.percent(i),rest=layout.rest(i);
            ui.rounded(percent,ui.over(percent)?HOVER:INPUT);
            if (!item.id.equals(editing))
                ui.center(percent,(auto?plan.autoPercent():value(item.id))+" %",auto?ACCENT:TEXT);
            ui.rounded(rest,ui.over(rest)?HOVER:auto?SELECTED:ROW);
            ui.center(rest,"Rest",auto?ACCENT:MUTED);
        }
        if (shown.size()>rows) {
            int length=Math.max(7,119*rows/shown.size());
            ui.fill(area.part(area.w()-10,58,1,119),BORDER);
            ui.fill(area.part(area.w()-10,58+(119-length)*offset/(shown.size()-rows),1,length),ACCENT);
        }
        String error=library.error();
        String info=!error.isBlank()?error:!plan.error.isEmpty()?plan.error:
            draft.isEmpty()?"Wähle Blöcke aus. Leere Prozentfelder teilen den Rest.":
            plan.autos>0?MixPlan.number(plan.rest)+" % Rest auf "+plan.autos+" · je "+plan.autoPercent()+" %":"100 % verteilt";
        int slot=mod.settings.mixSlot;
        String status=draft.size()+" gewählt · "+(slot<0?"Slot markieren":"Slot "+(slot+1))+
            (mod.mix.active()?" · an":" · aus");
        ui.fit(area.part(10,180,area.w()-126,17),info,plan.error.isEmpty()&&error.isEmpty()?ACCENT:RED,0.82f);
        ui.fit(area.part(area.w()-112,180,104,17),status,MUTED,0.75f);
        ui.button(close(),"Schließen",MUTED);
        ui.button(page(-1),"<",offset>0?TEXT:MUTED);
        ui.center(area.part(area.w()/2-39,201,71,19),shown.isEmpty()?"0 / 0":(offset+1)+"–"+Math.min(shown.size(),offset+rows)+" / "+shown.size(),MUTED);
        ui.button(page(1),">",offset+rows<shown.size()?TEXT:MUTED);
        ui.rounded(save(),!plan.ready()?ROW:ui.over(save())?HOVER:SELECTED);
        ui.center(save(),"Speichern",plan.ready()?HIGHLIGHT:MUTED);
        if (field!=null) field.extractRenderState(g,mx,my,delta);
    }
}
