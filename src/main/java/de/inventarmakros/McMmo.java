package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;

/** Only client-visible messages and the player's own scoreboards supply mcMMO data. */
final class McMmo {
    static final String STATS="mcstats", COOLDOWNS="mccooldown", POWER="Gesamtlevel";
    private static final Map<String,String> SKILLS=new LinkedHashMap<>(), ABILITIES=new LinkedHashMap<>();
    static {
        aliases(SKILLS,"Bergbau","Mining");
        aliases(SKILLS,"Holzfällen","Woodcutting","Holzfällerei");
        aliases(SKILLS,"Graben","Excavation");
        aliases(SKILLS,"Kräuterkunde","Herbalism");
        aliases(SKILLS,"Angeln","Fishing","Fischen");
        aliases(SKILLS,"Schwertkampf","Swords","Schwert");
        aliases(SKILLS,"Axtkampf","Axes","Äxte");
        aliases(SKILLS,"Bogenschießen","Archery");
        aliases(SKILLS,"Faustkampf","Unarmed","Unbewaffnet");
        aliases(SKILLS,"Zähmen","Taming");
        aliases(SKILLS,"Akrobatik","Acrobatics");
        aliases(SKILLS,"Alchemie","Alchemy");
        aliases(SKILLS,"Reparatur","Repair","Reparieren");
        aliases(SKILLS,"Armbrüste","Crossbows","Armbrust");
        aliases(SKILLS,"Dreizack","Tridents","Dreizacke");
        aliases(SKILLS,"Streitkolben","Maces");
        aliases(SKILLS,"Speere","Spears","Speerkampf");
        aliases(SKILLS,"Schmelzen","Smelting");
        aliases(SKILLS,"Bergung","Salvage","Verwertung");
        aliases(SKILLS,POWER,"Power Level","Powerlevel","Gesamt-Level");
        aliases(ABILITIES,"Baumfäller","Tree Feller");
        aliases(ABILITIES,"Schädelspalter","Skull Splitter");
        aliases(ABILITIES,"Superbrecher","Super-Brecher","Super Breaker");
        aliases(ABILITIES,"Gigabohrer","Giga Drill Breaker","Giga-Bohrer");
        aliases(ABILITIES,"Grünes Land","Green Terra");
        aliases(ABILITIES,"Sägezahnschlag","Serrated Strikes");
        aliases(ABILITIES,"Berserker","Berserk");
        aliases(ABILITIES,"Zündstoff","Blast Mining","Sprengbergbau");
        aliases(ABILITIES,"Explosivschuss","Explosive Shot");
        aliases(ABILITIES,"Super Shotgun");
    }
    private static void aliases(Map<String,String> names,String display,String... keys) {
        names.put(Rules.key(display),display);
        for (String key:keys) names.put(Rules.key(key),display);
    }
    static final List<String> ORDER=SKILLS.values().stream().distinct().filter(s->!s.equals(POWER)).toList();
    private static final List<String> ALPHABETICAL=ORDER.stream()
        .sorted(java.text.Collator.getInstance(Locale.GERMAN)).toList();
    private static final Pattern CODES=Pattern.compile("§.");
    private static final Pattern PREFIX=Pattern.compile("(?iu)^(?:\\[\\s*mcMMO\\s*]|\\(mcMMO\\))\\s*");
    private static final String NAME="([\\p{L} .\\-]{2,36}?)", NUMBER="(\\d{1,3}(?:[.,]\\d{3}){1,2}|\\d{1,8})";
    private static final Pattern XP=Pattern.compile("(?iu)\\b(?:XP|Erfahrung)\\s*:?\\s*[(\\[]?\\s*"+NUMBER+"\\s*/\\s*"+NUMBER+"(?![\\d.,])");
    private static final Pattern XP_TITLE=Pattern.compile("(?iu)"+NAME+"\\s+(?:Level|Lvl|Lv)\\s*[.:]?\\s*"+NUMBER+
        "(?:\\s+\\d+(?:[.,]\\d+)?\\s*%)?(?:\\s*\\(\\s*"+NUMBER+"\\s*/\\s*"+NUMBER+"\\s*(?:XP\\s*)?\\))?");
    private static final Pattern BOARD_NUMBER=Pattern.compile(NUMBER);
    private static final Pattern LEVEL=Pattern.compile("(?iu)"+NAME+" (?:erhöht auf|increased to) "+NUMBER+"[.!]?");
    private static final Pattern STAT=Pattern.compile("(?iu)"+NAME+"\\s*[:»|\\-]?\\s*(?:\\b(?:Level|Lvl)[: ]+)?"+NUMBER+
        "(?:\\s*(?:XP|Erfahrung|Höchstlevel|Max Level|Level Cap)\\b.*)?");
    private static final Pattern COOLDOWN=Pattern.compile("(?iu)"+NAME+"\\s*[-–:»]\\s*(?:(\\d{1,6})\\s*(?:s|sekunden?|seconds?)(?: verbleiben| left)?|bereit!?|ready!?)");
    private static final Pattern TIMER=Pattern.compile("(?iu)\\("+NAME+" (?:ist für |is on cooldown for )?(\\d{1,6})\\s*s(?: pausiert)?\\)");
    private static final Pattern TIRED=Pattern.compile("(?iu)(?:Du bist zu müde|You are too tired).{0,95}\\((\\d{1,6})s\\)[.!]?");
    private static final Pattern USE=Pattern.compile("(?iu)(?:Dein(?:e|er)? |Your )?"+NAME+
        " (?:(?:wurde |ist |has )?(aktiviert|activated|abgenutzt|abgelaufen|ausgelaufen|worn off)|(?:Fähigkeit |ability )?(?:ist wieder bereit|is refreshed|is ready))[.!]?");
    private static final Pattern CD_HEADER=Pattern.compile("(?iu)[= -]*mcMMO (?:Fähigkeiten |Ability )?Cooldowns[= -]*");
    private static final Pattern HEADINGS=Pattern.compile("(?iu)[=\\- ]*(?:Sammelskills|Kampfskills|Weitere Skills|Gathering Skills|Combat Skills|Misc Skills)[=\\- ]*");

