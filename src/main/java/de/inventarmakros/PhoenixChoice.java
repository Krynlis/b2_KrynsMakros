package de.inventarmakros;

import java.net.URI;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import static de.inventarmakros.Ui.*;

/** No network presence until the player explicitly chooses to share. */
final class PhoenixChoice extends Screen {
    private static final URI TERMS=URI.create(Panel.REPO+"/blob/main/docs/Nutzungsbedingungen.md");
    private final Inventarmakros mod;
    private final Screen parent;
    private Box card;
    private Box[] buttons;
    private int focus=-1;
    private boolean error;

    PhoenixChoice(Inventarmakros mod,Screen parent){
        super(Component.literal("Kryn´s Makros · Phoenix in der Tab-Liste"));
        this.mod=mod;
        this.parent=parent;
    }
    @Override protected void init(){
        int w=Math.clamp(width-20,292,366);
        card=new Box((width-w)/2,(height-187)/2,w,187);
        int half=(w-24)/2;
        buttons=new Box[]{card.control(10,148,half),card.control(w-10-half,148,half),card.control(10,123,w-20)};
        focus=-1;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        var cfg=mod.config();
        Ui ui=new Ui(g,cfg.face.select(font),mx,my,PANEL,cfg.theme);
        g.fill(0,0,width,height,0x77091017);
        ui.dialog(card,141);
        ui.logo(card.x()+7,card.y()+1);
        ui.heading(card.part(33,1,card.w()-40,20),"Kryn´s Makros");
        ui.fit(card.part(10,26,card.w()-20,15),"Möchtest du den Phoenix in der Tab-Liste?",ACCENT,TITLE);
        line(ui,45,"Du siehst, wer den Phoenix ebenfalls aktiviert hat.",TEXT);
        line(ui,57,"Nur diese Spieler sehen ihn auch vor deinem Namen.",TEXT);
        ui.fill(card.part(10,75,card.w()-20,1),BORDER);
        finePrint(ui,80,"Wie bei einer direkten Verbindung zu einem Minecraft-Server sieht der Phoenix-Dienst von Krynlis");
        finePrint(ui,88,"deine öffentliche IP-Adresse. Für den Abgleich speichert er vorübergehend eine Tageskennung");
        finePrint(ui,96,"aus deiner UUID, eine Sitzungskennung und die Ablaufzeit. Der Eintrag gilt 12 Minuten ab der");
        finePrint(ui,104,"letzten Meldung. Du kannst deine Zustimmung unter Einstellungen → Phoenix jederzeit widerrufen.");
        if(error)ui.fit(card.part(10,112,card.w()-20,11),"Speichern fehlgeschlagen. Phoenix bleibt aus.",RED,CAPTION);
        String[] labels={"Nein, danke","Ja, Phoenix aktivieren","So funktioniert der Abgleich · Datenschutz auf GitHub"};
        for(int i=0;i<buttons.length;i++)ui.choice(buttons[i],labels[i],i==focus);
        ui.caption(card.part(10,167,card.w()-20,12),"Esc · Beim nächsten Start erneut fragen",MUTED);
    }
    private void finePrint(Ui ui,int y,String text){
        ui.fit(card.part(10,y,card.w()-20,8),text,MUTED,BODY*0.60f);
    }
    private void line(Ui ui,int y,String text,int color){
        ui.fit(card.part(10,y,card.w()-20,12),text,color,BODY);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(MacroInput.left(e))for(int i=0;i<buttons.length;i++){
            if(buttons[i].has(e.x(),e.y())){choose(i);break;}
        }
        return true;
    }
    @Override public boolean keyPressed(KeyEvent key){
        if(key.isEscape())onClose();
        else if(key.isCycleFocus()||key.isRight()||key.isLeft()||key.isDown()||key.isUp()){
            boolean back=key.isLeft()||key.isUp()||key.hasShiftDown();
            focus=focus<0?(back?2:0):Math.floorMod(focus+(back?-1:1),buttons.length);
        } else if(key.isConfirmation()&&focus>=0)choose(focus);
        return true;
    }
    private void choose(int index){
        if(index==2){
            ConfirmLinkScreen.confirmLinkNow(this,TERMS,false);
            return;
        }
        var next=mod.config().copy();
        next.suite.sharePhoenix(index==1);
        if(!mod.save(next)){
            error=true;
            return;
        }
        minecraft.gui.setScreen(parent);
    }
    // Closing without a choice never writes to the profile. UpdateHint guards this launch.
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
}
