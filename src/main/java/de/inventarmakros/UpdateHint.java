package de.inventarmakros;

import com.google.gson.JsonParser;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.platform.InputConstants;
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
    record Release(String tag,String notes) {}
    static final Release NONE=new Release("","");
    private Release newer=NONE;
    private String dismissed="";
    private boolean running,askedPhoenix;
    private long next=Long.MIN_VALUE;

    UpdateHint(Inventarmakros mod){this.mod=mod;}

    static Release candidate(String json,String installed,String minecraft) {
        try {
            var release=JsonParser.parseString(json).getAsJsonObject();
            if(release.get("draft").getAsBoolean()||release.get("prerelease").getAsBoolean())return NONE;
            var tag=VERSION.matcher(release.get("tag_name").getAsString());
            var current=VERSION.matcher(installed.split("\\+",2)[0]);
            if(!tag.matches()||!current.matches())return NONE;
            var a=tag.group(1).split("\\.");
            var b=current.group(1).split("\\.");
            int difference=0;
            for(int i=0;i<3&&difference==0;i++)difference=Integer.parseInt(a[i])-Integer.parseInt(b[i]);
            if(difference<=0)return NONE;
            String expected="b2_KrynsMakros-"+tag.group(1)+"+mc"+minecraft+".jar";
            for(var item:release.getAsJsonArray("assets")){
                var asset=item.getAsJsonObject();
                if(expected.equals(asset.get("name").getAsString())&&"uploaded".equals(asset.get("state").getAsString())
                    &&asset.get("size").getAsLong()>0){
                    var body=release.get("body");
                    return new Release(tag.group(),body!=null&&body.isJsonPrimitive()?body.getAsString():"");
                }
            }
        }catch(RuntimeException malformed){return NONE;}
        return NONE;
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
                Release release=candidate(fetch(),installed,game);
                mc.execute(()->newer=release);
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
            // The profile decision takes priority over an available update, even with updates disabled.
            if(!askedPhoenix && mod.config().suite.askPhoenix()){
                askedPhoenix=true;
                mc.gui.setScreen(new PhoenixChoice(mod,title));
                return;
            }
            check(mc);
            if(!show(newer.tag(),dismissed,mod.config()))return;
            // Do not reopen on a resize, on return from the browser, or after disconnecting.
            dismissed=newer.tag();
            mc.gui.setScreen(new Prompt(title,mod,newer,version("inventarmakros").split("\\+",2)[0]));
        });
    }

    // The repository publishes one bullet per change. Treat all remote text as plain text.
    static List<String> paragraphs(String notes){
        var lines=notes.lines().map(String::strip)
            .map(s->s.replaceAll("[\\p{Cc}§\\u202A-\\u202E\\u2066-\\u2069]"," ")
                .replaceFirst("^#{1,6}\\s+","").replaceFirst("^[-*+]\\s+","• ")
                .replace("**","").replace("`","").strip())
            .filter(s->!s.isEmpty()).toList();
        return lines.isEmpty()?List.of("Für diese Version sind keine Änderungen beschrieben."):lines;
    }

    private static final int LINE=12, TOP=68, FOOT=64;
    static Box card(int width,int height,int count){
        int w=Math.clamp(width-20,280,374);
        int rows=Math.clamp(count,1,Math.clamp((height-TOP-FOOT-16)/LINE,1,12));
        int h=TOP+rows*LINE+FOOT;
        return new Box((width-w)/2,(height-h)/2,w,h);
    }
    static Box action(Box box,int index){return box.control(10,box.h()-54+16*index,box.w()-20);}
    static Box viewport(Box box){return box.part(10,TOP,box.w()-20,box.h()-TOP-FOOT);}
    static Box track(Box view){return view.part(view.w()-9,0,9,view.h());}
    static Box thumb(Box view,int count,int offset){
        int visible=view.h()/LINE;
        int h=Math.max(9,view.h()*visible/Math.max(visible,count));
        int y=Math.round(offset*(view.h()-h)/(float)Math.max(1,count-visible));
        return track(view).part(0,y,9,h);
    }

    static final class Prompt extends Screen {
        private record Line(String text,boolean bullet) {}
        private final TitleScreen parent;
        private final Inventarmakros mod;
        private final Release release;
        private final String installed;
        private int focus=-1,offset;
        private double grab=-1,wheel;
        private boolean error;
        private final List<Line> lines=new ArrayList<>();
        private Box box,view;
        private int visible(){return view.h()/LINE;}
        private int maximum(){return Math.max(0,lines.size()-visible());}
        private void scroll(int value){offset=Math.clamp(value,0,maximum());}

        Prompt(TitleScreen parent,Inventarmakros mod,Release release,String installed){
            super(Component.literal("Kryn´s Makros · Update verfügbar"));
            this.parent=parent;this.mod=mod;this.release=release;this.installed=installed;
        }
        @Override protected void init(){
            super.init();
            // Reflow only when opening or resizing, using the same font metrics as the chat.
            Font face=mod.config().face.select(font);
            int wrapWidth=viewport(card(width,height,1)).w()-24;
            lines.clear();
            for(String paragraph:paragraphs(release.notes())){
                boolean bullet=paragraph.startsWith("• ");
                String text=bullet?paragraph.substring(2):paragraph;
                var wrapped=SharpText.wrap(face,RichLine.plain(text),wrapWidth,BODY);
                if(wrapped==null)wrapped=face.split(Component.literal(text),(int)(wrapWidth/BODY));
                for(var line:wrapped){
                    lines.add(new Line(RichLine.read(line).text().strip(),bullet));
                    bullet=false;
                }
            }
            box=card(width,height,lines.size());
            view=viewport(box);
            grab=-1;wheel=0;scroll(offset);
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            var cfg=mod.config();
            Ui ui=new Ui(g,cfg.face.select(font),mx,my,PANEL,cfg.theme);
            int w=box.w();
            g.fill(0,0,width,height,0x77091017);
            ui.dialog(box,box.h()-FOOT+3);
            ui.logo(box.x()+9,box.y()+6);
            ui.heading(box.part(34,5,w-140,21),"Kryn´s Makros");
            ui.right(box.part(w-103,5,93,21),"Fabric 26.3",MUTED,CAPTION);
            ui.center(box.part(9,24,w-18,15),"Update verfügbar",ACCENT);
            ui.caption(box.part(9,39,w-18,12),error?"Speichern fehlgeschlagen":"Installiert  "+installed+"      →      Neu  "+release.tag().replaceFirst("^v",""),error?RED:TEXT);
            ui.fit(box.part(10,54,112,12),"Änderungen",ACCENT,BODY);
            if(maximum()>0){
                ui.right(box.part(124,54,w-134,12),"Scrollen   ·   "+(offset+1)+"–"+(offset+visible())+" / "+lines.size(),MUTED,CAPTION);
                Box bar=track(view),handle=thumb(view,lines.size(),offset);
                boolean hot=ui.over(bar)||grab>=0;
                if(hot)ui.hand();
                ui.fill(bar.part(3,0,3,bar.h()),BORDER);
                ui.rounded(handle.part(3,0,3,handle.h()),hot?TEXT:ACCENT);
            }
            for(int i=0;i<visible()&&i+offset<lines.size();i++){
                Line line=lines.get(offset+i);
                if(line.bullet())ui.center(view.part(0,i*LINE,8,LINE),"•",ACCENT);
                ui.fit(view.part(10,i*LINE,view.w()-24,LINE),line.text(),LIST_TEXT,BODY);
            }
            String[] labels={"Auf GitHub öffnen","Diese Version überspringen","Schließen"};
            for(int i=0;i<labels.length;i++){
                var button=action(box,i);
                ui.button(button,labels[i]);
                if(i==focus)ui.fill(button.part(2,button.h()-1,button.w()-4,1),ACCENT);
            }
        }
        @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
            if(box.has(x,y)){
                wheel-=dy*2;
                int steps=(int)wheel;
                wheel-=steps;
                scroll(offset+steps);
            }
            return true;
        }
        @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
            if(!MacroInput.left(e))return true;
            if(maximum()>0&&track(view).has(e.x(),e.y())){
                Box handle=thumb(view,lines.size(),offset);
                if(handle.has(e.x(),e.y()))grab=e.y()-handle.y();
                else scroll(offset+(e.y()<handle.y()?-visible():visible()));
                return true;
            }
            for(int i=0;i<3;i++)if(action(box,i).has(e.x(),e.y())){choose(i);break;}
            return true;
        }
        @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
            if(grab>=0){
                int travel=view.h()-thumb(view,lines.size(),offset).h();
                scroll((int)Math.round((e.y()-view.y()-grab)*maximum()/travel));
            }
            return true;
        }
        @Override public boolean mouseReleased(MouseButtonEvent e){grab=-1;return true;}
        @Override public boolean keyPressed(KeyEvent key){
            switch(key.key()){
                case InputConstants.KEY_PAGEUP -> scroll(offset-visible());
                case InputConstants.KEY_PAGEDOWN -> scroll(offset+visible());
                case InputConstants.KEY_HOME -> scroll(0);
                case InputConstants.KEY_END -> scroll(maximum());
                default -> {
                    if(key.isEscape()){onClose();return true;}
                    if(key.isCycleFocus()||key.isDown()||key.isUp()){
                        boolean reverse=key.isUp()||key.isCycleFocus()&&key.hasShiftDown();
                        focus=focus<0?(reverse?2:0):Math.floorMod(focus+(reverse?-1:1),3);
                    }else if(key.isConfirmation()&&focus>=0)choose(focus);
                }
            }
            return true;
        }
        private void choose(int index){
            if(index==0){
                ConfirmLinkScreen.confirmLinkNow(parent,URI.create(Panel.REPO+"/releases/tag/"+release.tag()),false);
                return;
            }
            if(index==1){
                var next=mod.config().copy();
                next.skippedRelease=release.tag();
                if(!mod.save(next)){error=true;return;}
            }
            onClose();
        }
        @Override public void onClose(){minecraft.gui.setScreen(parent);}
    }
}
