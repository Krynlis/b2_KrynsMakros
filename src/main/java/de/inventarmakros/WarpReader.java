package de.inventarmakros;

import java.util.*;
import java.util.regex.*;

/** One scan at a time. Never replace a complete list with a timed-out partial reply. */
final class WarpReader {
    private static final Pattern HEADER = Pattern.compile(
        "(?iu)^\\s*(?:\\[[^\\]\\r\\n]{1,28}\\]\\s*)?Es existieren\\s+(\\d{1,5})\\s+Warp[- ]?Punkte?\\.?\\s*Zeige\\s+(\\d{1,4})\\s+von\\s+(\\d{1,4})\\s+an\\.?\\s*(.*)$");
    private static final Pattern REQUEST = Pattern.compile("(?i)^/?warps(?:\\s+([1-9]\\d{0,3}))?$");
    private static final long TIMEOUT = 8_000;
    private static final long GAP = 1_100;
    private final Map<Integer,List<String>> pages = new TreeMap<>();
    private boolean running, continued;
    private int count = -1, total, expected, reading;
    private long started, lastLine, lastRequest;
    private String error;

    boolean busy() { return running; }
    String progress() { return total == 0 ? "Lade Warps ..." : "Seite " + (reading == 0 ? expected : reading) + " / " + total; }
    String takeError() { String out=error; error=null; return out; }

    void reset() {
        pages.clear();
        running = false;
        continued = false;
        count = -1;
        total = expected = reading = 0;
        error = null;
    }

    void request(String raw, long now) {
        Matcher m=REQUEST.matcher(raw.strip());
        if (!m.matches()) return;
        int n=m.group(1)==null ? 1 : Integer.parseInt(m.group(1));
        if (!running || m.group(1)==null || now-started>TIMEOUT || pages.containsKey(n)) reset();
        running=true;
        started=lastRequest=now;
        expected=n;
        reading=0;
    }

    private void fail() {
        reset();
        error="Warp-Liste unvollständig. Bitte /warps erneut aufrufen.";
    }

    static String plain(String line) {
        return line.replaceAll("(?i)§[0-9a-fk-orx]","").replace('\u00a0',' ').strip();
    }

    boolean message(String text, long now) {
        if (!running || now-started>TIMEOUT) return false;
        boolean matched=false,onlyList=true;
        for (String line : text.split("\\R")) {
            String s=plain(line);
            if(s.isBlank())continue;
            Matcher m=HEADER.matcher(s);
            if (m.matches()) {
                int n=Integer.parseInt(m.group(1)), p=Integer.parseInt(m.group(2)), t=Integer.parseInt(m.group(3));
                if (p!=expected || p<1 || p>t || t>256 || (count>=0 && (n!=count || total!=t))) {
                    fail();
                    return false;
                }
                matched=true;
                count=n;
                total=t;
                reading=p;
                continued=false;
                pages.put(p,new ArrayList<>());
                lastLine=now;
                s=m.group(4).strip();
            }
            if(s.isBlank())continue;
            if (reading==0 || now-lastLine>1_500) {onlyList=false;continue;}
            List<String> dest=pages.get(reading);
            // Real chat wrapping stays inside a single Component. Also accept separate rows.
            if (!dest.isEmpty() && !continued && !s.contains(",") && size()+1!=count) {onlyList=false;continue;}
            List<String> chunk=splitNames(s);
            if (!chunk.isEmpty()&&size()+chunk.size()<=count) {
                matched=true;
                dest.addAll(chunk);
                continued=s.endsWith(",");
                lastLine=now;
            }else onlyList=false;
        }
        return matched&&onlyList;
    }

    static List<String> splitNames(String s) {
        List<String> part=new ArrayList<>();
        for (String raw : s.split(",")) {
            String id=raw.strip();
            if (id.isEmpty()) continue;
            if (!Rules.name(id)) return List.of();
            part.add(id);
        }
        return part;
    }

    private int size() { return pages.values().stream().mapToInt(List::size).sum(); }

    // Returns a strictly numeric page number once. There is no automatic retry loop.
    int next(long now, boolean autoPages) {
        if (!running) return 0;
        if (now-started>TIMEOUT) { fail(); return 0; }
        if (reading==0 || now-lastLine<400 || (count!=0 && pages.get(reading).isEmpty())) return 0;
        if (!autoPages || now-lastRequest<GAP) return 0;
        for (int p=1;p<=total;p++) if (!pages.containsKey(p)) {
            expected=p;
            reading=0;
            started=lastRequest=now;
            return p;
        }
        return 0;
    }

    List<String> finish(long now) {
        if (!running || reading==0 || pages.size()!=total || now-lastLine<350) return null;
        if (size()<count) return null;
        List<String> result=Rules.names(pages.values().stream().flatMap(List::stream).toList());
        if (result.size()!=count) { fail(); return null; }
        reset();
        return result;
    }
}
