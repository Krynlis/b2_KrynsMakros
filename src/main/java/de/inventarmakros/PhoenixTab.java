package de.inventarmakros;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Only participating players exchange daily tags and see the tab indicator. */
public final class PhoenixTab {
    static final String ENDPOINT="https://server.blame-two.de/kryns-makros/v1";
    private static final long HEARTBEAT=480_000, TAB_INTERVAL=60_000, TTL=720_000;
    private static final HexFormat HEX=HexFormat.of();
    private static PhoenixTab current;
    private static CompletableFuture<Void> work=CompletableFuture.completedFuture(null);
    private final String session=UUID.randomUUID().toString().replace("-","");
    private final UUID me;
    private final Map<UUID,Boolean> matches=new HashMap<>();
    private Set<String> members=Set.of();
    private long checked,expires,day;
    private boolean loading,connected;

    private PhoenixTab(UUID me){this.me=me;}

    static String tag(UUID player,long day){
        try{
            byte[] data=("KrynsMakros/1/"+day+"/"+player).getBytes(StandardCharsets.US_ASCII);
            return HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(data),0,16);
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }

    static Set<String> decode(byte[] bytes) throws IOException {
        if(bytes.length%16!=0||bytes.length>4096)throw new IOException("Ungültige Phoenix-Liste");
        var result=new HashSet<String>();
        for(int i=0;i<bytes.length;i+=16)result.add(HEX.formatHex(bytes,i,i+16));
        return Set.copyOf(result);
    }

    private static Set<String> exchange(String body) throws IOException {
        var http=(HttpsURLConnection)URI.create(ENDPOINT).toURL().openConnection();
        http.setInstanceFollowRedirects(false);
        http.setUseCaches(false);
        http.setConnectTimeout(3500);
        http.setReadTimeout(4500);
        http.setRequestMethod("POST");
        http.setRequestProperty("Content-Type","application/octet-stream");
        http.setRequestProperty("User-Agent","KrynsMakros-Phoenix/1");
        http.setDoOutput(true);
        http.setFixedLengthStreamingMode(65);
        try{
            try(var out=http.getOutputStream()){out.write(body.getBytes(StandardCharsets.US_ASCII));}
            if(http.getResponseCode()!=200)throw new IOException("Phoenix offline");
            try(var in=http.getInputStream()){return decode(in.readNBytes(4097));}
        }finally{http.disconnect();}
    }

    static void sync(Inventarmakros mod){
        if(!mod.active()||!mod.settings.suite.phoenix){reset();return;}
        if(current!=null)return;
        current=new PhoenixTab(Minecraft.getInstance().getUser().getProfileId());
        current.refresh(Inventarmakros.now());
    }
    static void reset(){
        if(current==null)return;
        String leave="-"+"0".repeat(32)+current.session;
        current=null;
        work=work.handleAsync((ignored,error)->{
            try{exchange(leave);}catch(IOException ignoredFailure){}
            return null;
        });
    }
    private void refresh(long now){
        if(loading)return;
        loading=true;
        checked=now;
        long utcDay=Math.floorDiv(System.currentTimeMillis(),86400000L);
        String body="+"+tag(me,utcDay)+session;
        work=work.handleAsync((ignored,error)->{
            Set<String> response;
            try{response=exchange(body);}catch(IOException|RuntimeException failure){response=null;}
            var snapshot=response;
            Minecraft.getInstance().execute(()->{
                if(current!=this)return;
                loading=false;
                connected=snapshot!=null;
                if(connected){
                    members=snapshot;matches.clear();day=utcDay;expires=now+TTL;
                }
            });
            return null;
        });
    }
    static void tick(long now){
        if(current!=null&&now-current.checked>=HEARTBEAT)current.refresh(now);
    }
    static String status(){
        if(current==null)return "Aus";
        return current.loading?"Verbinde …":current.connected?"Verbunden":"Offline";
    }
    public static boolean enabled(){
        if(current==null||!Inventarmakros.instance.active())return false;
        long now=Inventarmakros.now();
        if(now-current.checked>=TAB_INTERVAL)current.refresh(now);
        return true;
    }
    private boolean listed(UUID id){
        if(Inventarmakros.now()>=expires)return false;
        return matches.computeIfAbsent(id,key->members.contains(tag(key,day))||members.contains(tag(key,day-1)));
    }
    public static void draw(GuiGraphicsExtractor graphics,int x,int y,PlayerInfo player){
        if(current==null)return;
        var mc=Minecraft.getInstance();
        UUID id=player.getProfile().id();
        boolean own=mc.player!=null ? id.equals(mc.player.getUUID()) : id.equals(mc.getUser().getProfileId());
        if(own || current.listed(id)) Ui.tabLogo(graphics,x,y);
    }
}
