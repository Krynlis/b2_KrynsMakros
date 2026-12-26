package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;

/** Only replies to our own command can be consumed without opening a screen. */
final class QuestJournal {
    static final String COMMAND="quests tagebuch";
    private static final Pattern TITLE=Pattern.compile("(?iu).*(tagebuch|quest[ -]?journal).*");
    private static final Pattern COUNT=Pattern.compile("(?iu)(?<!\\d)(\\d{1,7})\\s*(?:/|von|of)\\s*(\\d{1,7})(?!\\d)");
    private static final Pattern EMPTY=Pattern.compile("(?iu)^(?:du hast (?:aktuell |zurzeit |derzeit )?)?(?:keine (?:aktiven? |offenen? |angenommenen? |laufenden? )?quests?(?: (?:angenommen|akzeptiert|aktiv))?|(?:you have )?no (?:active )?quests?)[.!]?$");
    private static final String STATUS="(angenommen|akzeptiert|abgeschlossen|beendet|aufgegeben|abgebrochen)";
    private static final Pattern HEADER=Pattern.compile("(?iu)^(?:Quest\\s+)?(?:erfolgreich\\s+)?"+STATUS+"\\s*[:»]\\s*(.{1,104}?)$");
    private static final Pattern SENTENCE=Pattern.compile("(?iu)^(?:Du hast (?:die )?Quest|Quest)\\s+(.{1,104}?)\\s+(?:wurde\\s+)?(?:erfolgreich\\s+)?"+STATUS+"[.!]?$");
    // A book requested before a chat event must not undo the newer change.
    private final Set<String> changedDuringRequest=new HashSet<>();
    private static final Pattern BULLET=Pattern.compile("^[-•–*»]\\s*.+");
    private long due,until,goalsUntil;
    private boolean automatic,sending,changed,displayedProgress;
    private String accepted="";
    private Map<String,Page> pages=new LinkedHashMap<>();

    void reset(){
        due=until=goalsUntil=0;
        automatic=sending=changed=displayedProgress=false;
        accepted="";pages.clear();changedDuringRequest.clear();
    }
    void join(long time){reset();due=time+2000;}
    boolean pending(long time){return until!=0&&time<until;}
    boolean changed(){return changed;}
    boolean sending(){return sending;}
    boolean emptyReply(SuiteData data,String line,long time){
        if(!pending(time)||!automatic)return false;
        String text=line.replaceFirst("(?iu)^\\[Quests?]\\s*","");
        return EMPTY.matcher(text).matches()&&receive(data,"Tagebuch",List.of(text),time)==Result.AUTOMATIC;
    }
    boolean manualPending(long time){return !automatic&&pending(time);}
    void request(long time){
        due=0;until=time+8000;changedDuringRequest.clear();
        automatic=sending;
    }
    // Only hide a counter if its exact goal was matched and is shown by the selected HUD.
    boolean displayedProgress(){return displayedProgress;}
    private boolean applyProgress(SuiteData data,String name,Page page,String line){
        boolean updated=set(data,name,page);
        displayedProgress=updated&&data.tile("Quests").visible()&&data.quests.get(name).pinned()
                &&line.matches("(?iu).*\\d+\\s*(?:/|von|of)\\s*\\d+[\\]\\).!* ]*$");
        return updated;
    }
    // Require both directional input and horizontal travel in this tick, even on join.
    static boolean moving(boolean steering,double dx,double dz){
        return steering&&dx*dx+dz*dz>1e-8;
    }
    void tick(SuiteData data,long time,boolean free,Runnable send){
        // Only join() arms this one-shot. A manual request consumes it too.
        if(due==0||time<due||!free)return;
        sending=true;
        try{
            request(time);
            send.run();
        }finally{sending=false;}
    }

    private static String key(String label){
        return Rules.key(label.strip()).replaceFirst("^\\[quests?]\\s*","")
            .replaceFirst("^[-•–*»]\\s*","").replaceFirst("[\\s:»–(\\[\\-]+$","").replaceAll("\\s+"," ");
    }
    // Keep the original label for live counter matching. Only the HUD uses the shorter wording.
    static String instruction(String label){
        String text=label.strip().replaceFirst("(?iu)^\\[quests?]\\s*","")
            .replaceFirst("^[-•–*»]\\s*","").replaceFirst("[\\s:»–(\\[\\-]+$","").replaceAll("\\s+"," ");
        if(text.regionMatches(true,0,"Sprich mit ",0,11))return "Mit "+text.substring(11)+" sprechen";
        int space=text.indexOf(' ');
        if(space<1)return text;
        String action=Rules.key(text.substring(0,space));
        String verb=switch(action){
            case "abbauen","platzieren","herstellen","benutzen","schneiden","schmelzen","brauen",
                 "zähmen","konsumieren","abgeben","sammeln","zerstören","pflanzen" -> action;
            case "killen","töte","töten" -> "töten";
            case "liefere","liefern","bringe" -> "bringen";
            case "schere" -> "scheren";
            default -> "";
        };
        return verb.isEmpty()?text:text.substring(space+1)+" "+verb;
    }
    private record Goal(String label,int done,int total,String task) {
        static Goal objective(String line){
            if(COUNT.matcher(line).find())return parse(line);
            if(!BULLET.matcher(line).matches())return null;
            return new Goal(key(line),0,0,instruction(line));
        }
        static Goal parse(String line){
            var match=COUNT.matcher(line);
            if(!match.find())return null;
            int n=Integer.parseInt(match.group(1)),max=Integer.parseInt(match.group(2));
            if(n>max||max==0)return null;
            String label=line.substring(0,match.start());
            return new Goal(key(label),n,max,instruction(label));
        }
    }

