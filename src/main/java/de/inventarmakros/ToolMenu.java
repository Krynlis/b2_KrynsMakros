package de.inventarmakros;

import java.util.*;
import java.util.function.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import static de.inventarmakros.Ui.*;
import static de.inventarmakros.SuiteData.*;

final class ToolMenu extends OverlayDialog {
    private static final String[] PAGES={"Bauplan","MultiBreak","Lager","Rezepte","Shopsuche","Einkaufslisten","Finanzen","Jobs",
        "Quests","mcMMO","MyPet","Grundstück","HUD & Profile","Tasten","Chat & Hinweise","Karte & Votes"};
    private static final String[] GROUPS={"Bauen","Handeln","Spielen","Anpassen"};
    private static final String[] DETAILS={"Baumix kalkulieren","Fläche und Filter","Kisten durchsuchen","Spezialrezepte",
        "Artikel und Preise","Bedarf verwalten","Umsatz und Ziel","Berufe wechseln",
        "Aktive Aufgaben","Sitzung und Rekorde","Begleiter verwalten","Rechte und Claim",
        "Position und Größe","Alt + Taste","Meldungen filtern","Links und Erinnerung"};
    private static final Icon[] ICONS={Icon.CUBE,Icon.PICK,Icon.CHEST,Icon.BENCH,Icon.FILTER,Icon.BAG,Icon.CLOCK,Icon.SMITHING,
        Icon.BOOK,Icon.WING,Icon.PLANT,Icon.HOME,Icon.FLAG,Icon.ADD,Icon.BUBBLE,Icon.REFRESH};
    private final Minecraft mc=Minecraft.getInstance();
    private final Inventarmakros mod;
    private final Suite live;
    private final Screen screen;
    private final Settings cfg;
    private final SuiteData d;
    private final Box card,fieldBox;
    private final List<Hit> hits=new ArrayList<>();
    private final List<Row> rows=new ArrayList<>();
    private record Hit(Box box,Runnable run){}
    private record Action(String text,Runnable run){}
    private record Row(String label,List<Action> actions){}
    private record Item(String id,String name,String terms){}
    private final List<Item> catalog=new ArrayList<>();
    private List<Item> found=List.of();
    private String previousSearch;
    private int page=-1,offset,visible;
    private String note="",prompt="",binding="",list="",selectedQuest="";
    private EditBox field;
    private Consumer<String> apply;
    private Dashboard dashboard;
    private boolean done,confirmClear,tourRequested;
    boolean tourRequested(){return tourRequested;}
    private int blocks=1250;
    private String price="—";
    private List<String> sizes=List.of("2x2x1","2x2x2","3x3x1","3x3x3","4x4x3");
    private List<String> slots=List.of();
    private boolean verifiedSizes;
    private final Map<String,String> commands;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd.MM. HH:mm");
    static String stamp(long time){return DATE.format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()));}

    ToolMenu(Inventarmakros mod,Screen screen,int start){
        this.mod=mod;this.screen=screen;cfg=mod.settings;live=mod.suite;d=cfg.suite;
        commands=Suite.commands(cfg);
        int width=Math.min(424,screen.width-12),height=Math.min(272,screen.height-12);
        card=new Box((screen.width-width)/2,(screen.height-height)/2,width,height);
        fieldBox=card.part(8,40,width-90,16);
        go(start);
    }
    void dispose(){Ui.releaseInput(screen,field);field=null;}
    private String value(){return field==null?"":field.getValue().strip();}
    private void input(String label,String initial,Consumer<String> save){
        dispose();prompt=label;apply=save;
        field=Ui.input(cfg.face.select(mc.font),fieldBox,initial,label);
        field.setMaxLength(100);
        field.setResponder(s->offset=0);
    }
    private void save(){live.dirty();note="Übernommen";}
    private void send(String command){
        if(!command.isBlank()&&command.length()<240&&!command.contains("\n")){
            mod.submit(screen,command);dispose();done=true;
        }
    }
    private Action act(String text,Runnable run){return new Action(text,run);}
    private Action cmd(String label,String command){return act(label,()->send(command));}
    private void row(String name,Action...actions){rows.add(new Row(name,List.of(actions)));}
    private void toggle(String name,boolean v,Runnable run){row(name,act(v?"An":"Aus",()->{run.run();save();}));}
    private void go(int n){
        dispose();page=n;offset=0;note=prompt=binding="";apply=null;confirmClear=false;
        if(page!=5&&page!=4)list="";
        if(page!=8)selectedQuest="";
        switch(n){
            case 0->input("Maße in Blöcken · Länge x Breite x Höhe","250x5",s->{
                int v=volume(s);if(v==0){note="1 bis 10.000.000 Blöcke";return;}
                blocks=v;note="Berechnet · "+blocks+" Blöcke";
            });
            case 1->{
                input("Block oder Variable für den Abbaufilter","",s->{if(!s.isEmpty())send("mb Set-Filter "+s);});
                if(mod.active())lookup(true);
            }
            case 2->input("Suche nach Item oder Koordinaten","",s->{});
            case 4->input("Item oder Verzauberung · DE / EN","",s->{if(!s.isEmpty())send("shs "+s);});
            case 5->input("Name einer neuen Einkaufsliste","",s->{
                if(s.isBlank())return;
                list=s;d.shopping.putIfAbsent(list,new LinkedHashMap<>());save();openList();
            });
            case 6->input("Sparziel in BT · 0 entfernt das Ziel",d.goal==0?"":money(d.goal).replace(" BT",""),s->{
                long amount=cents(s);if(amount<0){note="Ungültiger Betrag";return;}d.goal=amount;save();
            });
            case 8->input("Questname zum Anheften","",s->{if(!s.isEmpty()){d.quests.putIfAbsent(s,new Quest(0,1,0,defaultDays(s),true));editQuest(s);save();}});
            case 13->input("Aktion, Home oder Warp suchen","",s->{});
        }
    }
    private void lookup(boolean size){
        var connection=mc.getConnection();if(connection==null)return;
        Inventarmakros.complete(connection,size?"/mb size ":"/mb Select-Slot ").whenComplete((result,err)->mc.execute(()->{
            if(page!=1||done||connection!=mc.getConnection())return;
            if(err==null&&result!=null){
                var options=result.getList().stream().map(s->s.getText().toLowerCase(Locale.ROOT))
                    .filter(s->s.matches(size?"[1-9]x[1-9](x[1-9])?":"[1-9][0-9]?")).distinct().toList();
                if(!options.isEmpty()){if(size){sizes=options;verifiedSizes=true;}else slots=options;}
            }
            if(size)lookup(false);
        }));
    }
    static int volume(String s){
        if(!s.matches("(?i)[1-9]\\d{0,7}(\\s*[x×*]\\s*[1-9]\\d{0,7}){0,2}"))return 0;
        long total=1;for(String n:s.split("(?i)\\s*[x×*]\\s*")){
            total*=Integer.parseInt(n);if(total>10000000)return 0;
        }return (int)total;
    }
    private void search(String term){
        go(4);field.setValue(term);field.setHighlightPos(0);
    }
    private static String label(String id){
        var key=Identifier.tryParse(id);
        if(key==null)return id;
        return BuiltInRegistries.ITEM.getValue(key).getDefaultInstance().getHoverName().getString();
    }
    private void loadCatalog(){
        if(!catalog.isEmpty())return;
        var index=MixSearch.current();
        for(var item:BuiltInRegistries.ITEM){
            var stack=item.getDefaultInstance();if(stack.isEmpty())continue;
            String name=stack.getHoverName().getString(),id=BuildingMix.id(item);
            catalog.add(new Item(id,name,index.terms(id,name,item.getDescriptionId())));
        }
    }
    private void plan(){
        var stock=mc.player==null?Map.<String,Integer>of():BuildingMix.inventory(mc.player.getInventory(),cfg.mixSlot,true);
        var needed=calculate(cfg.mixes.current(),blocks,stock);
        if(needed.isEmpty()){row("Zuerst eine Mischung per Rechtsklick auf Baumix speichern.");return;}
        row(cfg.mixes.selected()+" · "+blocks+" Blöcke",act("Liste speichern",()->{
            String key=cfg.mixes.selected()+" · "+blocks;
            var missing=new LinkedHashMap<String,Integer>();
            for(var item:needed)if(item.missing()>0)missing.put(item.id(),item.missing());
            if(missing.isEmpty()){note="Alle Materialien vorhanden";return;}
            int i=2;String base=key;while(d.shopping.containsKey(key))key=base+" ("+(i++)+")";
            d.shopping.put(key,missing);list=key;openList();save();
        }));
        row("Material    ·    Bedarf    /    nutzbarer Vorrat    /    fehlt");
        for(var item:needed){
            String name=label(item.id());
            row(name+"    ·    "+item.need()+"   /   "+item.have()+"   /   "+item.missing(),act("Suchen",()->search(name)));
        }
    }
    private void multi(){
        row("MultiBreak  ·  "+(live.mb==ServerToggles.State.UNKNOWN?"–":d.size),cmd("An","mb on"),cmd("Aus","mb off"),cmd("Menü","mb"));
        row("Abbaufilter",cmd("Status","mb Get-Filter"),cmd("Wechseln","mb toggle-filter"),cmd("Löschen","mb Remove-Filter"));
        toggle("Vorschau am Fadenkreuz · zentrierte Vorderfläche",d.preview,()->d.preview=!d.preview);
        row(verifiedSizes?"Maße laut Server":"Beispiele · Freigabe im Servermenü prüfen",act("Eigene Maße",()->input("Breite x Höhe x Tiefe",d.size,s->{
            if(s.matches("[1-9]x[1-9](x[1-9])?"))send("mb size "+s);else note="Beispiel 3x3x1";
        })));
        for(String size:sizes){
            int[] dim=Dashboard.dimensions(size);
            row(size+"   ·   "+(dim[0]*dim[1]*dim[2])+" Blöcke",act("Anwenden",()->send("mb size "+size)));
        }
        row("Serverprofile · Namen bleiben lokal",act("Slot wählen",()->input("Slotnummer",live.mbSlot,s->{if(s.matches("[1-9]\\d?"))send("mb Select-Slot "+s);})));
        Set<String> all=new LinkedHashSet<>(slots);all.addAll(d.mbNames.keySet());if(!live.mbSlot.isEmpty())all.add(live.mbSlot);
        if(all.isEmpty())all.add("1");
        for(String id:all)row("Slot "+id+" · "+d.mbNames.getOrDefault(id,"Ohne Namen"),cmd("Wählen","mb Select-Slot "+id),
            act("Name",()->input("Profilname",d.mbNames.getOrDefault(id,""),s->{d.mbNames.put(id,s);save();})));
    }
    private void storage(){
        toggle("Geöffnete Blocklager lokal merken",d.recordStorage,()->d.recordStorage=!d.recordStorage);
        row(d.stores.size()+" Orte · letzter beobachteter Inhalt",act(confirmClear?"Bestätigen":"Alle löschen",()->{
            if(confirmClear){d.stores.clear();save();}confirmClear=!confirmClear;
        }));
        String q=MixSearch.normalize(value());
        if(!q.isBlank())loadCatalog();
        for(var e:d.stores.entrySet()){
            var stock=e.getValue().stock();
            if(q.isEmpty()||MixSearch.normalize(e.getKey()).contains(q)){
                row(e.getKey()+" · "+stamp(e.getValue().time()),act("Inhalt",()->field.setValue(e.getKey())),act("Entfernen",()->{d.stores.remove(e.getKey());save();}));
                if(!q.isEmpty())stock.forEach((id,num)->row(label(id)+" × "+num));
            }else for(var item:catalog)if(stock.containsKey(item.id)&&item.terms.contains(q))
                row(stock.get(item.id)+" × "+item.name+"    ·    "+e.getKey());
        }
    }
    private void shop(){
        row("Übersicht und Artikel am Shopschild",cmd("Shops","sho"),cmd("Details","sii"));
        row("Preis pro Stück und Stack · "+price,act("Rechnen",()->input("Gesamtpreis / Menge / Stackgröße","750 / 16 / 64",s->{
            String[] p=s.replace(" ","").split("/");
            if(p.length!=3||cents(p[0])<0||volume(p[1])==0||volume(p[2])==0){note="Beispiel 750 / 16 / 64";return;}
            double unit=cents(p[0])/(double)volume(p[1]);
            price=money(Math.round(unit))+" · "+money(Math.round(unit*volume(p[2])));go(4);
        })));
        if(!prompt.startsWith("Item"))return;
        String q=MixSearch.normalize(value());
        if(q.isBlank()){row("Suche z. B. nach Kies, gravel oder Schutz.");return;}
        loadCatalog();
        if(!q.equals(previousSearch)){
            previousSearch=q;found=catalog.stream().filter(i->i.terms.contains(q)).toList();
        }
        if(found.isEmpty())row("Enter sucht den eingegebenen Begriff direkt beim Server.");
        for(var item:found)row(item.name+" · "+item.id.substring(item.id.indexOf(':')+1),cmd("Suchen","shs "+item.name),
            act("+ Liste",()->{
                if(list.isEmpty())list="Einkauf";
                d.shopping.computeIfAbsent(list,k->new LinkedHashMap<>()).merge(item.id,1,Integer::sum);
                save();note="Hinzugefügt · "+list;
            }));
    }
    private void openList(){
        page=5;offset=0;
        input("Artikel suchen und zur Liste hinzufügen","",this::search);
    }
    private void lists(){
        if(list.isEmpty()){
            for(String key:d.shopping.keySet())row(key+" · "+d.shopping.get(key).size()+" Posten",act("Öffnen",()->{list=key;openList();}));
            return;
        }
        row(list,act("Alle Listen",()->{list="";go(5);}),act(confirmClear?"Bestätigen":"Löschen",()->{
            if(!confirmClear){confirmClear=true;return;}d.shopping.remove(list);list="";go(5);save();
        }));
        var items=d.shopping.get(list);
        items.forEach((id,num)->row(label(id)+" × "+num,act("Suche",()->search(label(id))),
            act("Menge",()->input("Menge",String.valueOf(num),s->{int n=volume(s);if(n>0){items.put(id,n);openList();save();}})),
            act("Erledigt",()->{items.remove(id);save();})));
    }
    private void finance(){
        row("Kontostand · "+(d.balance<0?"unbekannt":money(d.balance)),cmd("Aktualisieren","bal"));
        if(d.goal>0)row("Sparziel "+money(d.goal)+" · "+(d.balance<0?"–":Math.min(100,Math.round(100.0*d.balance/d.goal))+" %"));
        if(live.firstBalance>=0)row("Saldo pro Stunde · "+money(live.hourly(d.balance-live.firstBalance)));
        LocalDate day=LocalDate.now();
        var dates=List.of(day,day.with(DayOfWeek.MONDAY),day.withDayOfMonth(1));
        var periods=List.of("Heute","Diese Woche","Dieser Monat");
        for(int i=0;i<dates.size();i++){
            LocalDate date=dates.get(i);
            row(periods.get(i)+"     + "+money(d.total(date,true))+"    /    "+money(d.total(date,false)));
        }
        row("Änderungen zwischen Kontoständen · letzte 35 Tage");
        for(var e:d.ledger.reversed())row(stamp(e.time())+"     "+(e.change()>0?"+":"")+money(e.change())+"   →   "+money(e.balance()));
    }
    private void editQuest(String name){
        selectedQuest=name;
        var q=d.quests.get(name);
        offset=0;
        input("Stand / Ziel / Tage Wartezeit · 0 für einmalig",q.done()+"/"+Math.max(1,q.total())+"/"+q.days(),s->{
            if(!s.matches("\\d{1,7}/\\d{1,7}/\\d{1,3}")){note="Beispiel 12/20/7";return;}
            var p=Arrays.stream(s.split("/")).mapToInt(Integer::parseInt).toArray();
            if(p[0]>p[1]||p[1]==0){note="Fortschritt prüfen";return;}
            d.quests.put(name,new Quest(p[0],p[1],0,p[2],q.pinned(),q.task(),q.objectives()));go(8);save();
        });
    }
    private void quests(){
        row("Server",cmd("Tagebuch","quests tagebuch"),cmd("Alle Quests","quests liste"),cmd("Reisen","warp quests"));
        if(!selectedQuest.isEmpty()){
            String name=selectedQuest;
            row(name,act("Erledigt",()->{d.finish(name,System.currentTimeMillis());go(8);save();}),
                act("Entfernen",()->{d.quests.remove(name);d.importedQuests.remove(name);go(8);save();}));
            row("Erledigt startet die lokale Wartezeit mit gespeicherten Werten.");
            return;
        }
        if(d.quests.isEmpty())row("Tagebuch öffnen oder oben eine Quest eintragen.");
        long wallTime=System.currentTimeMillis();
        d.quests.forEach((name,q)->{
            String title=Dashboard.questTitle(name,q,wallTime);
            if(q.ready()<=0)title+=" · "+(q.ready()<0?"Erledigt":q.total()==0?"Aktiv":q.done()+"/"+q.total());
            row(title,act(q.pinned()?"Lösen":"Anheften",()->{d.quests.put(name,q.pin());save();}),
                act("Ändern",()->editQuest(name)),cmd("Nehmen","quests nehmen "+name));
        });
    }
    private void stats(){
        row("Server",cmd("Level","mcstats"),cmd("Ränge","mcrank"),cmd("Zeiten","mccooldown"));
        row("Skill   ·   Level   /   Zuwachs   /   XP je Stunde   /   Rekord");
        var data=mod.mmo.data;
        for(var key:data.ordered(cfg.mcOrder)){
            Integer level=data.levels.get(key);if(level==null)continue;
            String xp=data.gained.containsKey(key)?""+live.hourly(data.gained.get(key)):"–";
            row(key+"   ·   "+level+"    /    +"+Math.max(0,level-live.initial.getOrDefault(key,level))+"    /    "+xp+"    /    "+d.best.getOrDefault(key,level));
        }
        row("XP je Stunde benötigt zwei absolute XP-Meldungen.");
    }
    private void keys(){
        row("Wählen, dann Taste drücken · Escape bricht ab");
        commands.forEach((cmd,name)->{
            if(!binding.isEmpty()&&!binding.equals(cmd)||!Rules.key(name+" "+cmd).contains(Rules.key(value())))return;
            Integer k=d.keys.entrySet().stream().filter(e->e.getValue().equals(cmd)).map(Map.Entry::getKey).findFirst().orElse(null);
            String key=k==null?"Belegen":"Alt + "+InputConstants.Type.KEYBOARD.getOrCreate(k).getDisplayName().getString();
            row(name,act(binding.equals(cmd)?"Taste …":key,()->{binding=cmd;offset=0;dispose();}),
                act("Lösen",()->{d.keys.values().removeIf(cmd::equals);go(13);save();}));
        });
    }
    private void populate(){
        rows.clear();
        switch(page){
            case 0->plan();
            case 1->multi();
            case 2->storage();
            case 3->{
                row("Lichtblock · Fackel mittig, außen acht Glasscheiben",cmd("Werkbank","wb"));
                row("Weinender Obsidian · 1 Obsidian und 1 Ghastträne",act("Ghastträne",()->search("Ghastträne")));
                row("Kolben · Bruchstein durch Tiefenschiefer ersetzen");
                row("Werfer · Bruchstein durch Tiefenschiefer ersetzen");
                row("Unsichtbare Rahmen · bis zu 64 Rahmen fallen lassen");
                row("Mit einem Wurftrank der Unsichtbarkeit treffen.");
                row("Rezepte und Anordnungen",act("Anleitung",()->{
                    dispose();done=true;
                    net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(screen,java.net.URI.create("https://www.blockstal.de/infos-regeln-faq-mehr/eigene-crafting-rezepte"),false);
                }));
            }
            case 4->shop();
            case 5->lists();
            case 6->finance();
            case 7->{
                row("Berufe auf dem Server",cmd("Auswahl","jobs browse"),cmd("Statistik","jobs stats"));
                row("Jobcenter",cmd("Reisen","warp jobcenter"),cmd("Rangliste","jobs gtop"));
                row("Zuletzt gemeldete Joblevel");
                d.jobs.forEach((job,level)->{
                    var xp=live.sidebar.jobs.get(job);
                    String text=xp==null||xp.level()!=level||xp.xp().isEmpty()?"":" · "+xp.xp()+" XP";
                    row(job+" · Level "+level+text,cmd("Top","jobs top "+job));
                });
            }
            case 8->quests();
            case 9->stats();
            case 10->{
                row("Begleiter",cmd("Rufen","petcall"),cmd("Wegschicken","petsa"));
                row("Ausrüstung",cmd("Status","petinfo"),cmd("Inventar","petinventory"));
                row("Verwaltung",cmd("Lager","psw"),cmd("Skilltree","pcst"),cmd("Petshop","petshop"));
            }
            case 11->{
                row("Gebiet und Mitglieder · Verwaltung im Chat",cmd("Info","rg info"));
                row("Claimblock",cmd("Verstecken","ps hide"),act("Zeigen",()->{
                    confirmClear=true;note="Achtung · Ein Block an dieser Stelle kann ersetzt werden.";
                }));
                if(confirmClear)row("Vorhandenen Block möglicherweise ersetzen?",cmd("Bestätigen","ps unhide"));
            }
            case 12->{
                row("Aktiv · "+PROFILES.get(d.profile),act("HUD bearbeiten",()->dashboard=new Dashboard(mod,cfg,true)));
                for(int i=0;i<PROFILES.size();i++){
                    int index=i;
                    row(PROFILES.get(i),act(i==d.profile?"Aktiv":"Wechseln",()->{d.switchProfile(cfg,index);save();}));
                }
                row("Profile merken Position, Größe, Sichtbarkeit und Deckkraft.");
            }
            case 13->keys();
            case 14->{
                row("Tab-Liste · server.blame-two.de sieht IP und tägliche Kennung");
                toggle("Phoenix mit anderen teilen · "+PhoenixTab.status(),d.phoenix,()->{
                    d.sharePhoenix(!d.phoenix);
                    PhoenixTab.sync(mod);
                });
                toggle("Rework Chat",d.reworkChat,()->d.reworkChat=!d.reworkChat);
                toggle("Zeitstempel",cfg.chatTimestamps,()->{
                    cfg.chatTimestamps=!cfg.chatTimestamps;
                    mc.gui.hud.getChat().rescaleChat();
                });
                row("Chat · ausblenden");
                toggle("Werbung",d.ads,()->d.ads=!d.ads);
                toggle("Abwesenheit",d.afk,()->d.afk=!d.afk);
                toggle("Direkte Wiederholungen",d.duplicates,()->d.duplicates=!d.duplicates);
                toggle("Flugzeit · 5 Minuten, 1 Minute, 10 Sekunden",d.flightWarnings,()->d.flightWarnings=!d.flightWarnings);
                toggle("Werkzeugwarnung · "+d.warnAt+" Rest",d.toolWarnings,()->d.toolWarnings=!d.toolWarnings);
                row("Schwelle",act("25",()->{d.warnAt=25;save();}),act("50",()->{d.warnAt=50;save();}),act("100",()->{d.warnAt=100;save();}));
            }
            case 15->{
                row("Onlinekarte",act("Öffnen",()->{
                    dispose();done=true;
                    net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(screen,java.net.URI.create("https://map.blockstal.de/"),false);
                }),cmd("Chatlink","map"));
                row("Vote-Links im Chat",cmd("Voteseiten","vote all"));
                toggle("Tägliche Vote-Erinnerung",d.voteReminder,()->d.voteReminder=!d.voteReminder);
                row("Heute · eigene Bestätigungen oder manuell abhaken");
                Set<String> names=new LinkedHashSet<>(live.sites);names.addAll(d.votes);
                if(names.isEmpty()||names.stream().anyMatch(x->x.startsWith("Vote ")))names.addAll(List.of("Vote 1","Vote 2","Vote 3"));
                for(String name:names)toggle(name,d.votes.contains(name),()->{if(!d.votes.add(name))d.votes.remove(name);});
            }
        }
    }

    private boolean back(){
        if(dashboard!=null){dashboard=null;save();return false;}
        if(!binding.isEmpty()){go(13);return false;}
        if(page==-1){dispose();return true;}
        if(page==4&&!list.isEmpty()){openList();return false;}
        if(page==8&&!selectedQuest.isEmpty()){go(8);return false;}
        if(page==5&&!list.isEmpty()){list="";go(5);return false;}
        go(-1);return false;
    }
    void character(CharacterEvent e){if(field!=null)field.charTyped(e);}
    @Override boolean key(KeyEvent key){
        if(key.isEscape())return back();
        if(dashboard!=null)return false;
        if(!binding.isEmpty()){
            String id=InputConstants.Type.KEYBOARD.getOrCreate(key.key()).getName();
            if(id.contains("alt")||id.contains("control")||id.contains("shift"))return false;
            if(d.keys.containsKey(key.key())&&!binding.equals(d.keys.get(key.key()))){note="Taste bereits belegt";return false;}
            d.keys.values().removeIf(binding::equals);d.keys.put(key.key(),binding);
            go(13);save();return false;
        }
        if(field!=null){
            if(key.isConfirmation())apply.accept(value());else field.keyPressed(key);
        }else if(key.isDown()||key.isUp())scroll(key.isDown()?-1:1);
        return done;
    }
    void move(double x,double y){if(dashboard!=null)dashboard.drag(x,y);}
    boolean press(MouseButtonEvent e){
        if(dashboard!=null){if(dashboard.click(e.x(),e.y())){dashboard=null;save();}return false;}
        if(field!=null&&fieldBox.has(e.x(),e.y())){field.mouseClicked(e,false);return false;}
        return click(e.x(),e.y());
    }
    @Override boolean click(double x,double y){
        for(Hit hit:hits)if(hit.box.has(x,y)){hit.run.run();hits.clear();break;}
        return done;
    }
    @Override void scroll(double dy){if(dashboard==null)offset=Math.clamp(offset-(int)Math.signum(dy)*2,0,Math.max(0,rows.size()-visible));}
    @Override void release(){if(dashboard!=null)dashboard.release();}
    private void button(Ui ui,Box box,String label,Runnable run){
        ui.button(box,label);hits.add(new Hit(box,run));
    }
    @Override void draw(Ui ui,int width,int height){throw new IllegalStateException("ToolMenu needs graphics");}
    void render(Ui ui,GuiGraphicsExtractor g,int mx,int my,float delta){
        hits.clear();
        g.nextStratum();
        if(dashboard!=null){dashboard.draw(g,ui,mx,my,Inventarmakros.now());return;}
        g.fill(0,0,screen.width,screen.height,0x99050910);
        int w=card.w(),h=card.h(),footer=h-26;
        ui.dialog(card,footer);
        ui.fit(card.part(8,4,w-108,17),page<0?"Kryn´s Makros   /   Übersicht":GROUPS[page/4]+"   /   "+PAGES[page],ACCENT,TITLE);
        ui.right(card.part(w-99,4,91,17),PROFILES.get(d.profile)+" · 2.0",MUTED,CAPTION);
        ui.fill(card.part(8,23,w-16,1),BORDER);
        if(page<0){
            int col=(w-16-9)/4,rh=(footer-51)/4;
            for(int i=0;i<4;i++)ui.fit(card.part(9+i*(col+3),26,col,14),GROUPS[i],ACCENT,CAPTION);
            for(int i=0;i<PAGES.length;i++){
                int target=i;
                Box box=card.part(8+(i/4)*(col+3),43+(i%4)*rh,col,rh-3);
                ui.buttonBase(box);
                ui.glyph(ICONS[i],box.x()+5,box.y()+5,8);
                ui.fit(box.part(17,2,col-20,14),PAGES[i],TEXT,BODY);
                ui.fit(box.part(5,16,col-9,rh-21),DETAILS[i],TEXT,CAPTION);
                hits.add(new Hit(box,()->go(target)));
            }
        }else{
            int start=29;
            if(field!=null){
                ui.fit(card.part(8,25,w-16,13),prompt,MUTED,CAPTION);
                ui.dialogInput(fieldBox,true);
                field.extractRenderState(g,mx,my,delta);
                button(ui,card.control(w-78,42,70),switch(page){case 0->"Berechnen";case 4->prompt.startsWith("Item")?"Suchen":"Berechnen";case 2,13->"Leeren";default->"Übernehmen";},()->{
                    if(page==2||page==13)field.setValue("");else apply.accept(value());
                });start=61;
            }
            populate();visible=Math.max(1,(footer-start-14)/16);
            offset=Math.clamp(offset,0,Math.max(0,rows.size()-visible));
            for(int i=0;i<visible&&i+offset<rows.size();i++){
                var r=rows.get(offset+i);
                var b=card.part(8,start+i*16,w-18,15);
                if(i%2==0)ui.fill(b,0x0CFFFFFF);
                int right=b.w()-2;
                for(var a:r.actions.reversed()){
                    int width=Math.clamp(10+a.text.length()*4,43,78);
                    right-=width;
                    button(ui,b.control(right,1,width),a.text,a.run);right-=3;
                }
                int inset=4;
                if(page==1&&r.label.matches("[1-9]x[1-9](x[1-9])? .*")){
                    var dim=Dashboard.dimensions(r.label.split(" ")[0]);
                    int step=Math.max(1,13/Math.max(dim[0],dim[1])),side=Math.max(1,step-1);
                    for(int y=0;y<dim[1];y++)for(int x=0;x<dim[0];x++)
                        ui.fill(b.part(4+x*step,(15-dim[1]*step)/2+y*step,side,side),ACCENT);
                    inset=21;
                }
                ui.fit(b.part(inset,0,Math.max(12,right-inset-2),15),r.label,r.actions.isEmpty()?MUTED:TEXT,BODY);
            }
            if(rows.size()>visible){
                int length=visible*16,thumb=Math.max(5,length*visible/rows.size());
                ui.fill(card.part(w-7,start,1,length),BORDER);
                ui.fill(card.part(w-7,start+offset*(length-thumb)/(rows.size()-visible),1,thumb),ACCENT);
                ui.right(card.part(w-80,footer-14,70,12),(offset+1)+"–"+Math.min(rows.size(),offset+visible)+" / "+rows.size(),MUTED,CAPTION);
            }
            if(rows.isEmpty())ui.caption(card.part(8,start,w-16,24),"Noch keine Einträge",MUTED);
            ui.fit(card.part(8,footer-14,w-96,12),note,ACCENT,CAPTION);
        }
        if(page>=0)button(ui,card.control(8,h-19,66),"Zurück",()->back());
        else {
            ui.fit(card.part(8,h-21,w-180,16),"BlocksTal.de   ·   "+cfg.theme.label,MUTED,CAPTION);
            button(ui,card.control(w-164,h-19,83),"Einführung",()->{dispose();tourRequested=true;});
        }
        button(ui,card.control(w-77,h-19,69),"Schließen",()->{dispose();done=true;});
    }
}