    record Timer(long end,long duration,boolean estimated,boolean active) {
        int seconds(long now) { return (int)Math.max(0,Math.ceilDiv(end-now,1000L)); }
        double remaining(long now) {
            return duration<=0?0:Math.clamp((end-now)/(double)duration,0,1);
        }
        static Timer example(long now) { return new Timer(now+152000,240000,false,false); }
        String text(long now) {
            if (active) return "Aktiv";
            int s=seconds(now);
            return (estimated?"~":"")+s/60+":"+(s%60<10?"0":"")+s%60;
        }
    }

    final Map<String,Integer> levels=new LinkedHashMap<>();
    final Map<String,Long> gained=new HashMap<>();
    private final Map<String,int[]> samples=new HashMap<>();
    final Map<String,Double> progress=new LinkedHashMap<>();
    final Map<String,String> xpAmounts=new LinkedHashMap<>();
    final Map<String,XpBar> liveBars=new HashMap<>();
    private Settings.SkillOrder lastOrder;
    private List<String> sorted=List.of();
    private Map<String,Integer> sortedLevels=Map.of();
    final Map<String,Timer> timers=new LinkedHashMap<>();
    boolean receivedStats,receivedTimers;
    void sidebar(String name,String value){
        if(!showLevels)return;
        String skill=lookup(SKILLS,name);
        if(skill==null)return;
        var xp=Sidebar.Experience.parse(value);
        if(xp==null||xp.level()<levels.getOrDefault(skill,0))return;
        setLevel(skill,xp.level(),false);
        if(!earnsXp(skill)||xp.fraction()<0||xp.fraction()>=1)return;
        // Never replace exact experience with rounded k-values for the same level.
        if(xp.rounded() && progress.containsKey(skill))return;
        xpAmounts.put(skill,xp.xp());
        setProgress(skill,xp.fraction());
    }
    private boolean showLevels,showTimers,automatic;
    private long statsDue,timersDue,nextAllowed,statsUntil,timersUntil,quietStats,quietTimers;
    private String recent="";
    private long recentUntil;
    private final Map<String,String> lastBoard=new HashMap<>();