    // One page is one quest. Keep its goals separate to replace one counter without
    // changing the others. Never identify a quest by its current page number.
    private static final class Page {
        final List<Goal> goals=new ArrayList<>();
        int done,total;
        void add(Goal goal){
            if(goal==null||total>Integer.MAX_VALUE-goal.total)return;
            goals.add(goal);
            done+=goal.done;total+=goal.total;
        }
        void replace(int index,Goal goal){
            var old=goals.get(index);
            done+=goal.done-old.done;
            goals.set(index,new Goal(old.label,goal.done,old.total,old.task));
        }
        String task(){
            if(goals.size()!=1)return "";
            return total>0&&done==total?"Ziel erreicht":goals.getFirst().task;
        }
        List<SuiteData.Objective> objectives(){
            if(goals.size()<2)return List.of();
            var result=new ArrayList<SuiteData.Objective>(goals.size());
            for(var goal:goals){
                String task=goal.task.isBlank()?"Ziel "+(result.size()+1):goal.task;
                result.add(new SuiteData.Objective(task,goal.done,goal.total));
            }
            return result;
        }
    }

    private static Map<String,Page> read(String title,List<String> pages){
        if(pages.isEmpty())return null;
        boolean journal=TITLE.matcher(WarpReader.plain(title)).matches();
        var result=new LinkedHashMap<String,Page>();
        for(String page:pages){
            var lines=page.lines().map(WarpReader::plain).filter(s->!s.isBlank()).toList();
            if(lines.isEmpty())return null;
            String name=lines.getFirst();
            if(pages.size()==1&&lines.size()==1&&EMPTY.matcher(name).matches())return result;
            if(name.length()>100||BULLET.matcher(name).matches()||result.containsKey(name))return null;
            var parsed=new Page();
            boolean objective=false;
            for(int i=1;i<lines.size();i++){
                String line=lines.get(i);
                objective|=BULLET.matcher(line).matches();
                parsed.add(Goal.objective(line));
            }
            if(!journal&&(!objective||parsed.total==0&&SuiteData.defaultDays(name)==0))return null;
            result.put(name,parsed);
        }
        return result;
    }

    private static boolean set(SuiteData data,String name,Page page){
        var old=data.quests.get(name);
        boolean pinned=old==null||old.ready()!=0||old.pinned();
        int days=old==null?SuiteData.defaultDays(name):old.days();
        var current=new SuiteData.Quest(page.done,page.total,0,days,pinned,page.task(),page.objectives());
        boolean added=data.importedQuests.add(name);
        if(current.equals(old))return added;
        data.quests.put(name,current);
        return true;
    }

    enum Result { UNRELATED, MANUAL, AUTOMATIC }
    Result receive(SuiteData data,String title,List<String> contents,long time){
        if(!pending(time))return Result.UNRELATED;
        var entries=read(title,contents);
        if(entries==null)return Result.UNRELATED;
        for(String name:changedDuringRequest){
            entries.keySet().removeIf(n->n.equalsIgnoreCase(name));
            if(pages.containsKey(name))entries.put(name,pages.get(name));
        }
        changedDuringRequest.clear();
        // A complete response replaces just the previous server snapshot. Preserve local tasks and cooldowns.
        changed=!entries.keySet().equals(data.importedQuests);
        for(String name:data.importedQuests){
            var previous=data.quests.get(name);
            if(!entries.containsKey(name)&&previous!=null&&previous.ready()==0)data.quests.remove(name);
        }
        data.importedQuests.retainAll(entries.keySet());
        entries.forEach((name,page)->changed|=set(data,name,page));
        pages=entries;
        until=0;
        return automatic?Result.AUTOMATIC:Result.MANUAL;
    }

