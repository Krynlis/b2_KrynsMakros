package de.inventarmakros;

import java.time.*;
import java.util.*;
import java.util.regex.*;

/** Player-local data. Amounts are cents, times are epoch milliseconds. */
final class SuiteData {
    static final List<String> PROFILES=List.of("Bauen","Farmen","Kämpfen","Handel");
    static final List<String> WIDGETS=List.of("mcMMO","Quests","Finanzen","Flugzeit","Werkzeug","Votes","Server","Jobs");
    record Tile(boolean visible,int zoom,int opacity,McMmoHud.Position pos) {
        Tile { zoom=Math.clamp(zoom,50,150);opacity=Math.clamp(opacity,20,100); }
    }
    record Objective(String task,int done,int total) {
        String value(){return total>0?done+"/"+total:"Aktiv";}
        double fraction(){return total>0?Math.clamp(done/(double)total,0,1):0;}
    }
    record Quest(int done,int total,long ready,int days,boolean pinned,String task,List<Objective> objectives) {
        Quest {
            // Older profiles only contain the page total and optionally its subtitle.
            if(task==null)task="";
            objectives=objectives==null?List.of():List.copyOf(objectives);
        }
        Quest(int done,int total,long ready,int days,boolean pinned,String task){this(done,total,ready,days,pinned,task,List.of());}
        Quest(int done,int total,long ready,int days,boolean pinned){this(done,total,ready,days,pinned,"");}
        Quest pin() { return new Quest(done,total,ready,days,!pinned,task,objectives); }
    }
    record Entry(long time,long change,long balance) {}
    record Store(long time,Map<String,Integer> stock) {}
    record Material(String id,int need,int have) {
        int missing(){return Math.max(0,need-have);}
    }
    int profile;
    Map<Integer,Map<String,Tile>> layouts=new LinkedHashMap<>();
    Set<String> favorites=new LinkedHashSet<>();
    Map<String,Quest> quests=new LinkedHashMap<>();
    Set<String> importedQuests=new LinkedHashSet<>();
    boolean questAliasesUpdated;
    Map<String,Integer> jobs=new LinkedHashMap<>(), best=new LinkedHashMap<>();
    Map<String,Store> stores=new LinkedHashMap<>();
    Map<String,Map<String,Integer>> shopping=new LinkedHashMap<>();
    Map<String,String> mbNames=new LinkedHashMap<>();
    Map<Integer,String> keys=new LinkedHashMap<>();
    List<Entry> ledger=new ArrayList<>();
    Set<String> votes=new LinkedHashSet<>();
    String voteDay="", size="3x3x1";
    long balance=-1,goal;
    boolean reworkChat=false;
    boolean phoenix=false,phoenixChoice;
    boolean askPhoenix(){return !phoenix && !phoenixChoice;}
    void sharePhoenix(boolean share){
        phoenixChoice=true;
        phoenix=share;
    }
    int warnAt=50;
    boolean ads,afk,duplicates,recordStorage=true,flightWarnings=true,preview=true,voteReminder,toolWarnings=true;
    void normalize(){
        profile=Math.clamp(profile,0,PROFILES.size()-1);
        if(size==null||!size.matches("[1-9]x[1-9](x[1-9])?"))size="3x3x1";
        if(voteDay==null)voteDay="";
        if(layouts==null)layouts=new LinkedHashMap<>();
        layouts.values().removeIf(Objects::isNull);
        layouts.values().forEach(m->m.entrySet().removeIf(e->e.getValue()==null||
            (!"mcMMO".equals(e.getKey())&&!"Jobs".equals(e.getKey())&&e.getValue().pos()==null)));
        // Keep the position of the visible panel when merging old HUD layouts.
        for(var layout:layouts.values()){
            layout.remove("mcMMO-Bossbar");
            var wallet=layout.remove("Guthaben");
            var server=layout.get("Server");
            if(wallet!=null&&(server==null||!server.visible()&&wallet.visible()))
                layout.put("Server",wallet);
        }
        if(favorites==null)favorites=new LinkedHashSet<>();
        if(keys==null)keys=new LinkedHashMap<>();
        if(shopping==null)shopping=new LinkedHashMap<>();
        if(quests==null)quests=new LinkedHashMap<>();
        if(importedQuests==null)importedQuests=new LinkedHashSet<>();
        importedQuests.retainAll(quests.keySet());
        // Earlier journal imports missed the short titles used on the server.
        if(!questAliasesUpdated){
            for(String name:importedQuests){
                var q=quests.get(name);
                if(q!=null&&q.ready==0&&q.days==0&&SHORT_QUEST_NAMES.contains(Rules.key(name)))
                    quests.put(name,new Quest(q.done,q.total,0,defaultDays(name),q.pinned,q.task,q.objectives));
            }
            questAliasesUpdated=true;
        }
        if(jobs==null)jobs=new LinkedHashMap<>();
        if(best==null)best=new LinkedHashMap<>();
        if(stores==null)stores=new LinkedHashMap<>();
        if(mbNames==null)mbNames=new LinkedHashMap<>();
        if(votes==null)votes=new LinkedHashSet<>();
        if(ledger==null)ledger=new ArrayList<>();
    }
    Tile tile(String name) {
        Tile configured=layouts.getOrDefault(profile,Map.of()).get(name);
        if(configured!=null)return configured;
        if(name.equals("mcMMO"))return new Tile(profile!=3,Settings.DEFAULT_HUD_SCALE,Settings.DEFAULT_HUD_OPACITY,Settings.DEFAULT_MC_POSITION);
        if(name.equals("Server"))return new Tile(true,Settings.DEFAULT_HUD_SCALE,Settings.DEFAULT_HUD_OPACITY,new McMmoHud.Position(1,1));
        if(name.equals("Jobs"))return new Tile(true,Settings.DEFAULT_HUD_SCALE,Settings.DEFAULT_HUD_OPACITY,null);
        int n=WIDGETS.indexOf(name);
        boolean visible=name.equals("Quests")||switch(profile){
            case 1->name.equals("Werkzeug");
            case 3->name.equals("Finanzen");
            default->false;
        };
        return new Tile(visible,Settings.DEFAULT_HUD_SCALE,Settings.DEFAULT_HUD_OPACITY,new McMmoHud.Position(n==0||n==3?1:0,switch(n){case 1->0;case 2->0.34;case 3,4->0.72;case 5->0.52;default->0.04;}));
    }
    void put(String name,Tile value){layouts.computeIfAbsent(profile,k->new LinkedHashMap<>()).put(name,value);}
    void switchProfile(Settings s,int next){
        put("mcMMO",new Tile(tile("mcMMO").visible,s.mcScale,s.mcOpacity,s.mcPosition));
        profile=next;
        var m=tile("mcMMO");
        s.mcScale=m.zoom; s.mcOpacity=m.opacity; s.mcPosition=m.pos;
    }
    static String favorite(Settings.Kind kind,String id){return kind.name()+":"+Rules.key(id);}
    static List<Material> calculate(Map<String,Integer> weights,int count,Map<String,Integer> stock){
        var plan=new MixPlan(weights);
        if(!plan.ready()||count<1)return List.of();
        var ids=new ArrayList<>(weights.keySet());
        var amounts=new LinkedHashMap<String,Integer>();
        Map<String,Double> fractions=new HashMap<>();
        int left=count;
        for(String id:ids){
            double exact=count*plan.share(id)/MixPlan.TOTAL;
            int base=(int)Math.floor(exact);
            amounts.put(id,base);left-=base;fractions.put(id,exact-base);
        }
        ids.sort(Comparator.comparingDouble(fractions::get).reversed());
        for(int i=0;i<left;i++)amounts.merge(ids.get(i),1,Integer::sum);
        return amounts.entrySet().stream().map(e->new Material(e.getKey(),e.getValue(),stock.getOrDefault(e.getKey(),0))).toList();
    }