    void reset() {
        receivedStats=receivedTimers=false;
        levels.clear();
        samples.clear();gained.clear();
        liveBars.clear();
        xpAmounts.clear();
        progress.clear();
        sortedLevels=Map.of();
        sorted=List.of();
        lastOrder=null;
        timers.clear();
        lastBoard.clear();
        showLevels=showTimers=automatic=false;
        statsDue=timersDue=nextAllowed=statsUntil=timersUntil=quietStats=quietTimers=recentUntil=0;
    }

    void configure(Settings cfg,long now) {
        boolean auto=cfg.mcAuto;
        if (cfg.mcLevels && !showLevels) {
            progress.clear();
            xpAmounts.clear();
            for (var entry:cfg.skillLevels.entrySet()) {
                Integer value=entry.getValue();
                if (SKILLS.containsValue(entry.getKey()) && value!=null && value>=0 && value<=999999999) {
                    levels.put(entry.getKey(),value);
                    Double ratio=cfg.skillProgress.get(entry.getKey());
                    if (ratio!=null) setProgress(entry.getKey(),ratio);
                    String amount=cfg.skillXp.get(entry.getKey());
                    if(amount!=null && progress.containsKey(entry.getKey()) &&
                        Sidebar.Experience.parse("0, "+amount)!=null)xpAmounts.put(entry.getKey(),amount);
                }
            }
        }
        if (cfg.mcLevels && auto && (!showLevels || !automatic)) statsDue=now+4000;
        if (cfg.mcCooldowns && auto && (!showTimers || !automatic)) timersDue=now+7500;
        showLevels=cfg.mcLevels;
        if(!showLevels)liveBars.clear();
        showTimers=cfg.mcCooldowns;
        automatic=auto;
        if (!showLevels || !auto) statsDue=quietStats=0;
        if (!showTimers || !auto) timersDue=quietTimers=0;
        if (!showTimers) timers.clear();
    }

    // Command replies may contain an automatically opened scoreboard.
    boolean automaticResponse(String kind) {
        return automatic && (STATS.equals(kind) && showLevels || COOLDOWNS.equals(kind) && showTimers);
    }

    boolean quiet(String kind,long now) {
        return (STATS.equals(kind) && now<quietStats) || (COOLDOWNS.equals(kind) && now<quietTimers);
    }

    // One snapshot after login and one per activation. Never poll for every second.
    String query(long now) {
        if (now<nextAllowed || !automatic) return "";
        String command;
        if (statsDue!=0 && now>=statsDue) command=STATS;
        else if (timersDue!=0 && now>=timersDue) command=COOLDOWNS;
        else return "";
        requested(command,now,true);
        return command;
    }

    void requested(String command,long now,boolean auto) {
        if (STATS.equalsIgnoreCase(command)) {
            statsDue=0;
            statsUntil=now+4500;
            quietStats=auto?statsUntil:0;
        } else if (COOLDOWNS.equalsIgnoreCase(command) || "mccooldowns".equalsIgnoreCase(command)) {
            timersDue=0;
            timersUntil=now+4500;
            quietTimers=auto?timersUntil:0;
        } else {
            if (command.toLowerCase(Locale.ROOT).startsWith("inspect ")) statsUntil=quietStats=0;
            return;
        }
        nextAllowed=now+2400;
    }

    private static String clean(String line) {
        String plain=CODES.matcher(line).replaceAll("").replace('\u00a0',' ').strip();
        return PREFIX.matcher(plain).replaceFirst("").replace("*","").strip();
    }
    static String boardKind(String title) {
        String key=Rules.key(clean(title));
        return switch (key) {
            case "mcmmo","mcmmo stats","mcmmo statistiken","mcmmo statistik","mcmmo skills","skill-statistik" -> STATS;
            case "mcmmo abklingzeiten","mcmmo cooldowns","mcmmo fähigkeiten cooldowns" -> COOLDOWNS;
            default -> {
                String skill=lookup(SKILLS,key);
                yield skill==null || POWER.equals(skill)?"":skill;
            }
        };
    }

