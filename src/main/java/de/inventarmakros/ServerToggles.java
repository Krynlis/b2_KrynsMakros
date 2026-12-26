package de.inventarmakros;

import java.util.regex.Pattern;

/** Last confirmed state for each switch in this connection. Never infer it from a click. */
final class ServerToggles {
    static final String MAGNET="invmag toggle", TOOL="autotool", FILTER="invfilter toggle";
    static final String FLY="fly";
    enum State { NOT_TOGGLE, UNKNOWN, ON, OFF }

    private static final Pattern MAGNET_REPLY=Pattern.compile(
        "(?iu)\\[InvMagnet\\] *Die Funktion(?: \\([^()]+\\))? ist nun (aktiviert|deaktiviert)(?: \\(Radius (\\d{1,9})\\))?[.!]?");
    private static final Pattern RADIUS_COMMAND=Pattern.compile("(?i)invmag(?:net)?\\s+radius\\s+(\\d{1,9})");
    private static final Pattern TOOL_REPLY=Pattern.compile(
        "(?iu)\\[AutoTool\\] *Die automatische Werkzeugauswahl wurde (aktiviert|deaktiviert)[.!]?");
    private static final Pattern FILTER_REPLY=Pattern.compile(
        "(?iu)\\[InvFilter\\] *Der Inventarfilter ist nun (ein|aus)geschalt(?:en|et)(?: \\(Filterslot ([1-9])(?:, Filter .+)?\\))?[.!]?");
    private static final Pattern FLY_REPLY=Pattern.compile(
        "(?iu)\\[Fly\\] *Dein Flugmodus wurde (aktiviert|deaktiviert)[.!]?");
    private static final Pattern SPACES=Pattern.compile("\\h+");
    private State magnet,tool,filter,fly;
    private String slot;
    private int radius;

    ServerToggles() { reset(); }
    void reset() {
        magnet=tool=filter=fly=State.UNKNOWN;
        slot=null;
        radius=-1;
    }

    State state(String command) {
        return switch (command) {
            case MAGNET -> magnet;
            case TOOL -> tool;
            case FILTER -> filter;
            case FLY -> fly;
            default -> State.NOT_TOGGLE;
        };
    }

    static State sidebarState(String value) {
        return switch(Rules.key(value).split("[ (]",2)[0]){
            case "an","aktiv","aktiviert","ein","on","eingeschaltet" -> State.ON;
            case "aus","inaktiv","deaktiviert","off","ausgeschaltet" -> State.OFF;
            default -> State.UNKNOWN;
        };
    }
    void sidebar(String field,State state){
        switch(field){
            case "AutoTool" -> tool=state;
            case "InvMagnet" -> magnet=state;
            case "InvFilter" -> filter=state;
            case "Fliegen" -> fly=state;
        }
    }

    String filterSlot() { return slot; }
    int lastRadius() { return radius; }
    void outgoing(String command) {
        String requested=Rules.selectedSlot(command);
        if (requested!=null) slot=requested;
        var m=RADIUS_COMMAND.matcher(command);
        if (m.matches()) radius=Integer.parseInt(m.group(1));
    }

    void message(String text) {
        if (text.indexOf('[')<0) return;
        for (String line:text.split("\\R")) {
            String s=SPACES.matcher(WarpReader.plain(line)).replaceAll(" ").strip();
            var m=MAGNET_REPLY.matcher(s);
            if (m.matches()) {
                magnet=m.group(1).equalsIgnoreCase("aktiviert")?State.ON:State.OFF;
                if (m.group(2)!=null) radius=Integer.parseInt(m.group(2));
                continue;
            }
            m=TOOL_REPLY.matcher(s);
            if (m.matches()) {
                tool=m.group(1).equalsIgnoreCase("aktiviert")?State.ON:State.OFF;
                continue;
            }
            m=FLY_REPLY.matcher(s);
            if (m.matches()) {
                fly=m.group(1).equalsIgnoreCase("aktiviert")?State.ON:State.OFF;
                continue;
            }
            m=FILTER_REPLY.matcher(s);
            if (m.matches()) {
                filter=m.group(1).equalsIgnoreCase("ein")?State.ON:State.OFF;
                if (m.group(2)!=null) slot=m.group(2);
            }
        }
    }
}
