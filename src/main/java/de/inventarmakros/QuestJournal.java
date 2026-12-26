package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;

/** One command per connection. Only a matching server reply may be opened silently. */
final class QuestJournal {
    static final String COMMAND="quests tagebuch";
    private static final Pattern TITLE=Pattern.compile("(?iu).*(tagebuch|quest[ -]?journal).*");
    private static final Pattern COUNT=Pattern.compile("(?iu)(?<!\\d)(\\d{1,7})\\s*(?:/|von|of)\\s*(\\d{1,7})(?!\\d)");
    private static final Pattern EMPTY=Pattern.compile("(?iu)^(?:du hast (?:aktuell |zurzeit |derzeit )?)?(?:keine (?:aktiven? |offenen? |angenommenen? |laufenden? )?quests?(?: (?:angenommen|akzeptiert|aktiv))?|(?:you have )?no (?:active )?quests?)[.!]?$");
    private static final Pattern ACCEPT=Pattern.compile("(?iu)^(?:\\[Quests?] )?Quest angenommen: (.{1,100})$");
    private static final Pattern QUIT=Pattern.compile("(?iu)^Du hast (?:die )?Quest (.{1,100}?) (?:aufgegeben|abgebrochen)[.!]?$");
    private static final Pattern BULLET=Pattern.compile("^[-•–*»]\\s*.+");
    private long due,until,goalsUntil;
    private boolean automatic,sending;
    private String accepted="";
    private Count goals=Count.ZERO;

    void reset(){
        due=until=goalsUntil=0;
        automatic=sending=false;
        accepted="";goals=Count.ZERO;
    }
    void join(long time){reset();due=time+2000;}
    boolean pending(long time){return until!=0&&time<until;}
    void request(long time){
        due=0;until=time+8000;
        automatic=sending;
    }
    void tick(long time,boolean free,Runnable send){
        if(!free||due==0||time<due)return;
        sending=true;
        try{
            request(time);
            send.run();
        }finally{sending=false;}
    }

    record Count(int done,int total) {
        static final Count ZERO=new Count(0,0);
        Count plus(String line){
            var match=COUNT.matcher(line);
            if(!match.find())return this;
            int n=Integer.parseInt(match.group(1)),max=Integer.parseInt(match.group(2));
            if(n>max||max==0||total>Integer.MAX_VALUE-max)return this;
            return new Count(done+n,total+max);
        }
    }

    // One quest per page, with the quest name on its own line. Text-only goals are active too.
    static Map<String,Count> read(String title,List<String> pages){
        if(pages.isEmpty())return null;
        boolean journal=TITLE.matcher(WarpReader.plain(title)).matches();
        var result=new LinkedHashMap<String,Count>();
        for(String page:pages){
            var lines=page.lines().map(WarpReader::plain).filter(s->!s.isBlank()).toList();
            if(lines.isEmpty())continue;
            String name=lines.getFirst();
            if(pages.size()==1&&lines.size()==1&&EMPTY.matcher(name).matches())return Map.of();
            if(name.length()>100||BULLET.matcher(name).matches()||result.containsKey(name))return null;
            Count sum=Count.ZERO;
            boolean objective=false;
            for(int i=1;i<lines.size();i++){
                String line=lines.get(i);
                objective|=BULLET.matcher(line).matches();
                sum=sum.plus(line);
            }
            if(!journal&&(!objective||sum.total()==0&&SuiteData.defaultDays(name)==0))return null;
            result.put(name,sum);
        }
        return result.isEmpty()?null:result;
    }

    private static void set(SuiteData data,String name,Count count){
        var old=data.quests.get(name);
        boolean pinned=old==null||old.ready()!=0||old.pinned();
        int days=old==null?SuiteData.defaultDays(name):old.days();
        data.quests.put(name,new SuiteData.Quest(count.done(),count.total(),0,days,pinned));
        data.importedQuests.add(name);
    }

    enum Result { UNRELATED, MANUAL, AUTOMATIC }
    Result receive(SuiteData data,String title,List<String> pages,long time){
        if(!pending(time))return Result.UNRELATED;
        var entries=read(title,pages);
        if(entries==null)return Result.UNRELATED;
        // A complete response replaces just the previous server snapshot. Preserve local tasks and cooldowns.
        for(String name:data.importedQuests){
            var previous=data.quests.get(name);
            if(!entries.containsKey(name)&&previous!=null&&previous.ready()==0)data.quests.remove(name);
        }
        data.importedQuests.clear();
        entries.forEach((name,count)->set(data,name,count));
        until=0;accepted="";
        return automatic?Result.AUTOMATIC:Result.MANUAL;
    }

    boolean message(SuiteData data,String line,long time){
        var accept=ACCEPT.matcher(line);
        if(accept.matches()){
            accepted=accept.group(1).strip();
            goalsUntil=time+3000;
            goals=Count.ZERO;
            set(data,accepted,goals);
            return true;
        }
        var quit=QUIT.matcher(line);
        if(quit.matches()&&data.importedQuests.remove(quit.group(1))){
            data.quests.remove(quit.group(1));accepted="";return true;
        }
        if(accepted.isEmpty()||time>=goalsUntil||line.equalsIgnoreCase("Ziele"))return false;
        if(!BULLET.matcher(line).matches()){accepted="";return false;}
        goals=goals.plus(line);
        set(data,accepted,goals);
        return true;
    }
}
