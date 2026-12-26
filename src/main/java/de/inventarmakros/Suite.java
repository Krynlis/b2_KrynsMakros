package de.inventarmakros;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.network.chat.Component;
import static de.inventarmakros.Inventarmakros.now;

final class Suite {
    final Inventarmakros mod;
    Suite(Inventarmakros mod){this.mod=mod;}
    SuiteData data(){return mod.settings.suite;}
    final QuestJournal journal=new QuestJournal();
    long began,firstBalance=-1,checkAt,voteUntil,saveAfter,noticeEnd,blockUntil;
    long lastFlight=-1;
    boolean toolLow;
    String notice="",block="",current="",mbSlot="";
    ServerToggles.State mb=ServerToggles.State.UNKNOWN;
    final Map<String,Integer> initial=new LinkedHashMap<>();
    final Set<String> ready=new HashSet<>(),sites=new LinkedHashSet<>();
    private Screen container;
    private net.minecraft.world.entity.player.Input lastInput;
    private float yaw,pitch;
    private boolean attacking,using,firstJournal;
    private long lastActivity;
    final Sidebar sidebar=new Sidebar();
    final JoinSync sync=new JoinSync();
    private static final Pattern PROGRESS=Pattern.compile("(\\d{1,7})\\s*/\\s*(\\d{1,7})");
    static final Pattern VOTE=Pattern.compile("(?iu)^\\[Vote] Danke an (\\S+) für den Vote auf ([a-z0-9.-]+)!$");
    void reset(){
        if(saveAfter!=0 && mod.settings!=null && mod.settings.enabled)mod.save(mod.settings);
        firstBalance=lastFlight=-1;sidebar.reset();sync.reset();
        journal.reset();
        lastInput=null;lastActivity=0;
        saveAfter=voteUntil=checkAt=noticeEnd=blockUntil=0;
        began=now();mb=ServerToggles.State.UNKNOWN;
        toolLow=false;block=current=notice=mbSlot="";
        initial.clear();ready.clear();sites.clear();container=null;
    }
    void join(){
        sync.start(mod.settings,now());
        journal.join(now());
        firstJournal=true;
        initial.putAll(mod.mmo.data.levels);
        sites.addAll(List.of("minecraft-server.eu","minecraft-serverlist.net","serverliste.net"));
        data().day(LocalDate.now());
        if(data().voteReminder&&data().votes.isEmpty())alert("Heute noch kein Vote markiert");
    }
    void dirty(){if(saveAfter==0)saveAfter=now()+1800;}
    void alert(String text){notice=text;noticeEnd=now()+4800;}
    void balance(long cents){
        if(cents<0)return;
        if(firstBalance<0)firstBalance=cents;
        if(data().balance!=cents){data().observeBalance(cents,System.currentTimeMillis());dirty();}
        sync.received(JoinSync.Step.BALANCE);
    }
    void scoreboard(net.minecraft.world.scores.Objective objective,long time){
        var rows=Sidebar.rows(objective);
        if(!rows.isEmpty()&&McMmo.boardKind(objective.getDisplayName().getString()).isEmpty()){
            sidebar.read(this,rows);
            if(!sidebar.values.isEmpty()||!sidebar.jobs.isEmpty()||firstBalance>=0)sync.received(JoinSync.Step.SIDEBAR);
            mod.flightBalance.flying(mod.toggles.state(ServerToggles.FLY)==ServerToggles.State.ON,time);
        }else sidebar.read(this,List.of());
    }
    void request(String command,long time){
        sync.sent(command,time);
        if(command.equalsIgnoreCase(QuestJournal.COMMAND))journal.request(time);
        if(command.equalsIgnoreCase("vote all"))voteUntil=time+8000;
        if(command.matches("(?i)mb size [1-9]x[1-9](x[1-9])?")){
            data().size=Rules.key(command.substring(8));dirty();
        }
        if(command.matches("(?i)mb select-slot [1-9]\\d?")){
            mbSlot=command.substring(command.lastIndexOf(' ')+1);
        }
    }
    void message(String raw,long time){message(raw,time,false);}
    boolean message(String raw,long time,boolean quietBalance){
        boolean any=false,onlyReadouts=true;
        for(String line:raw.split("\\R")){
            String s=WarpReader.plain(line);
            if(s.isBlank())continue;
            any=true;
            var amount=SuiteData.BAL.matcher(s);
            if(amount.matches()){
                long cents=SuiteData.cents(amount.group(1));
                balance(cents);
                onlyReadouts&=quietBalance&&cents>=0;
                continue;
            }
            if(journal.emptyReply(data(),s,time)){
                sync.received(JoinSync.Step.QUESTS);
                if(journal.changed())dirty();
                continue;
            }
            boolean updated=journal.message(data(),s,time)||data().parse(s,System.currentTimeMillis(),journal.manualPending(time));
            if(updated)dirty();
            onlyReadouts&=updated&&(SuiteData.JOB.matcher(s).matches()||
                data().tile("Quests").visible()&&s.matches(".*\\d+\\s*(?:/|von|of)\\s*\\d+[.!]?$"));
            var vote=VOTE.matcher(s);
            if(vote.matches()&&vote.group(1).equalsIgnoreCase(Minecraft.getInstance().getUser().getName())){
                data().markVote(Minecraft.getInstance().getUser().getName(),vote.group(1),vote.group(2),LocalDate.now());dirty();
            }
            if(time<voteUntil){
                var match=Pattern.compile("https?://([\\w.-]+)").matcher(s);
                while(match.find())sites.add(match.group(1));
            }
        }
        return any&&onlyReadouts;
    }
    void target(Minecraft mc,BlockHitResult hit,String id){
        block="";blockUntil=0;
        if(!data().recordStorage||!id.matches(".*chest|barrel|.*shulker_box"))return;
        if(id.equals("ender_chest"))return;
        var pos=hit.getBlockPos();
        block=mc.level.dimension().identifier().getPath()+" · "+pos.getX()+" "+pos.getY()+" "+pos.getZ();
        blockUntil=now()+2200;
    }
    void open(Screen screen){
        if(screen==container)return;
        current="";container=screen;
        if(screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen ||
           screen instanceof net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen){
            if(now()<blockUntil)current=block;
        }
        blockUntil=0;
    }
    void scan(Minecraft mc,long time){
        if(!(mc.gui.screen() instanceof MenuAccess<?> access))return;
        var menu=access.getMenu();
        boolean journal=access instanceof Screen screen&&screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen&&
            (Rules.key(screen.getTitle().getString()).contains("tagebuch")||
             this.journal.manualPending(time)&&Rules.key(screen.getTitle().getString()).contains("quest"));
        if(!journal && (current.isEmpty()||!data().recordStorage))return;
        var stock=new TreeMap<String,Integer>();
        for(var slot:menu.slots){
            if(slot.container==mc.player.getInventory()||!slot.hasItem())continue;
            var stack=slot.getItem();
            if(journal){
                String name=WarpReader.plain(stack.getHoverName().getString());
                for(Component c:stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines()){
                    var m=PROGRESS.matcher(WarpReader.plain(c.getString()));
                    if(m.find()){
                        if(data().progress(name,Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))))dirty();
                        break;
                    }
                }
            }else stock.merge(BuildingMix.id(stack.getItem()),stack.getCount(),Integer::sum);
        }
        if(journal||current.isEmpty()||!data().recordStorage||!menu.getCarried().isEmpty())return;
        var before=data().stores.get(current);
        if(before==null&&stock.isEmpty())return;
        if(before==null||!before.stock().equals(stock)){
            data().stores.put(current,new SuiteData.Store(System.currentTimeMillis(),stock));
            dirty();
        }
    }
    long hourly(long n){return Math.round(n*3600000.0/Math.max(1000,now()-began));}
    void tick(Minecraft mc,long time){
        if(mc.player==null||mc.level==null||time<checkAt)return;
        checkAt=time+300;
        boolean free=mc.gui.screen()==null&&mc.gui.overlay()==null&&mc.player.isAlive()
                &&mc.isWindowActive()&&!mc.player.isUsingItem()&&mc.player.chatAbilities().canSendCommands();
        // A periodic command must never keep an unattended player active.
        var input=mc.player.input.keyPresses;
        boolean attack=mc.options.keyAttack.isDown(),use=mc.options.keyUse.isDown();
        if(lastInput==null||free&&(!input.equals(lastInput)||yaw!=mc.player.getYRot()||pitch!=mc.player.getXRot()
                ||attacking!=attack||using!=use))lastActivity=time;
        lastInput=input;yaw=mc.player.getYRot();pitch=mc.player.getXRot();attacking=attack;using=use;
        journal.tick(data(),time,free&&sync.ready(time)&&!mod.warps.busy()
                &&(firstJournal||time-lastActivity<QuestJournal.REFRESH_MS),()->{
            firstJournal=false;
            sync.sent(QuestJournal.COMMAND,time);
            mod.sendMacro(QuestJournal.COMMAND);
        });
        if(mod.mmo.data.receivedStats)sync.received(JoinSync.Step.STATS);
        if(mod.mmo.data.receivedTimers)sync.received(JoinSync.Step.COOLDOWNS);
        if(!mod.flightBalance.value(time).isEmpty())sync.received(JoinSync.Step.FLIGHT);
        String query=sync.query(time,free,mod.warps.busy());
        if(query.equals("warps")&&!mod.settings.autoPages){sync.received(JoinSync.Step.WARPS);query="";}
        if(query.equals("homes")&&!mod.settings.autoHomes){sync.received(JoinSync.Step.HOMES);query="";}
        if(!query.isEmpty()){
            sync.sent(query,time);
            mod.sendMacro(query);
        }
        if(mc.gui.screen()==null){container=null;current="";}
        else scan(mc,time);
        var d=data();
        for(var entry:mod.mmo.data.levels.entrySet()){
            String name=entry.getKey();int level=entry.getValue();
            initial.putIfAbsent(name,level);
            if(d.best.getOrDefault(name,-1)<level){d.best.put(name,level);dirty();}
        }
        var tool=mc.player.getMainHandItem();
        boolean low=tool.isDamageableItem()&&tool.getMaxDamage()-tool.getDamageValue()<=d.warnAt;
        if(low&&!toolLow&&d.toolWarnings)alert("Haltbarkeit · "+(tool.getMaxDamage()-tool.getDamageValue())+" übrig");
        toolLow=low;
        long remaining=mod.flightBalance.flyingSeconds(time);
        if(remaining>0&&d.flightWarnings){
            for(int limit:new int[]{10,60,300})if(remaining<=limit&&(lastFlight>limit||lastFlight<0)){
                alert("Flugzeit · "+mod.flightBalance.value(time)+" übrig");break;
            }
        }
        lastFlight=remaining;
        if(!d.voteDay.equals(LocalDate.now().toString())){
            d.day(LocalDate.now());dirty();
            if(d.voteReminder)alert("Neuer Tag · /vote all");
        }
        d.quests.forEach((name,q)->{
            if(q.ready()>0&&q.ready()<=System.currentTimeMillis()){
                if(ready.add(name)&&q.pinned())alert("Quest wieder verfügbar · "+name);
            }else ready.remove(name);
        });
        if(saveAfter!=0&&time>=saveAfter){saveAfter=0;mod.save(mod.settings);}
    }
    static Map<String,String> commands(Settings cfg){
        var items=new LinkedHashMap<String,String>();
        for(var a:OverlayLayout.of(854,176).controls(854,462,cfg).actions())items.put(a.command(),a.label());
        items.put("mb Toggle","MultiBreak wechseln");items.put("bt","Rückweg");items.put("mb","MultiBreak");items.put("mb on","MultiBreak an");items.put("mb off","MultiBreak aus");
        items.put("mb toggle-filter","Abbaufilter");items.put("bal","Kontostand");items.put("sho","Shops");
        items.put("map","Onlinekarte");items.put("vote all","Vote");items.put("petcall","Pet rufen");items.put("petinventory","Pet-Inventar");
        items.put("petinfo","Pet-Status");items.put("petsa","Pet wegschicken");items.put("rg info","Grundstück");
        items.put("jobs browse","Jobauswahl");items.put("jobs stats","Jobstatistik");items.put("quests liste","Questliste");
        items.put("mcstats","Skills");items.put("mccooldown","Cooldowns");items.put("@mix","Baumix");
        items.put("psw","Pet-Lager");items.put("pcst","Pet-Skilltree");items.put("petshop","Pet-Shop");
        items.put("jobs gtop","Job-Rangliste");items.put("mcrank","Skill-Ränge");items.put("mb Get-Filter","Abbaufilter anzeigen");
        items.put("ps hide","Claimblock verstecken");
        for(String id:cfg.suite.mbNames.keySet())if(id.matches("[1-9]\\d?"))items.put("mb Select-Slot "+id,"MultiBreak · "+cfg.suite.mbNames.get(id));
        for(var kind:Settings.Kind.values())for(String id:cfg.listed(kind)){
            String cmd=Rules.command(kind==Settings.Kind.HOMES?"home":kind==Settings.Kind.WARPS?"warp":"filter",id);
            items.put(cmd,kind.title+" · "+id);
        }
        return items;
    }
    static boolean shortcut(int code){
        var mod=Inventarmakros.instance;
        if(mod==null||!mod.active())return false;
        var mc=Minecraft.getInstance();
        if(mc.gui.screen()!=null||mc.gui.overlay()!=null||mc.player==null||!mc.isWindowActive())return false;
        String cmd=mod.settings.suite.keys.get(code);
        if(cmd==null||!commands(mod.settings).containsKey(cmd))return false;
        if(cmd.equals("@mix"))mod.mix.toggle();
        else if(mc.player.chatAbilities().canSendCommands())mod.sendMacro(cmd);
        return true;
    }
}
