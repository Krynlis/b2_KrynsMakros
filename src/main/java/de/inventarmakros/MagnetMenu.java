package de.inventarmakros;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;
import java.util.regex.Pattern;
import net.minecraft.client.input.KeyEvent;
import static de.inventarmakros.Ui.*;

/** One server completion per opening. The slider indexes the actual choices, including gaps. */
final class MagnetMenu extends OverlayDialog {
    private static final Pattern NUMBER=Pattern.compile("(?i)(?:/?invmag(?:net)?\\s+radius\\s+)?([0-9]{1,9})");
    private final Supplier<CompletableFuture<List<Integer>>> lookup;
    private final Consumer<String> submit;
    private final Box area,bar,close,apply;
    private final int preset;
    private CompletableFuture<List<Integer>> pending;
    private List<Integer> choices=List.of();
    private int index;
    private boolean dragging;

    MagnetMenu(int width,int height,int preset,Supplier<CompletableFuture<List<Integer>>> lookup,Consumer<String> submit) {
        this.lookup=lookup;
        this.submit=submit;
        this.preset=preset;
        area=new Box((width-210)/2,(height-100)/2,210,100);
        bar=area.part(14,32,182,17);
        close=area.part(10,72,88,18);
        apply=area.part(112,72,88,18);
        pending=lookup.get();
    }

    static List<Integer> values(List<String> suggestions) {
        var sorted=new TreeSet<Integer>();
        for (String text:suggestions) {
            var m=NUMBER.matcher(WarpReader.plain(text));
            if (m.matches()) sorted.add(Integer.valueOf(m.group(1)));
        }
        return List.copyOf(sorted);
    }

    // Poll in the owning panel. A late reply cannot mutate a new menu or another session.
    void update() {
        if (pending==null || !pending.isDone()) return;
        choices=pending.getNow(List.of());
        pending=null;
        index=Math.max(0,choices.indexOf(preset));
    }
    int value() { return choices.isEmpty()?-1:choices.get(index); }
    void scroll(double delta) {
        if (!choices.isEmpty() && delta!=0)
            index=Math.clamp(index+(delta>0?1:-1),0,choices.size()-1);
    }
    void drag(double x) {
        if (!dragging) return;
        double ratio=Math.clamp((x-bar.x()-4)/(bar.w()-8),0,1);
        index=(int)Math.round(ratio*(choices.size()-1));
    }
    void release() { dragging=false; }
    boolean click(double x,double y) {
        if (close.has(x,y) || !area.has(x,y)) return true;
        if (apply.has(x,y)) return confirm();
        if (!choices.isEmpty() && bar.has(x,y)) {
            dragging=true;
            drag(x);
        } else if (!choices.isEmpty() && choices.size()<=9) {
            for (int i=0;i<choices.size();i++) if (tick(i).has(x,y)) index=i;
        }
        return false;
    }
    boolean key(KeyEvent e) {
        if (e.isEscape()) return true;
        if (e.isConfirmation()) return confirm();
        if (e.isLeft() || e.isDown()) scroll(-1);
        if (e.isRight() || e.isUp()) scroll(1);
        return false;
    }
    private boolean confirm() {
        if (pending!=null) return false;
        if (choices.isEmpty()) {
            pending=lookup.get();
            return false;
        }
        submit.accept("invmagnet radius "+value());
        return true;
    }

    private int position(int i) {
        int span=bar.w()-8;
        return choices.size()==1?span/2:Math.round(span*(i/(float)(choices.size()-1)));
    }
    private Box tick(int i) { return bar.part(position(i)-6,19,20,11); }

    void draw(Ui ui,int width,int height) {
        update();
        ui.fill(new Box(0,0,width,height),0x80090E14);
        ui.rounded(area,0xFF192128);
        ui.glyph(Icon.MAGNET,area.x()+10,area.y()+10,10);
        ui.fit(area.part(25,6,118,18),"Magnet · Radius",TEXT,0.9f);
        ui.fill(area.part(10,26,190,1),BORDER);
        if (choices.isEmpty()) {
            String message=pending!=null?"Lade Radien vom Server …":"Keine Radien vom Server erhalten.";
            ui.fit(area.part(11,35,188,22),message,pending!=null?MUTED:RED,0.8f);
        } else {
            ui.badge(area.part(152,7,48,16),Integer.toString(value()),true);
            int n=choices.size(), span=bar.w()-8;
            int pos=position(index);
            ui.fill(bar.part(4,8,span,2),0xFF43565F);
            ui.fill(bar.part(4,8,pos,2),ACCENT);
            for (int i=0;i<n && n<=9;i++) {
                ui.fill(bar.part(4+position(i),7,1,4),i<=index?ACCENT:MUTED);
                ui.badge(tick(i),choices.get(i).toString(),i==index || ui.over(tick(i)));
            }
            if (n>9) {
                ui.badge(area.part(9,51,48,11),choices.getFirst().toString(),false);
                ui.badge(area.part(153,51,48,11),choices.getLast().toString(),false);
            }
            ui.rounded(bar.part(pos,4,8,10),dragging || ui.over(bar)?TEXT:HIGHLIGHT);
        }
        ui.button(close,"Schließen",MUTED);
        if (pending!=null) {
            ui.rounded(apply,ROW);
            ui.center(apply,"Lädt …",MUTED);
        } else ui.button(apply,choices.isEmpty()?"Erneut laden":"Übernehmen",ACCENT);
    }
}
