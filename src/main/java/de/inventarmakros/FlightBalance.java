package de.inventarmakros;

import java.util.Locale;
import java.util.regex.Pattern;

/** Server-synced flight time. All timestamps use the client's monotonic clock. */
final class FlightBalance {
    static final String COMMAND="tempfly bal";
    private static final Pattern HEADER=Pattern.compile("(?iu)Flugzeit\\h+von\\h+(\\w{1,16})\\h*:");
    private static final Pattern PART=Pattern.compile("(?iu)>\\h*(Stunden?|Minuten?|Sekunden?)\\h*:\\h*([0-9]{1,9})");
    private static final long TIMEOUT_MS=5000;
    private int step,hours,minutes;
    private long started;
    private boolean flying,queryPending;
    private long balanceMs=-1,anchorMs;
    private long displayedSeconds=-1;
    private static final Pattern DURATION=Pattern.compile("(?i)^(?:\\d{1,5}d\\s*)?(?:\\d{1,8}h\\s*)?(?:\\d{1,3}m\\s*)?(?:\\d{1,3}s)?$");
    private String display="",sidebarTime="";
    void sidebar(String time){
        if(!time.isBlank()&&DURATION.matcher(time).matches())sidebarTime=time;
    }

    void reset() {
        step=0;
        flying=queryPending=false;
        balanceMs=displayedSeconds=-1;
        display=sidebarTime="";
    }

    void flying(boolean enabled,long now) {
        if (enabled==flying) return;
        balanceMs=remaining(now);
        anchorMs=now;
        flying=enabled;
        queryPending=enabled;
        if (enabled) step=0;
    }

    // Coalesce a manual check and an activation in the same tick.
    boolean takeQuery() {
        boolean send=queryPending;
        queryPending=false;
        return send;
    }

    private long remaining(long now) {
        if (!flying || balanceMs<0) return balanceMs;
        return Math.max(0,balanceMs-Math.max(0,now-anchorMs));
    }

    long flyingSeconds(long now) { return !flying||balanceMs<0?-1:Math.ceilDiv(remaining(now),1000L); }
    String value(long now) {
        if (balanceMs<0||!flying&&!sidebarTime.isEmpty())return sidebarTime;
        long seconds=Math.ceilDiv(remaining(now),1000L);
        if (seconds!=displayedSeconds) {
            displayedSeconds=seconds;
            display=String.format(Locale.ROOT,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
        }
        return display;
    }

    // BlocksTal can send the header and the three values as separate chat packets.
    private static final Pattern FRAME=Pattern.compile("(?iu)[\\h─━═_\\-–—=]*\\[Fly][\\h─━═_\\-–—=]*");
    boolean message(String text,String player,long now) {
        boolean matched=false,onlyTime=true;
        if (now-started>TIMEOUT_MS) step=0;
        for (String line:text.split("\\R")) {
            String s=WarpReader.plain(line);
            if (s.isEmpty()) continue;
            if(FRAME.matcher(s).matches()){matched=true;continue;}
            var header=HEADER.matcher(s);
            if (header.matches()) {
                step=header.group(1).equalsIgnoreCase(player)?1:0;
                if(step==1)matched=true;else onlyTime=false;
                started=now;
                continue;
            }
            if (step==0) {onlyTime=false;continue;}
            var part=PART.matcher(s);
            if (!part.matches()) {onlyTime=false;continue;}
            String unit=part.group(1).toLowerCase(Locale.ROOT);
            int n=Integer.parseInt(part.group(2));
            if (step==1 && unit.startsWith("stunde")) {
                matched=true;
                hours=n;
                step=2;
            } else if (step==2 && unit.startsWith("minute") && n<60) {
                matched=true;
                minutes=n;
                step=3;
            } else {
                if (step==3 && unit.startsWith("sekunde") && n<60) {
                    matched=true;
                    balanceMs=(hours*3600L+minutes*60+n)*1000L;
                    sidebarTime="";
                    anchorMs=now;
                    queryPending=false;
                }else onlyTime=false;
                step=0;
            }
        }
        return matched&&onlyTime;
    }
}
