package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;

/** BlocksTal rotates rows. Keep recognized values for this connection only. */
final class Sidebar {
    private static final Pattern FIELD=Pattern.compile("^([^:»|]{1,28}?)\\s*[:»|]\\s*(.{1,64})$");
    private static final Pattern PREFIX=Pattern.compile("^[^\\p{L}\\d$]+");
    private static final Pattern LABEL=Pattern.compile("(?iu)(?:Geld|Kontostand|Guthaben|Balance|Konto|Vermögen|Bargeld|BT)\\s*[:»]?");
    private static final Pattern AMOUNT=Pattern.compile("(?iu)^(?:BT|Blockstaler|\\$)\\s*:?\\s*([\\d.,]+)$");
    private static final Pattern JOB=Pattern.compile("(?iu)^([\\p{L}][\\p{L}_-]{0,22})-Job$");
    private static final Pattern XP=Pattern.compile("(?i)^(\\d{1,8})(?:,\\s*([\\d.,]+k?)\\s*/\\s*([\\d.,]+k?))?$");
    record Experience(int level,String xp,double fraction,boolean rounded){
        static Experience parse(String value){
            var m=XP.matcher(value);
            if(!m.matches())return null;
            int level=Integer.parseInt(m.group(1));
            if(m.group(2)==null)return new Experience(level,"",-1,false);
            double a=compact(m.group(2)),b=compact(m.group(3));
            if(a<0||b<=0||a>b)return null;
            return new Experience(level,m.group(2)+"/"+m.group(3),a/b,value.toLowerCase(Locale.ROOT).contains("k"));
        }
        private static double compact(String text){
            if(text.matches("(?i)\\d{1,8}(?:[.,]\\d{1,3})?k"))
                return Double.parseDouble(text.substring(0,text.length()-1).replace(',','.'))*1000;
            if(!text.matches("\\d{1,9}|\\d{1,3}(?:[.,]\\d{3}){1,2}"))return -1;
            return Integer.parseInt(text.replace(",","").replace(".",""));
        }
    }
    static final List<String> FIELDS=List.of("Spielzeit","Flugzeit","Welt","Spieler","Rank-Up","Tode","Powerlevel",
        "Shopregion","Kreativ-Plot","BlockFacing");
    private static final List<String> SWITCHES=List.of("MultiBreak","InvMagnet","InvFilter","AutoTool","Fliegen");
    final Map<String,Experience> jobs=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    final Map<String,String> values=new HashMap<>();
    private Set<String> previous=Set.of();
    void reset(){values.clear();jobs.clear();previous=Set.of();}

    static List<String> rows(Objective objective){
        if(objective==null)return List.of();
        var board=objective.getScoreboard();
        var result=new ArrayList<String>();
        for(var entry:board.listPlayerScores(objective)){
            if(entry.isHidden())continue;
            var team=board.getPlayersTeam(entry.owner());
            String name=PlayerTeam.formatNameForTeam(team,entry.ownerName()).getString();
            // The default number can be a sorting weight. Only use explicit formatted text.
            if(LABEL.matcher(clean(name)).matches()){
                String right=entry.formatValue(objective.numberFormatOrDefault(BlankFormat.INSTANCE)).getString();
                if(!right.isBlank())name+=" "+right;
            }
            result.add(name);
        }
        return result;
    }

    static String clean(String line){
        return PREFIX.matcher(WarpReader.plain(line).replaceAll("[\\p{Cf}\\uE000-\\uF8FF]","")
            .replaceAll("\\h+"," ").strip()).replaceFirst("");
    }
    static long amount(String line){
        var m=SuiteData.BAL.matcher(line);
        if(m.matches())return SuiteData.cents(m.group(1));
        m=AMOUNT.matcher(line);
        return m.matches()?SuiteData.cents(m.group(1)):-1;
    }
    void read(Suite suite,List<String> lines){
        var current=new HashSet<String>();
        for(String raw:lines){
            String line=clean(raw);
            if(line.isEmpty()||!current.add(line)||previous.contains(line))continue;
            long money=amount(line);
            if(money>=0){
                suite.balance(money);
                continue;
            }
            var m=FIELD.matcher(line);
            if(!m.matches())continue;
            String name=m.group(1),value=m.group(2);
            var job=JOB.matcher(name);
            if(job.matches()){
                var xp=Experience.parse(value);
                if(xp!=null){
                    String title=job.group(1);
                    jobs.put(title,xp);
                    if(!Objects.equals(suite.data().jobs.put(title,xp.level()),xp.level()))suite.dirty();
                }
                continue;
            }
            suite.mod.mmo.data.sidebar(name,value);
            for(String field:FIELDS){
                if(!field.equalsIgnoreCase(name))continue;
                values.put(field,value);
                if(field.equals("Flugzeit"))suite.mod.flightBalance.sidebar(value);
                break;
            }
            for(String field:SWITCHES){
                if(!field.equalsIgnoreCase(name))continue;
                var state=ServerToggles.sidebarState(value);
                if(state!=ServerToggles.State.UNKNOWN){
                    if(field.equals("MultiBreak"))suite.mb=state;
                    else suite.mod.toggles.sidebar(field,state);
                }
                break;
            }
        }
        previous=current;
    }
}