    private static String lookup(Map<String,String> names,String raw) {
        String key=Rules.key(raw.strip());
        if (key.endsWith("..") && key.length()>=9) {
            String prefix=key.substring(0,key.length()-2);
            for (var entry:names.entrySet()) if (entry.getKey().startsWith(prefix)) return entry.getValue();
        }
        return names.get(key);
    }

    // Only changed rows can advance a deadline. An unchanged scoreboard must never freeze a timer
    // or undo a level-up that arrived via chat after the snapshot.
    void board(String kind,Map<String,String> rows,long now) {
        Map<String,String> snapshot=new HashMap<>();
        boolean stats=kind.equals(STATS);
        if (showLevels && ORDER.contains(kind)) {
            rows.forEach((name,value)->snapshot.put(kind+":"+name,value));
            if (!snapshot.equals(lastBoard)) skillBoard(kind,rows);
        }
        if ((stats && showLevels) || (kind.equals(COOLDOWNS) && showTimers)) {
            for (var row:rows.entrySet()) {
                String name=clean(row.getKey()),value=clean(row.getValue());
                String id=kind+":"+name;
                snapshot.put(id,value);
                if (value.equals(lastBoard.get(id))) continue;
                if (stats) {
                    if (!stat(name)) stat(name+" "+value);
                } else if (!cooldown(name,now)) {
                    String ability=lookup(ABILITIES,name);
                    if (ability!=null && value.matches("[0-9]{1,6}")) sync(ability,Integer.parseInt(value),now);
                }
            }
        }
        lastBoard.clear();
        lastBoard.putAll(snapshot);
    }

    private boolean stat(String line) {
        var match=STAT.matcher(line.replaceFirst("(?iu)^(Gesamt|Power)[ -]Level","Gesamtlevel"));
        if (!match.matches()) return false;
        String skill=lookup(SKILLS,match.group(1));
        if (skill==null) return false;
        receivedStats=true;
        setLevel(skill,number(match.group(2)),false);
        var xp=XP.matcher(line);
        if (xp.find()) ratio(skill,number(xp.group(1)),number(xp.group(2)));
        return true;
    }

    List<String> ordered(Settings.SkillOrder order) {
        if (order==Settings.SkillOrder.DEFAULT) return ORDER;
        if (order==Settings.SkillOrder.AZ) return ALPHABETICAL;
        if (order==Settings.SkillOrder.ZA) return ALPHABETICAL.reversed();
        // Stable ties are alphabetical. XP updates alone never require a re-sort.
        if (order!=lastOrder || !levels.equals(sortedLevels)) {
            Comparator<String> comparator=Comparator.comparingInt(levels::get);
            if (order==Settings.SkillOrder.HIGH) comparator=comparator.reversed();
            sorted=ALPHABETICAL.stream().filter(levels::containsKey).sorted(comparator).toList();
            sortedLevels=Map.copyOf(levels);
            lastOrder=order;
        }
        return sorted;
    }

    private void setLevel(String skill,int level,boolean updateTotal) {
        Integer old=levels.put(skill,level);
        if (old==null || old==level) return;
        progress.remove(skill);
        xpAmounts.remove(skill);
        liveBars.remove(skill);
        if (updateTotal && earnsXp(skill))
            levels.computeIfPresent(POWER,(key,power)->Math.max(0,power+level-old));
    }

    static boolean earnsXp(String skill) {
        return !POWER.equals(skill) && !"Bergung".equals(skill) && !"Schmelzen".equals(skill);
    }

    int detailCount() {
        int count=0;
        for(String skill:levels.keySet())if(earnsXp(skill))count++;
        return count;
    }

