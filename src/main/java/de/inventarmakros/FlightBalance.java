package de.inventarmakros;

import java.util.Locale;
import java.util.regex.Pattern;

/** Snapshot of the local player's last complete server reply, never a client-side countdown. */
final class FlightBalance {
    static final String COMMAND="tempfly bal";
    private static final Pattern HEADER=Pattern.compile("(?iu)Flugzeit\\h+von\\h+(\\w{1,16})\\h*:");
    private static final Pattern PART=Pattern.compile("(?iu)>\\h*(Stunden?|Minuten?|Sekunden?)\\h*:\\h*([0-9]{1,9})");
    private static final long TIMEOUT_MS=5000;
    private String value="";
    private int step,hours,minutes;
    private long started;

    String value() { return value; }
    void reset() { step=0; value=""; }

    // BlocksTal can send the header and the three values as separate chat packets.
    void message(String text,String player,long now) {
        if (now-started>TIMEOUT_MS) step=0;
        for (String line:text.split("\\R")) {
            String s=WarpReader.plain(line);
            if (s.isEmpty()) continue;
            var header=HEADER.matcher(s);
            if (header.matches()) {
                step=header.group(1).equalsIgnoreCase(player)?1:0;
                started=now;
                continue;
            }
            if (step==0) continue;
            var part=PART.matcher(s);
            if (!part.matches()) { step=0; continue; }
            String unit=part.group(1).toLowerCase(Locale.ROOT);
            int n=Integer.parseInt(part.group(2));
            if (step==1 && unit.startsWith("stunde")) {
                hours=n;
                step=2;
            } else if (step==2 && unit.startsWith("minute") && n<60) {
                minutes=n;
                step=3;
            } else {
                if (step==3 && unit.startsWith("sekunde") && n<60)
                    value=String.format(Locale.ROOT,"%d:%02d:%02d",hours,minutes,n);
                step=0;
            }
        }
    }
}
