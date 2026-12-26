package de.inventarmakros;

import java.util.*;
import java.util.regex.*;

/** Only used for a short time after an explicit /homes. */
final class HomeReader {
    private static final Pattern TITLE=Pattern.compile(
        "(?iu)^(?:\\[[^\\]]{1,32}\\]\\s*)?(?:(?:deine?\\s+|gesetzte\\s+|deine gesetzten\\s+)?(?:homes?|wohnsitze|wohnorte|häuser|heime|home-punkte)(?:\\s*\\([^)]{1,32}\\)|\\s*\\[[^]]{1,32}\\])?|(?:du hast|es (?:gibt|existieren))\\s+(?:\\d+(?:\\s*(?:/|von)\\s*\\d+)?)\\s+homes?(?: gesetzt)?)\\s*(?::|»|\\-|\\.|$)\\s*(.*)$");
    private static final Pattern EMPTY=Pattern.compile("(?iu)^(?:\\[[^\\]]+\\] )?(?:du hast (?:noch )?keine? homes?(?: gesetzt)?|keine homes? (?:gesetzt|gefunden))[.!]?$");
    private static final Pattern CLICK=Pattern.compile("(?i)^/?home\\s+(\\S+)$");
    private final Set<String> result=new LinkedHashSet<>();
    private boolean listening, header, empty;
    private long started, last;

    void start(long now) {
        result.clear();
        listening=true;
        header=empty=false;
        started=last=now;
    }
    boolean active() { return listening; }

    void message(String text, Collection<String> links, long now) {
        if (!listening || now-started>5000) return;
        for (String command : links) {
            Matcher m=CLICK.matcher(command.strip());
            if (m.matches() && Rules.name(m.group(1))) {
                result.add(m.group(1));
                last=now;
            }
        }
        if (!links.isEmpty()) return;
        for (String row : text.split("\\R")) {
            String s=WarpReader.plain(row);
            if (EMPTY.matcher(s).matches()) { empty=true; last=now; continue; }
            Matcher m=TITLE.matcher(s);
            if (m.matches()) {
                header=true;
                last=now;
                s=m.group(1).strip();
            }
            if (!header || now-last>1300 || s.isBlank()) continue;
            if (s.equalsIgnoreCase("keine") || s.equals("-")) { empty=true; continue; }
            if(WarpReader.plain(row).matches("(?iu)^Wohnorte:.*"))s=s.replaceAll("(?iu)\\bBett\\b","bed");
            List<String> names=WarpReader.splitNames(s);
            if (!names.isEmpty()) {
                result.addAll(names);
                last=now;
            }
        }
    }

    List<String> finish(long now) {
        if (!listening) return null;
        if ((empty || !result.isEmpty()) && now-last>=400) {
            listening=false;
            return Rules.names(result);
        }
        if (now-started>5000) listening=false;
        return null;
    }
}
