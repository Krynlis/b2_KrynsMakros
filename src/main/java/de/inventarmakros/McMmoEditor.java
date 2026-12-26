package de.inventarmakros;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import static de.inventarmakros.Ui.*;

/** A frozen preview keeps the grab point fixed when a cooldown expires during a drag. */
final class McMmoEditor {
    private final Settings draft;
    private final McMmo preview=new McMmo();
    private final int top,count;
    private final long time;
    private int width,height;
    private McMmoHud.Position position;
    private McMmoHud.Frame frame;
    private boolean dragging,fromThumbnail;
    private double grabX,grabY;

    McMmoEditor(Settings draft,McMmo live,int top,int width,int height,long now,boolean fromThumbnail) {
        this.draft=draft;
        this.top=top;
        this.time=now;
        this.position=draft.mcPosition;
        if (draft.mcLevels || !draft.mcCooldowns) {
            for (String name:McMmo.ORDER) {
                Integer level=live.levels.getOrDefault(name,draft.skillLevels.get(name));
                if (level!=null) preview.levels.put(name,level);
            }
            if (preview.levels.isEmpty()) {
                int[] examples={513,96,292,40,35,60,78,59,32,14,24,17,142};
                for (int i=0;i<examples.length;i++) {
                    String skill=McMmo.ORDER.get(i);
                    preview.levels.put(skill,examples[i]);
                    preview.progress.put(skill,(28+i*37)%100/100.0);
                    preview.xpAmounts.put(skill,((28+i*37)%100)*10+"/1000");
                }
            } else {
                preview.progress.putAll(live.levels.isEmpty()?draft.skillProgress:live.progress);
                preview.xpAmounts.putAll(live.levels.isEmpty()?draft.skillXp:live.xpAmounts);
            }
        }
        count=preview.levels.size();
        if (count>0 && live.levels.containsKey(McMmo.POWER))
            preview.levels.put(McMmo.POWER,live.levels.get(McMmo.POWER));
        if (draft.mcCooldowns || !draft.mcLevels) {
            preview.timers.putAll(live.timers);
            if (preview.timers.isEmpty()) preview.timers.put("Baumfäller",McMmo.Timer.example(now));
        }
        resize(width,height);
        this.fromThumbnail=fromThumbnail;
    }

    void resize(int width,int height) {
        this.width=width;
        this.height=height;
        dragging=fromThumbnail=false;
        measure();
    }

    private void measure() {
        frame=McMmoHud.Frame.of(width,height,top,count,preview.timers.size(),draft.mcScale,position,
            draft.mcXp?preview.detailCount():0);
    }

    void sample(GuiGraphicsExtractor g,Ui ui){McMmoHud.paint(g,ui,draft,preview,frame,time);}
    Box bounds() { return frame.bounds(); }

    // The toolbox sits opposite the HUD. Hide it during a drag so every point is reachable.
    Box toolbox() {
        Box b=bounds();
        int left=b.x(),right=width-b.x()-b.w();
        int w=Math.min(158,Math.max(left,right)-10);
        return new Box(left>=right?5:width-5-w,5,w,w<130?111:91);
    }
    private Box reset() { Box b=toolbox(); return b.control(6,b.h()-(b.w()<130?46:32),b.w()-12); }
    private Box cancel() {
        Box b=toolbox();
        return b.w()<130?b.control(6,b.h()-32,b.w()-12):b.control(6,b.h()-18,(b.w()-14)/2);
    }
    private Box apply() {
        Box b=toolbox();
        int w=b.w()<130?b.w()-12:(b.w()-14)/2;
        return b.control(b.w()-6-w,b.h()-18,w);
    }

    void draw(GuiGraphicsExtractor g,Ui ui) {
        int guide=dragging?0x4091E4C9:0x18FFFFFF;
        ui.fill(new Box(width/2,0,1,height),guide);
        ui.fill(new Box(0,height/2,width,1),guide);
        Box b=bounds();
        McMmoHud.paint(g,ui,draft,preview,frame,time);
        if (dragging || ui.over(b)) ui.hand();
        int color=dragging || ui.over(b)?ACCENT:0x7791E4C9;
        ui.fill(new Box(b.x(),b.y(),b.w(),1),color);
        ui.fill(new Box(b.x(),b.y()+b.h()-1,b.w(),1),color);
        ui.fill(new Box(b.x(),b.y()+1,1,b.h()-2),color);
        ui.fill(new Box(b.x()+b.w()-1,b.y()+1,1,b.h()-2),color);
        if (dragging) return;
        Box panel=toolbox();
        boolean small=panel.w()<130;
        int room=panel.w()-16;
        ui.rounded(panel,PANEL);
        ui.fit(panel.part(8,4,room,14),small?"Position":"HUD-Position",ACCENT,TITLE);
        ui.fit(panel.part(8,19,room,11),small?"HUD ziehen":"Ziehe das HUD mit der Maus.",TEXT,BODY);
        ui.fit(panel.part(8,31,room,11),small?"Pfeiltasten":"Feinjustierung mit Pfeiltasten",MUTED,CAPTION);
        ui.fit(panel.part(8,43,room,11),"X "+b.x()+"    Y "+b.y(),ACCENT,CAPTION);
        ui.button(reset(),"Zurücksetzen");
        ui.button(cancel(),"Abbrechen");
        ui.button(apply(),"Übernehmen");
    }

    private boolean accept() {
        draft.mcPosition=position;
        return true;
    }

    boolean click(double x,double y) {
        fromThumbnail=false;
        Box b=bounds();
        if (b.has(x,y)) {
            grabX=x-b.x();
            grabY=y-b.y();
            dragging=true;
        } else if (reset().has(x,y)) {
            position=Settings.DEFAULT_MC_POSITION;
            measure();
        } else if (apply().has(x,y)) return accept();
        else if (cancel().has(x,y)) return true;
        return false;
    }

    private void move(double left,double y) {
        if (position==null) {
            // Moving away from the automatic anchor releases the status-icon reservation.
            position=new McMmoHud.Position(1,0);
            measure();
        }
        position=McMmoHud.Position.at(width,height,bounds(),left,y);
        measure();
    }

    void drag(double x,double y) {
        if (fromThumbnail) {
            fromThumbnail=false;
            dragging=true;
            grabX=bounds().w()/2.0;
            grabY=bounds().h()/2.0;
        }
        if (dragging) move(x-grabX,y-grabY);
    }

    void release(double x,double y) {
        if (dragging && (position!=null || Math.round(x-grabX)!=bounds().x() || Math.round(y-grabY)!=bounds().y()))
            move(x-grabX,y-grabY);
        dragging=fromThumbnail=false;
    }

    boolean key(KeyEvent key) {
        if (key.isEscape()) return true;
        if (key.isConfirmation()) return accept();
        if (dragging) return false;
        int dx=key.isLeft()?-1:key.isRight()?1:0;
        int dy=key.isUp()?-1:key.isDown()?1:0;
        if (dx!=0 || dy!=0) move(bounds().x()+dx,bounds().y()+dy);
        return false;
    }
}
