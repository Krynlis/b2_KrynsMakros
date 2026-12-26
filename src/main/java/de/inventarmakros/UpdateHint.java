package de.inventarmakros;

import com.google.gson.JsonParser;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import static de.inventarmakros.Ui.*;

/** A public metadata lookup. Release text and remote link targets are never executed. */
final class UpdateHint {
    static final String API="https://api.github.com/repos/Krynlis/b2_KrynsMakros/releases/latest";
    private static final Pattern VERSION=Pattern.compile("v?(\\d{1,8}\\.\\d{1,8}\\.\\d{1,8})");
    private static final int LIMIT=256*1024;
    private static final long INTERVAL=6*60*60*1000L;
    private final Inventarmakros mod;
    private String newer="",dismissed="";
    private boolean running;
    private long next=Long.MIN_VALUE;

    UpdateHint(Inventarmakros mod){this.mod=mod;}

    static String candidate(String json,String installed,String minecraft) {
        try {
            var release=JsonParser.parseString(json).getAsJsonObject();
            if(release.get("draft").getAsBoolean()||release.get("prerelease").getAsBoolean())return "";
            var tag=VERSION.matcher(release.get("tag_name").getAsString());
            var current=VERSION.matcher(installed.split("\\+",2)[0]);
            if(!tag.matches()||!current.matches())return "";
            var a=tag.group(1).split("\\.");
            var b=current.group(1).split("\\.");
            int difference=0;
            for(int i=0;i<3&&difference==0;i++)difference=Integer.parseInt(a[i])-Integer.parseInt(b[i]);
            if(difference<=0)return "";
            String expected="b2_KrynsMakros-"+tag.group(1)+"+mc"+minecraft+".jar";
            for(var item:release.getAsJsonArray("assets")){
                var asset=item.getAsJsonObject();
                if(expected.equals(asset.get("name").getAsString())&&"uploaded".equals(asset.get("state").getAsString())
                    &&asset.get("size").getAsLong()>0)return release.get("tag_name").getAsString();
            }
        }catch(RuntimeException malformed){return "";}
        return "";
    }

    static String fetch() throws IOException {
        var http=(HttpsURLConnection)URI.create(API).toURL().openConnection();
        http.setInstanceFollowRedirects(false);
        http.setRequestProperty("User-Agent","KrynsMakros-Update");
        http.setRequestProperty("Accept","application/vnd.github+json");
        http.setConnectTimeout(3500);
        http.setReadTimeout(4500);
        try{
            if(http.getResponseCode()!=200)throw new IOException("HTTP "+http.getResponseCode());
            try(var in=http.getInputStream()){
                byte[] bytes=in.readNBytes(LIMIT+1);
                if(bytes.length>LIMIT)throw new IOException("Release zu groß");
                return new String(bytes,StandardCharsets.UTF_8);
            }
        }finally{http.disconnect();}
    }
    private static String version(String modId){
        return FabricLoader.getInstance().getModContainer(modId).orElseThrow().getMetadata().getVersion().getFriendlyString();
    }
    private void check(Minecraft mc){
        long now=Inventarmakros.now();
        if(running||now<next||!mod.config().updates)return;
        running=true;next=now+INTERVAL;
        String installed=version("inventarmakros"),game=version("minecraft");
        Thread.ofVirtual().name("KrynsMakros-Update").start(()->{
            try{
                String tag=candidate(fetch(),installed,game);
                mc.execute(()->newer=tag);
            }catch(IOException|RuntimeException ex){
                Inventarmakros.LOG.debug("Update-Prüfung derzeit nicht verfügbar",ex);
                mc.execute(()->next=Inventarmakros.now()+900000);
            }finally{mc.execute(()->running=false);}
        });
    }
    static boolean show(String tag,String dismissed,Settings cfg){
        return cfg.updates && !tag.isEmpty() && !tag.equals(dismissed) && !tag.equals(cfg.skippedRelease);
    }
    void register(){
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!(mc.gui.screen() instanceof TitleScreen title)||mc.gui.overlay()!=null||!mc.isWindowActive())return;
            check(mc);
            if(!show(newer,dismissed,mod.config()))return;
            // Do not reopen on a resize, on return from the browser, or after disconnecting.
            dismissed=newer;
            mc.gui.setScreen(new Prompt(title,mod,newer,version("inventarmakros").split("\\+",2)[0]));
        });
    }

    static Box card(int width,int height){return new Box((width-282)/2,(height-132)/2,282,132);}
    static Box action(Box box,int index){return box.control(10,74+16*index,box.w()-20);}
    static final class Prompt extends Screen {
        private final TitleScreen parent;
        private final Inventarmakros mod;
        private final String tag,installed;
        private int focus=-1;
        private boolean error;
        Prompt(TitleScreen parent,Inventarmakros mod,String tag,String installed){
            super(Component.literal("Kryn´s Makros · Update verfügbar"));
            this.parent=parent;this.mod=mod;this.tag=tag;this.installed=installed;
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            var cfg=mod.config();
            Ui ui=new Ui(g,cfg.face.select(font),mx,my,PANEL,cfg.theme);
            Box box=card(width,height);
            g.fill(0,0,width,height,0x77091017);
            ui.dialog(box,66);
            ui.logo(box.x()+9,box.y()+6);
            ui.heading(box.part(34,5,170,21),"Kryn´s Makros");
            ui.right(box.part(179,5,93,21),"Fabric 26.3",MUTED,CAPTION);
            ui.center(box.part(9,28,264,16),"Update verfügbar",ACCENT);
            ui.caption(box.part(9,45,264,13),error?"Speichern fehlgeschlagen":"Installiert  "+installed+"      →      Neu  "+tag.replaceFirst("^v",""),error?RED:TEXT);
            String[] labels={"Auf GitHub öffnen","Diese Version überspringen","Schließen"};
            for(int i=0;i<labels.length;i++){
                var button=action(box,i);
                ui.button(button,labels[i]);
                if(i==focus)ui.fill(button.part(2,button.h()-1,button.w()-4,1),ACCENT);
            }
        }
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
            if(MacroInput.left(e))for(int i=0;i<3;i++)
                if(action(card(width,height),i).has(e.x(),e.y())){choose(i);break;}
            return true;
        }
        @Override public boolean keyPressed(KeyEvent key){
            if(key.isEscape()){onClose();return true;}
            if(key.isCycleFocus()||key.isDown()||key.isUp()){
                boolean reverse=key.isUp()||key.isCycleFocus()&&key.hasShiftDown();
                focus=focus<0?(reverse?2:0):Math.floorMod(focus+(reverse?-1:1),3);
            }else if(key.isConfirmation()&&focus>=0)choose(focus);
            return true;
        }
        private void choose(int index){
            if(index==0){
                ConfirmLinkScreen.confirmLinkNow(parent,URI.create(Panel.REPO+"/releases/tag/"+tag),false);
                return;
            }
            if(index==1){
                var next=mod.config().copy();
                next.skippedRelease=tag;
                if(!mod.save(next)){error=true;return;}
            }
            onClose();
        }
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
}