    private void setProgress(String skill,double value) {
        if (earnsXp(skill) && value>=0 && value<=1) progress.put(skill,value);
    }
    private void ratio(String skill,int current,int total) {
        if (total<=0||current>total||!earnsXp(skill))return;
        setProgress(skill,current/(double)total);
        int level=levels.getOrDefault(skill,0);
        int[] old=samples.get(skill);
        xpAmounts.put(skill,current+"/"+total);
        if(old!=null && old[0]==level && old[1]==current && old[2]==total)return;
        samples.put(skill,new int[]{level,current,total});
        if(old==null)return;
        long diff=old[0]==level?current-old[1]:old[0]+1==level?old[2]-old[1]+current:0;
        if(diff>0)gained.merge(skill,diff,Long::sum);
    }

    // Both the HUD and the renderer must recognize the same skill and level format.
    record XpBar(String skill,int level,int current,int target) {
        double fraction(float progress) {
            return target>0?current/(double)target:Math.clamp(progress,0f,1f);
        }
    }

    static XpBar parseBar(String title) {
        if(title.length()>256)return null;
        var match=XP_TITLE.matcher(clean(title));
        if (!match.matches()) return null;
        String skill=lookup(SKILLS,match.group(1));
        if (skill==null || !earnsXp(skill)) return null;
        int current=match.group(3)==null?0:number(match.group(3));
        int target=match.group(4)==null?0:number(match.group(4));
        if(match.group(3)!=null && (target==0 || current>target))return null;
        return new XpBar(skill,number(match.group(2)),current,target);
    }

    void experienceBar(String title,float value) {
        experienceBar(parseBar(title),value);
    }

    void experienceBar(XpBar bar,float value) {
        if(!showLevels || bar==null)return;
        if(bar.target()==0 && !(value>=0 && value<=1))return;
        String skill=bar.skill();
        int level=bar.level();
        if (level<levels.getOrDefault(skill,0)) return; // A fading bar from before the level-up.
        setLevel(skill,level,true);
        liveBars.put(skill,bar);
        if (bar.target()>0) ratio(skill,bar.current(),bar.target());
        else setProgress(skill,value);
    }

    // A skill sidebar supplies remaining XP, whereas /mcstats gives the full target.
    private void skillBoard(String skill,Map<String,String> rows) {
        int level=-1,current=-1,remaining=-1;
        for (var row:rows.entrySet()) {
            String value=clean(row.getValue());
            if (!BOARD_NUMBER.matcher(value).matches()) continue;
            switch (Rules.key(clean(row.getKey())).replaceFirst(":$","")) {
                case "level","lvl" -> level=number(value);
                case "aktuelle xp","current xp" -> current=number(value);
                case "verbleibende xp","remaining xp" -> remaining=number(value);
            }
        }
        if (level<levels.getOrDefault(skill,0) || current<0 || remaining<0) return;
        setLevel(skill,level,true);
        ratio(skill,current,current+remaining);
    }

    private static int number(String value) { return Integer.parseInt(value.replace(",","").replace(".","")); }
    private boolean cooldown(String line,long now) {
        var row=COOLDOWN.matcher(line);
        if (!row.matches()) return false;
        String ability=lookup(ABILITIES,row.group(1));
        if (ability==null) return false;
        sync(ability,row.group(2)==null?0:Integer.parseInt(row.group(2)),now);
        return true;
    }

    private void sync(String ability,int seconds,long now) {
        receivedTimers=true;
        if (seconds==0) { timers.remove(ability); return; }
        Timer previous=timers.get(ability);
        long remaining=seconds*1000L, duration=remaining;
        if (previous!=null && !previous.active() && previous.end()>now) {
            // A repeated whole-second reading must not restart the bar or delay its end.
            if (!previous.estimated() && previous.seconds(now)==seconds) return;
            if (previous.estimated()) duration+=previous.duration()-(previous.end()-now);
            else duration=Math.max(previous.duration(),remaining);
        }
        timers.put(ability,new Timer(now+remaining,duration,false,false));
    }
    private void schedule(long now) {
        if (automatic) timersDue=now+450;
    }