    static String money(long cents){return String.format(Locale.GERMANY,"%,.2f",cents/100.0)+" BT";}
    static long cents(String input){
        String n=input.strip().replace(" ","");
        if(!n.matches("\\d[\\d.,]{0,16}"))return -1;
        if(n.matches("\\d{1,3}([.,]\\d{3})+")) n=n.replace(".","").replace(",","");
        else if(n.contains(",")&&n.contains(".")){
            n=n.lastIndexOf(',')>n.lastIndexOf('.')?n.replace(".",""):n.replace(",","");
        }
        n=n.replace(',','.');
        if(!n.matches("\\d{1,12}(\\.\\d{1,2})?"))return -1;
        return new java.math.BigDecimal(n).movePointRight(2).longValueExact();
    }
    void observeBalance(long value,long now){
        if(value<0||value==balance)return;
        if(balance>=0)ledger.add(new Entry(now,value-balance,value));
        balance=value;
        ledger.removeIf(e->e.time<now-35L*86400000);
    }
    long total(LocalDate from,boolean income){
        long start=from.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return ledger.stream().filter(e->e.time>=start&&(e.change>0)==income).mapToLong(Entry::change).sum();
    }
    void day(LocalDate date){
        if(!date.toString().equals(voteDay)){votes.clear();voteDay=date.toString();}
    }
    boolean hidden(String text){
        return ads&&text.startsWith("[Werbung]")||afk&&
            (text.endsWith(" ist nun abwesend.")||text.endsWith(" ist wieder da.")||
             text.equals("Du bist nun abwesend.")||text.equals("Du bist nicht länger abwesend."));
    }
    void markVote(String player,String name,String site,LocalDate date){
        if(!player.equalsIgnoreCase(name))return;
        day(date);
        votes.add(site.toLowerCase(Locale.ROOT));
    }
    private static final Set<String> SHORT_QUEST_NAMES=Set.of("am grund des brunnens","in die tiefe","wächter des lichts?");
    static int defaultDays(String key){
        String title=Rules.key(key);
        if(SHORT_QUEST_NAMES.contains(title))return 14;
        return switch(title){
            case "tropischer angler"->2;
            case "froschfabrik","deprimierte diener","zwielichtige geschäfte","löchrige adelsangelegenheiten",
                 "der erzfarmer","aufforstung","ein löffelchen voll zucker","gebundene ausgaben","ein hauch magie"->1;
            case "der tornado","ändy enderman","ändy endermen","der schimmernde apfel","phantom der farmwelt?","phantom der farmwelt"->7;
            case "wächter des lichts","wärter des lichts?","wärter des lichts","am grund des brunnens (teil 1)","in die tiefe (teil 2)"->14;
            case "drachenjäger","wilde wesen"->3;
            case "blumenkraft","ushnatz stark","ushnotz stark","brommbatz clever"->5;
            default->0;
        };
    }
    static final Pattern PROGRESS=Pattern.compile("(?iu)^(?:\\[Quests?] *)?(.{2,65}?)\\s*[:»\\-]\\s*(\\d{1,7})\\s*/\\s*(\\d{1,7})[.!]?$");
    static final Pattern BAL=Pattern.compile("(?iu)^(?:\\[[^]]{1,24}] *)?(?:Dein(?:en)? |Your )?(?:Kontostand|Guthaben|Balance|Geld|Konto|Vermögen|Bargeld)(?: beträgt| ist| is)?\\s*[:»]?\\s*(?:BT|\\$)?\\s*([\\d.,]+?)\\s*(?:BT|BlocksTaler|Blockstaler|\\$)?[.!]?$");
    static final Pattern JOB=Pattern.compile("(?iu)^(?:\\[Jobs?] *)?Du bist nun Level (\\d{1,7}) in ([\\p{L} -]{2,36})[.!]?$");
    boolean progress(String name,int done,int total){
        if(name.isBlank()||total<=0||done>total||done<0)return false;
        Quest old=quests.get(name);
        var q=new Quest(done,total,0,old==null?defaultDays(name):old.days,old==null||old.pinned,old==null?"":old.task,
            old==null?List.of():old.objectives);
        return !q.equals(quests.put(name,q));
    }
    void finish(String name,long now){
        var q=quests.getOrDefault(name,new Quest(1,1,0,defaultDays(name),true));
        quests.put(name,new Quest(q.total,q.total,q.days==0?-1:now+q.days*86400000L,q.days,q.days>0&&q.pinned));
    }
    boolean parse(String line,long now,boolean journal){
        var b=BAL.matcher(line);
        if(b.matches()){long old=balance;observeBalance(cents(b.group(1)),now);return old!=balance;}
        var j=JOB.matcher(line);
        if(j.matches()){jobs.put(j.group(2),Integer.parseInt(j.group(1)));return true;}
        var p=PROGRESS.matcher(line);
        return p.matches()&&(journal||quests.containsKey(p.group(1))&&quests.get(p.group(1)).ready()==0&&!importedQuests.contains(p.group(1)))&&
            progress(p.group(1),Integer.parseInt(p.group(2)),Integer.parseInt(p.group(3)));
    }
}
