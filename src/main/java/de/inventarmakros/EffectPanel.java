package de.inventarmakros;

import de.inventarmakros.mixin.ContainerAccessor;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import static de.inventarmakros.Ui.*;

public final class EffectPanel {
    private static final Map<Holder<MobEffect>,Clock> clocks=new LinkedHashMap<>();
    static final class Clock {
        int initial,last,level;
        void update(int ticks,int amplifier){
            if(initial<=0||ticks>last||amplifier!=level||ticks<0)initial=ticks;
            level=amplifier;last=ticks;
        }
        double remaining(int ticks){
            if(ticks<0)return 1;
            return initial<=0?0:Math.clamp(ticks/(double)initial,0,1);
        }
    }
    static void reset(){clocks.clear();}
    static void tick(Minecraft mc){
        if(mc.player==null){reset();return;}
        clocks.keySet().removeIf(type->!mc.player.hasEffect(type));
        for(var effect:mc.player.getActiveEffects()){
            clocks.computeIfAbsent(effect.getEffect(),k->new Clock()).update(effect.getDuration(),effect.getAmplifier());
        }
    }
    static String duration(int ticks,float rate){
        if(ticks<0)return "∞";
        int seconds=(int)Math.ceil(ticks/(double)Math.max(1,rate));
        String h=seconds>=3600?seconds/3600+":":"";
        int m=seconds/60%60,s=seconds%60;
        return h+(!h.isEmpty()&&m<10?"0":"")+m+":"+(s<10?"0":"")+s;
    }
    static int bottom(int width,int height,int count){
        int cols=Math.clamp((width-4-width/2)/42,1,4);
        return 7+Math.min(height/2,34*Math.ceilDiv(count,cols));
    }
    public static boolean world(GuiGraphicsExtractor g){
        var mod=Inventarmakros.instance;
        var mc=Minecraft.getInstance();
        if(mod==null||!mod.active()||mc.player==null)return false;
        if(mc.gui.screen()!=null)return Inventarmakros.visible(mc.gui.screen());
        if(mc.player.getActiveEffects().isEmpty())return false;
        var cfg=mod.settings;
        int right=g.guiWidth()-4;
        if(cfg.mcPosition!=null && cfg.mcPosition.x()>.5 && cfg.mcPosition.y()<.3 && cfg.suite.tile("mcMMO").visible()){
            var frame=McMmoHud.frame(g,cfg,mod.mmo.data,0);
            if(frame!=null)right=Math.min(right,frame.bounds().x()-4);
        }
        var ui=new Ui(g,cfg.face.select(mc.font),-1,-1,cfg.panelColor(),cfg.theme);
        draw(g,ui,right,4,Math.min(168,Math.max(42,right-g.guiWidth()/2)),g.guiHeight()/2,false,-1,-1);
        return true;
    }
    static void inventory(Screen screen,GuiGraphicsExtractor g,Ui ui,int mx,int my){
        if(!(screen instanceof ContainerAccessor acc))return;
        int left=acc.inventarmakros$leftPos()+acc.inventarmakros$imageWidth()+3;
        int edge=screen.width-Inventarmakros.rightWidth(screen)-3;
        int y=acc.inventarmakros$topPos();
        if(edge-left>=42){
            int width=Math.min(116,edge-left);
            draw(g,ui,left+width,y,width,screen.height-y-4,true,mx,my);
        }else if(y>=58)draw(g,ui,screen.width/2+84,y-36,168,34,false,mx,my);
        else if(y>=25)draw(g,ui,screen.width/2+84,screen.height-y+1,168,Math.min(34,y-2),false,mx,my);
        else draw(g,ui,screen.width/2-90,1,84,Math.max(20,y-1),false,mx,my);
    }
    private static void draw(GuiGraphicsExtractor g,Ui ui,int right,int top,int width,int height,
                             boolean vertical,int mx,int my){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||mc.player.getActiveEffects().isEmpty())return;
        var effects=mc.player.getActiveEffects().stream().filter(MobEffectInstance::showIcon)
            .sorted(Comparator.comparing(e->e.getEffect().value().getDescriptionId())).toList();
        if(effects.isEmpty())return;
        int cols=vertical?1:Math.clamp(width/42,1,effects.size());
        int cell=vertical?width:42,step=vertical&&cell>=80?22:34;
        int rows=Math.ceilDiv(effects.size(),cols);
        float zoom=Math.min(1f,Math.max(1,height)/(float)(rows*step));
        var pose=g.pose();
        pose.pushMatrix();
        try{
            pose.translate(right,top).scale(zoom);
            ui.rounded(new Box(-cols*cell,0,cols*cell,rows*step),Inventarmakros.instance.settings.panelColor());
            for(int i=0;i<effects.size();i++){
                var effect=effects.get(i);
                var type=effect.getEffect();
                int ticks=effect.getDuration();
                var clock=clocks.get(type);
                double fraction=clock==null?1:clock.remaining(ticks);
                int x=-(i%cols+1)*cell,y=i/cols*step;
                int icon=step==22?x+2:x+(cell-16)/2;
                g.blitSprite(RenderPipelines.GUI_TEXTURED,Hud.getMobEffectSprite(type),icon,y+2,16,16);
                String name=type.value().getDisplayName().getString();
                if(effect.getAmplifier()>0)name+=" "+(effect.getAmplifier()+1);
                String timer=duration(ticks,mc.level.tickRateManager().tickrate());
                if(step==22){
                    ui.fit(new Box(x+21,y+1,cell-24,9),name,TEXT,CAPTION);
                    ui.fit(new Box(x+21,y+10,cell-24,8),timer,MUTED,0.6f);
                }else{
                    ui.caption(new Box(x+1,y+18,cell-2,11),timer,TEXT);
                    if(effect.getAmplifier()>0)ui.right(new Box(x+cell-13,y+1,11,9),""+(effect.getAmplifier()+1),ACCENT,0.55f);
                }
                int w=cell-6;
                ui.fill(new Box(x+3,y+step-3,w,1),0x55FFFFFF);
                int fill=(int)Math.round(w*fraction);
                if(fill>0)ui.fill(new Box(x+3,y+step-3,fill,1),ACCENT);
                if(mx>=0 && new Box(x,y,cell,step).has((mx-right)/zoom,(my-top)/zoom))
                    g.setTooltipForNextFrame(Component.literal(name+" · "+timer),mx,my);
            }
        }finally{pose.popMatrix();}
    }
}