    /** True only for recognized lines of a reply to our own automatic query. */
    boolean message(String raw,String heldItem,long now) {
        if (!showLevels && !showTimers) return false;
        boolean quiet=true,any=false;
        for (String part:raw.split("\\R")) {
            String line=clean(part);
            if (line.isBlank()) continue;
            any=true;
            quiet &= line(line,heldItem,now);
        }
        return any && quiet;
    }

    private boolean line(String line,String heldItem,long now) {
        if (showLevels) {
            var up=LEVEL.matcher(line);
            if (up.matches()) {
                String skill=lookup(SKILLS,up.group(1));
                if (skill==null || POWER.equals(skill)) return false;
                int level=number(up.group(2));
                setLevel(skill,level,true);
                recent=skill;
                recentUntil=now+4500;
                return true;
            }
            if (line.equalsIgnoreCase("Skill-Statistik") || line.equalsIgnoreCase("Stats")) {
                statsUntil=now+4000;
                return now<quietStats;
            }
            if (now<statsUntil && (HEADINGS.matcher(line).matches() || stat(line))) return now<quietStats;
        }
        if (showTimers) {
            if (CD_HEADER.matcher(line).matches()) {
                receivedTimers=true;
                timersUntil=now+4000;
                return now<quietTimers;
            }
            if (now<timersUntil && cooldown(line,now)) return now<quietTimers;
            if(ability(line,heldItem,now))return true;
        }
        return (now<quietStats || now<quietTimers) &&
            (line.startsWith("Wenn du keinen Zugriff auf einen Skill") || line.startsWith("If you don't have access to a skill"));
    }

    private boolean ability(String line,String held,long now) {
        boolean matched=false;
        if (line.equalsIgnoreCase("Deine Fähigkeiten sind wieder bereit") || line.equalsIgnoreCase("Abilities refreshed!")) {
            timers.clear();
            return true;
        }
        if (line.startsWith("Du hebst ") || line.startsWith("You ready ") || line.startsWith("(")
                || line.contains("Superfähigkeit CDs") || line.contains("Super Ability CDs")) {
            var times=TIMER.matcher(line);
            while (times.find()) {
                String name=lookup(ABILITIES,times.group(1));
                if (name!=null) {sync(name,Integer.parseInt(times.group(2)),now);matched=true;}
            }
        }
        var tired=TIRED.matcher(line);
        if (tired.matches()) {
            String ability=tool(held);
            if (ability!=null) sync(ability,Integer.parseInt(tired.group(1)),now);
            else if (now>=nextAllowed) schedule(now);
            return ability!=null;
        }
        if (line.equals("BOOM")) { schedule(now); return false; }
        var use=USE.matcher(line);
        if (!use.matches()) return matched;
        String name=lookup(ABILITIES,use.group(1));
        if (name==null) return false;
        String state=use.group(2);
        if (state==null) { timers.remove(name); return true; }
        Timer previous=timers.get(name);
        if (state.equalsIgnoreCase("aktiviert") || state.equalsIgnoreCase("activated")) {
            if (previous!=null && previous.active()) return true;
            timers.put(name,new Timer(now+60000,0,false,true));
            schedule(now);
        } else if (previous==null || previous.active()) {
            // Standard mcMMO fallback only after expiry. Any server time takes precedence.
            timers.put(name,new Timer(now+240000,240000,true,false));
            if (previous==null) schedule(now);
        }
        return true;
    }

    private static String tool(String item) {
        if (item.endsWith("_pickaxe")) return "Superbrecher";
        if (item.endsWith("_shovel")) return "Gigabohrer";
        if (item.endsWith("_hoe")) return "Grünes Land";
        if (item.endsWith("_sword")) return "Sägezahnschlag";
        if (item.equals("air")) return "Berserker";
        return null; // An axe has two abilities. Never guess which one the message meant.
    }

    boolean highlight(String skill,long now) { return now<recentUntil && recent.equals(skill); }
    void expire(long now) { timers.values().removeIf(t->now>=t.end()); }
}
