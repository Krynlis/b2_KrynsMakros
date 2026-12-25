package de.inventarmakros;

import java.util.function.Predicate;
import net.minecraft.client.input.KeyEvent;
import static de.inventarmakros.Ui.*;

final class ThemeMenu extends OverlayDialog {
    private static final Theme[] ALL=Theme.values();
    private static final int COLS=4;
    private final Box area,close,apply;
    private final Predicate<Theme> save;
    private int selected;
    private boolean error;

    ThemeMenu(int width,int height,Theme current,Predicate<Theme> save) {
        int w=Math.clamp(width-20,280,356);
        area=new Box((width-w)/2,(height-212)/2,w,212);
        close=area.control(10,187,80);
        apply=area.control(w-95,187,85);
        this.save=save;
        selected=current.ordinal();
    }

    Box tile(int i) {
        int step=(area.w()-16)/COLS;
        return area.part(10+step*(i%COLS),29+30*(i/COLS),step-4,26);
    }
    @Override Theme palette(Theme saved) { return ALL[selected]; }
    private boolean apply() {
        error=!save.test(ALL[selected]);
        return !error;
    }
    @Override boolean click(double x,double y) {
        if (close.has(x,y) || !area.has(x,y)) return true;
        if (apply.has(x,y)) return apply();
        for (int i=0;i<ALL.length;i++) if (tile(i).has(x,y)) {
            selected=i;
            error=false;
            break;
        }
        return false;
    }
    @Override boolean key(KeyEvent e) {
        if (e.isEscape()) return true;
        if (e.isConfirmation()) return apply();
        int step=e.isLeft()?-1:e.isRight()?1:e.isDown()?COLS:e.isUp()?-COLS:0;
        selected=Math.floorMod(selected+step,ALL.length);
        return false;
    }
    @Override void draw(Ui ui,int width,int height) {
        ui.dialog(area,180);
        ui.heading(area.part(11,4,80,20),"Themes");
        ui.fit(area.part(89,4,area.w()-99,20),error?"Speichern fehlgeschlagen":"Vorschau · "+ALL[selected].label,
            error?RED:MUTED,0.78f);
        for (int i=0;i<ALL.length;i++) {
            Theme t=ALL[i];
            Box b=tile(i);
            if (ui.over(b)) ui.hand();
            int accent=0xFF000000|t.accent;
            ui.swatch(b,i==selected?accent:ui.over(b)?0xFFA8B6BF:0xFF39424D);
            ui.swatch(b.part(1,1,b.w()-2,b.h()-2),0xFF000000|t.surface);
            int sw=(b.w()-14)/3;
            ui.swatch(b.part(5,4,sw,5),t.field());
            ui.swatch(b.part(7+sw,4,sw,5),t.action(true,false).fill());
            ui.swatch(b.part(9+2*sw,4,sw,5),accent);
            ui.fit(b.part(6,10,b.w()-12,14),t.label,TEXT,0.76f);
        }
        ui.button(close,"Schließen");
        ui.button(apply,"Übernehmen");
    }
}
