package de.inventarmakros;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.apache.commons.lang3.StringUtils;

/** Only public messages go through this queue. Never parse a continuation as a command. */
public final class ChatDelivery {
    public static final int LIMIT=256, INPUT_LIMIT=2048;
    private final Deque<String> pending=new ArrayDeque<>();
    private long next;

    public static boolean active(){
        return Inventarmakros.instance!=null && Inventarmakros.instance.active();
    }
    static String normalize(String text){return StringUtils.normalizeSpace(text.trim());}
    static List<String> split(String text){
        String line=normalize(text);
        if(line.isEmpty()||line.startsWith("/"))return List.of();
        var parts=new ArrayList<String>();
        while(line.length()>LIMIT){
            int end=line.lastIndexOf(' ',LIMIT);
            if(end<=0){
                end=LIMIT;
                if(Character.isHighSurrogate(line.charAt(end-1)))end--;
            }
            parts.add(line.substring(0,end));
            line=line.substring(end).stripLeading();
        }
        if(!line.isEmpty())parts.add(line);
        return parts;
    }
    public static boolean longCommand(String text){
        if(text.length()<=LIMIT)return false;
        String normalized=normalize(text);
        return normalized.startsWith("/") && normalized.length()>LIMIT;
    }
    public static boolean submit(String raw,boolean remember){
        if(!active())return false;
        String line=normalize(raw);
        if(line.startsWith("/") || line.isEmpty())return false;
        var delivery=Inventarmakros.instance.delivery;
        if(line.length()<=LIMIT && delivery.pending.isEmpty())return false;
        var mc=Minecraft.getInstance();
        if(remember)mc.gui.hud.getChat().addRecentChat(line);
        delivery.pending.addAll(split(line));
        delivery.tick(mc);
        return true;
    }
    void clear(){pending.clear();next=0;}
    void tick(Minecraft mc){
        if(pending.isEmpty())return;
        if(!active() || mc.player==null || !mc.player.chatAbilities().canSendMessages()
                || mc.options.chatVisibility().get()!=ChatVisiblity.FULL){clear();return;}
        long now=Inventarmakros.now();
        if(now<next)return;
        next=now+300;
        mc.getConnection().sendChat(pending.removeFirst());
    }
}