    // Accept only an unambiguous counter. A shared objective needs a quest name or a book refresh.
    boolean progress(SuiteData data,String line){
        displayedProgress=false;
        if(pages.isEmpty())return false;
        var update=Goal.parse(line);
        if(update==null||update.label.isEmpty())return false;
        String target=null;
        int index=-1;
        for(var entry:pages.entrySet()){
            String name=entry.getKey();
            var q=data.quests.get(name);
            if(q==null||q.ready()!=0||!data.importedQuests.contains(name))continue;
            var page=entry.getValue();
            String quest=key(name);
            if(update.label.equals(quest)){
                // An aggregate cannot say which counter changed. Wait for the next snapshot.
                if(page.goals.size()>1)return false;
                if(page.goals.size()==1&&page.total==update.total)page.replace(0,update);
                else if(page.total!=update.total||page.done!=update.done){
                    // A page total can change without identifying which individual goal changed.
                    // Keep the task until the next complete journal supplies the new objective.
                    String task=page.task();
                    page.goals.clear();page.done=update.done;page.total=update.total;
                    if(!task.isEmpty()&&!task.equals("Ziel erreicht"))
                        page.goals.add(new Goal("",update.done,update.total,task));
                }
                return applyProgress(data,name,page,line);
            }
            for(int i=0;i<page.goals.size();i++){
                var goal=page.goals.get(i);
                if(goal.label.isEmpty()||goal.total!=update.total)continue;
                if(!update.label.equals(goal.label)&&!update.label.equals(key(goal.task))&&!update.label.equals(quest+": "+goal.label)
                    &&!update.label.equals(quest+" » "+goal.label))continue;
                if(target!=null)return false;
                target=name;index=i;
            }
        }
        if(target==null)return false;
        var page=pages.get(target);
        page.replace(index,update);
        return applyProgress(data,target,page,line);
    }

    private boolean status(SuiteData data,String verb,String raw,long time){
        String title=raw.strip().replaceFirst("[.!]$","").strip()
                .replaceFirst("^[„“«»\"'](.+)[“”«»\"']$","$1").strip();
        if(title.isEmpty()||title.length()>100)return false;
        String name=data.quests.keySet().stream().filter(title::equalsIgnoreCase).findFirst().orElse(title);
        if(verb.equalsIgnoreCase("angenommen")||verb.equalsIgnoreCase("akzeptiert")){
            if(pending(time))changedDuringRequest.add(name);
            accepted=name;
            goalsUntil=time+3000;
            var old=data.quests.get(name);
            // Repeated notices must not erase the existing goals or their counters.
            if(old!=null&&old.ready()==0&&pages.containsKey(name)&&data.importedQuests.contains(name)){
                if(!old.pinned())data.quests.put(name,old.pin());
                return true;
            }
            var page=new Page();
            pages.put(name,page);
            set(data,name,page);
            var active=data.quests.get(name);
            if(!active.pinned())data.quests.put(name,active.pin());
            return true;
        }
        if(pending(time))changedDuringRequest.add(name);
        if(!data.importedQuests.remove(name))return false;
        pages.remove(name);
        if(accepted.equals(name))accepted="";
        if(verb.equalsIgnoreCase("abgeschlossen")||verb.equalsIgnoreCase("beendet")){
            data.finish(name,System.currentTimeMillis());
            var finished=data.quests.get(name);
            if(finished.pinned())data.quests.put(name,finished.pin());
        }else data.quests.remove(name);
        return true;
    }

    boolean message(SuiteData data,String line,long time){
        displayedProgress=false;
        String text=line.replace("**","").strip();
        boolean tagged=text.regionMatches(true,0,"[Quest]",0,7)||text.regionMatches(true,0,"[Quests]",0,8);
        if(tagged)text=text.substring(text.indexOf(']')+1).strip();
        if(tagged||text.regionMatches(true,0,"Quest ",0,6)){
            var header=HEADER.matcher(text);
            if(header.matches())return status(data,header.group(1),header.group(2),time);
        }
        var sentence=SENTENCE.matcher(text);
        if(sentence.matches())return status(data,sentence.group(2),sentence.group(1),time);
        line=text;
        if(!accepted.isEmpty()&&time<goalsUntil){
            if(line.equalsIgnoreCase("Ziele")||line.equalsIgnoreCase("Ziele:"))return false;
            if(BULLET.matcher(line).matches()){
                var page=pages.get(accepted);
                if(page==null||!data.importedQuests.contains(accepted))return false;
                var goal=Goal.objective(line);
                if(goal==null)return false;
                for(int i=0;i<page.goals.size();i++){
                    var previous=page.goals.get(i);
                    if(previous.label.equals(goal.label)&&previous.total==goal.total){
                        page.replace(i,goal);
                        return applyProgress(data,accepted,page,line);
                    }
                }
                page.add(goal);
                return applyProgress(data,accepted,page,line);
            }
        }
        accepted="";
        return progress(data,line);
    }
}
