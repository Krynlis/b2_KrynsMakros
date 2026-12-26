package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import de.inventarmakros.mixin.ChatAccessor;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.world.entity.player.ChatVisiblity;
import static de.inventarmakros.Ui.*;

/** A separate input so that search terms never reach chat suggestions or sent history. */
public final class ChatSearch {
    private final Screen screen;
    private final EditBox original,query;
    private final Box panel,field,close;
    private final Font font;
    private final int rows;
    private final List<String> hits=new ArrayList<>();
    private GuiMessage first;
    private int count=-1,offset;
    private String previous;

    public static boolean shortcut(KeyEvent key){
        return key.hasControlDownWithQuirk() && key.key()==InputConstants.KEY_F && ChatDelivery.active()
            && Minecraft.getInstance().options.chatVisibility().get()!=ChatVisiblity.HIDDEN;
    }
    public ChatSearch(Screen screen,EditBox original){
        this.screen=screen;
        this.original=original;
        font=Inventarmakros.instance.settings.face.select(Minecraft.getInstance().font);
        int width=Math.min(384,screen.width-20);
        rows=Math.clamp((screen.height-88)/12,3,18);
        int height=64+rows*12;
        panel=new Box((screen.width-width)/2,(screen.height-height)/2,width,height);
        field=panel.part(8,23,width-16,16);
        close=panel.part(width-80,height-20,72,13);
        query=Ui.input(font,field,"","Chat durchsuchen");
        query.setMaxLength(128);
    }
    static boolean matches(String text,String term){
        return text.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
    }
    private void update(){
        var mc=Minecraft.getInstance();
        var chat=(ChatAccessor)mc.gui.hud.getChat();
        var messages=chat.inventarmakros$messages();
        String term=query.getValue().strip();
        GuiMessage newest=messages.isEmpty()?null:messages.getFirst();
        if(term.equals(previous)&&first==newest&&count==messages.size())return;
        if(!term.equals(previous))offset=0;
        previous=term;first=newest;count=messages.size();
        boolean full=mc.options.chatVisibility().get()==ChatVisiblity.FULL;
        hits.clear();
        for(var msg:messages){
            if(!chat.inventarmakros$visible().test(msg)||(!full&&msg.source()==GuiMessageSource.PLAYER))continue;
            String text=msg.content().getString();
            if(Inventarmakros.instance.settings.suite.hidden(text))continue;
            var stamp=(ChatTimestamp)(Object)msg;
            if(ChatTimestamp.enabled()&&stamp.inventarmakros$receivedAt()!=null)
                text="["+ChatTimestamp.CLOCK.format(stamp.inventarmakros$receivedAt())+"] "+text;
            if(matches(text,term))hits.add(text);
        }
        move(0);
    }
    private void move(int delta){offset=Math.clamp(offset+delta,0,Math.max(0,hits.size()-1));}
    public void scroll(double delta){move((int)-Math.signum(delta)*3);}
    public boolean key(KeyEvent e){
        if(e.isEscape()){dispose();return true;}
        if(e.isConfirmation())move(e.hasShiftDown()?-1:1);
        else if(e.isUp()||e.isDown())move(e.isUp()?-1:1);
        else if(e.key()==InputConstants.KEY_PAGEDOWN||e.key()==InputConstants.KEY_PAGEUP)
            move(e.key()==InputConstants.KEY_PAGEDOWN?rows:-rows);
        else if(shortcut(e)){query.setCursorPosition(query.getValue().length());query.setHighlightPos(0);}
        else query.keyPressed(e);
        return false;
    }
    public void character(CharacterEvent e){query.charTyped(e);}
    public boolean click(MouseButtonEvent e){
        if(MacroInput.left(e)&&close.has(e.x(),e.y())){dispose();return true;}
        if(field.has(e.x(),e.y()))query.mouseClicked(e,false);
        return false;
    }
    public void dispose(){
        query.setFocused(false);
        if(Minecraft.getInstance().gui.screen()==screen)original.setFocused(true);
    }
    public void draw(GuiGraphicsExtractor g,int mx,int my,float delta){
        update();
        var cfg=Inventarmakros.instance.settings;
        var ui=new Ui(g,font,mx,my,cfg.panelColor(),cfg.theme);
        g.nextStratum();
        g.fill(0,0,screen.width,screen.height,0x99050910);
        ui.rounded(panel,PANEL);
        ui.fill(panel.part(8,0,32,1),ACCENT);
        int w=panel.w();
        ui.title(panel.part(8,3,112,18),Icon.BUBBLE,"Chat durchsuchen");
        ui.right(panel.part(121,3,w-129,18),hits.isEmpty()?"Keine Treffer":(offset+1)+" / "+hits.size(),ACCENT,BODY);
        ui.dialogInput(field,true);
        query.extractRenderState(g,mx,my,delta);
        if(query.getValue().isEmpty())ui.fit(field.part(6,0,w-32,16),"Name, Nachricht oder Uhrzeit …",MUTED,CAPTION);
        int y=43;
        for(int i=offset;i<hits.size()&&y<43+rows*12;i++){
            String text=hits.get(i);
            if(i==offset)ui.fill(panel.part(6,y,w-12,12),ROW);
            for(String line:wrap(text,w-24)){
                if(y>=43+rows*12)break;
                ui.fit(panel.part(10,y,w-20,12),line,i==offset?ACCENT:TEXT,CAPTION);
                y+=12;
            }
        }
        ui.fit(panel.part(8,panel.h()-20,w-94,13),"Enter · weiter     Umschalt + Enter · zurück",MUTED,CAPTION);
        ui.button(close,"Schließen");
    }
    private List<String> wrap(String text,int width){
        var lines=new ArrayList<String>();
        for(String paragraph:text.split("\\R")){
            while(!paragraph.isEmpty()&&lines.size()<rows){
                int end=font.plainSubstrByWidth(paragraph,(int)(width/CAPTION)).length();
                if(end==0)end=paragraph.offsetByCodePoints(0,1);
                int space=paragraph.lastIndexOf(' ',end);
                if(end<paragraph.length()&&space>0)end=space;
                lines.add(paragraph.substring(0,end));
                paragraph=paragraph.substring(end).stripLeading();
            }
        }
        return lines;
    }
}
