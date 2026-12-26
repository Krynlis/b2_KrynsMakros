package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;

/** Only confirmed, local macro responses. Never suppress a whole time window. */
final class QuietReplies {
    private static final Set<String> QUERIES=Set.of("warps","homes","bal","tempfly");
    private static final Map<String,Pattern> SUCCESS=new HashMap<>();
    static {
        accept("fly","\\[Fly] Dein Flugmodus wurde (?:de)?aktiviert");
        accept("autotool","\\[AutoTool] Die automatische Werkzeugauswahl wurde (?:de)?aktiviert");
        accept("invmag invmagnet","\\[InvMagnet] (?:Die Funktion(?: \\([^)]{1,32}\\))? ist nun (?:de)?aktiviert(?: \\(Radius \\d+\\))?|(?:Der )?Radius (?:wurde auf|ist nun) \\d+(?: gesetzt)?)");
        accept("invfilter","\\[InvFilter] (?:Der Inventarfilter ist nun (?:ein|aus)geschalte[nt](?: \\(Filterslot [1-9], Filter [^\\r\\n]{1,120}\\))?|Der Filterslot [1-9](?: \\(Filter [^\\r\\n]{1,120}\\))? ist (?:nun|bereits) ausgewählt)");
        accept("mb multibreak","\\[MultiBreak] (?:Öffne das Einstellungsmenü|(?:Die Funktion|MultiBreak)(?: \\([^)]{1,32}\\))? ist nun (?:de)?aktiviert(?: \\([1-9]x[1-9](?:x[1-9])?\\))?)");
        accept("pv","[✓✔]?\\s*(?:Tresor geöffnet\\s*:?\\s*#?\\d+|(?:Dein )?Rucksack (?:wurde )?geöffnet)");
        accept("ec wb sc st","[✓✔]?\\s*(?:Die |Der |Deine? )?(?:mobile[rn]? )?(?:Endertruhe|Enderchest|Werkbank|Steinsäge|Steinschneider|Schmiedetisch) (?:wurde )?geöffnet");
        accept("spawn warp home back","(?:\\[Back] )?(?:Du kehrst zur vorherigen Position zurück|Teleportiere (?:dich )?(?:zum? |nach )(?:Warp[- ]?Punkt |Warp |Home )?[\\p{L}\\p{N}_.-]{1,48}|Du wurdest (?:zum? |nach )[\\p{L}\\p{N}_.-]{1,48} teleportiert)");
        accept("sethome delhome","(?:Dein )?(?:Home|Wohnort)(?: [\\p{L}\\p{N}_-]{1,32})? (?:wurde )?(?:erfolgreich )?(?:gesetzt|gelöscht)");
    }
    private static void accept(String commands,String regex){
        var pattern=Pattern.compile("(?iu)^(?:"+regex+")[.!…]*$");
        for(String key:commands.split(" "))SUCCESS.put(key,pattern);
    }
    private final Map<String,Long> deadlines=new HashMap<>();
    void reset(){deadlines.clear();}
    void request(String command,boolean macro,long now){
        String key=Rules.key(command.strip()).split("\\s+",2)[0];
        if(!macro){deadlines.remove(key);return;}
        if(SUCCESS.containsKey(key)||QUERIES.contains(key))
            deadlines.put(key,now+(key.equals("warps")?8000:5000));
    }
    boolean expects(String key,long now){
        Long deadline=deadlines.get(key);
        return deadline!=null&&now<deadline;
    }
    boolean confirmation(String text,long now){
        deadlines.values().removeIf(until->until<=now);
        if(deadlines.isEmpty())return false;
        String line=WarpReader.plain(text).replaceAll("\\h+"," ");
        if(line.length()>250||line.indexOf('\n')>=0||line.indexOf('\r')>=0)return false;
        if(line.equals("You hear the muffled click of a switch."))
            return expects("pv",now)||expects("ec",now);
        for(var key:deadlines.keySet()){
            var pattern=SUCCESS.get(key);
            if(pattern!=null&&pattern.matcher(line).matches())return true;
        }
        return false;
    }
}
