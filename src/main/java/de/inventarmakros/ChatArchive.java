package de.inventarmakros;

import com.google.gson.Gson;
import de.inventarmakros.mixin.ChatAccessor;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.*;

/** Account-local copy of displayed chat only. No sent commands, signatures or executable styles. */
final class ChatArchive {
    static final int LIMIT=1024;
    private static final Gson JSON=new Gson();
    record Entry(String text,String time,GuiMessageSource source){
        LocalTime timestamp(){
            if(time==null)return null;
            try{return LocalTime.parse(time);}catch(java.time.DateTimeException ignored){return null;}
        }
    }
    private Path path;
    private int wait;
    private boolean restored;

    static List<Entry> read(Path file) throws IOException {
        if(!Files.exists(file))return List.of();
        if(Files.size(file)>8_388_608)throw new IOException("Chatarchiv zu groß");
        var entries=JSON.fromJson(Files.readString(file),Entry[].class);
        if(entries==null)return List.of();
        return Arrays.stream(entries).filter(e->e!=null && e.text!=null && e.source!=null)
            .limit(LIMIT).toList();
    }
    static void write(Path file,List<Entry> entries) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp=Files.createTempFile(file.getParent(),"chat-",".tmp");
        try{
            Files.writeString(tmp,JSON.toJson(entries.subList(0,Math.min(LIMIT,entries.size()))));
            try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
    void join(Path settings,boolean externalRestore){
        path=settings.resolveSibling(settings.getFileName().toString().replace(".json","-blockstal-chat.json"));
        // Allow other chat mods to restore first. Old messages must only appear once.
        wait=externalRestore?40:1;
        restored=false;
    }
    void tick(Minecraft mc){
        if(path==null||restored||--wait>0)return;
        restored=true;
        var chat=mc.gui.hud.getChat();
        var messages=((ChatAccessor)chat).inventarmakros$messages();
        int faded=mc.gui.hud.getGuiTicks()-300;
        try{
            var entries=read(path);
            if(entries.isEmpty())return;
            // If another mod already populated the history, keep its formatting and
            // recover our original receipt times, including repeated identical lines.
            var history=messages.stream().filter(m->m.addedTime()<=faded+100).toList();
            if(!history.isEmpty()){
                var byText=new HashMap<String,Deque<Entry>>();
                for(var entry:entries)byText.computeIfAbsent(entry.text,k->new ArrayDeque<>()).add(entry);
                for(var m:history){
                    var times=byText.get(m.content().getString());
                    if(times!=null&&!times.isEmpty())
                        ((ChatTimestamp)(Object)m).inventarmakros$restore(times.removeFirst().timestamp());
                }
                chat.rescaleChat();
                return;
            }
            for(var e:entries){
                if(messages.size()>=LIMIT)break;
                var m=new GuiMessage(faded,Component.literal(e.text),null,e.source,null);
                ((ChatTimestamp)(Object)m).inventarmakros$restore(e.timestamp());
                messages.add(m);
            }
            chat.rescaleChat();
        }catch(IOException|com.google.gson.JsonParseException ex){
            Inventarmakros.LOG.warn("Chatarchiv konnte nicht gelesen werden",ex);
        }
    }
    void close(){
        if(path==null)return;
        Path file=path;
        path=null;
        var chat=(ChatAccessor)Minecraft.getInstance().gui.hud.getChat();
        var entries=new ArrayList<Entry>();
        for(var msg:chat.inventarmakros$messages()){
            if(entries.size()>=LIMIT)break;
            if(!chat.inventarmakros$visible().test(msg))continue;
            String text=msg.content().getString();
            if(text.isBlank()||text.length()>4096)continue;
            var time=((ChatTimestamp)(Object)msg).inventarmakros$receivedAt();
            entries.add(new Entry(text,time==null?null:time.toString(),msg.source()));
        }
        try{
            if(!restored){
                if(entries.isEmpty())return;
                int now=Minecraft.getInstance().gui.hud.getGuiTicks();
                if(chat.inventarmakros$messages().stream().noneMatch(m->now-m.addedTime()>=200))
                    entries.addAll(read(file));
            }
            write(file,entries);
        }catch(IOException|com.google.gson.JsonParseException ex){
            Inventarmakros.LOG.warn("Chatarchiv konnte nicht gespeichert werden",ex);
        }
    }
}
