package de.inventarmakros;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class Settings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    boolean enabled = true, autoHomes = true, autoPages = true, hints = true;
    MacroFonts.Face face=MacroFonts.Face.REGULAR;
    int scale=100;
    static final int DEFAULT_OPACITY=50;
    int opacity=DEFAULT_OPACITY;
    boolean hideHud=true;
    Set<InventoryKind> inventories=new LinkedHashSet<>(List.of(InventoryKind.PLAYER));

    int rowHeight(int normal) { return Math.max(1,Math.round(normal*scale/100f)); }
    static final int TRAVEL_STEP=17, TRAVEL_TOP=3*TRAVEL_STEP;
    static final int LINKS_HEIGHT=18;
    int travelRows(int height) { return Math.max(1,(height-TRAVEL_TOP-LINKS_HEIGHT-21)/rowHeight(12)); }
    // Reserve room below the filter list for quests and at least four chat lines.
    int filterRows(int height) { return Math.clamp(Math.min(120,height-150)/rowHeight(15),1,9); }
    static int slider(double ratio) { return 50+5*(int)Math.round(20*Math.clamp(ratio,0.0,1.0)); }
    static int opacitySlider(double ratio) { return 20+5*(int)Math.round(16*Math.clamp(ratio,0.0,1.0)); }
    int panelColor() { return Math.round(255*opacity/100f)<<24; }
    List<String> homes = new ArrayList<>(), warps = new ArrayList<>();
    Map<String,String> warpNames = new LinkedHashMap<>(), filterNames = new LinkedHashMap<>();
    enum Kind {
        HOMES("Homes"), WARPS("Warps"), FILTERS("Inventarfilter");
        final String title;
        Kind(String title) { this.title=title; }
    }
    private static final List<String> SLOTS=List.of("1","2","3","4","5","6","7","8","9");
    private static final Set<String> WARP_SHORTCUTS=Set.of("spawn","farm","nether");
    private Map<Kind,List<String>> order=new EnumMap<>(Kind.class);

    List<String> source(Kind kind) {
        return switch (kind) {
            case HOMES -> homes;
            case WARPS -> warps;
            case FILTERS -> SLOTS;
        };
    }

    // Keep all IDs for server page validation. Hide shortcuts by ID before sorting or renaming.
    List<String> listed(Kind kind) {
        if (kind!=Kind.WARPS) return source(kind);
        return warps.stream().filter(id -> !WARP_SHORTCUTS.contains(Rules.key(id))).toList();
    }

    List<String> ordered(Kind kind) {
        List<String> original=listed(kind);
        if (!custom(kind)) return original;
        Map<String,String> pending=new LinkedHashMap<>();
        for (String id:original) pending.put(Rules.key(id),id);
        List<String> result=new ArrayList<>(original.size());
        for (String id:order.get(kind)) {
            String actual=pending.remove(Rules.key(id));
            if (actual!=null) result.add(actual);
        }
        result.addAll(pending.values());
        return result;
    }

    boolean move(Kind kind,String id,int target) {
        List<String> current=new ArrayList<>(ordered(kind));
        int from=current.indexOf(id);
        if (from<0 || target<0 || target>=current.size() || from==target) return false;
        current.add(target,current.remove(from));
        if (current.equals(listed(kind))) reset(kind);
        else order.put(kind,current);
        return true;
    }

    boolean custom(Kind kind) { return order.containsKey(kind); }
    void reset(Kind kind) { order.remove(kind); }

    static Settings load(Path file) throws IOException {
        if (!Files.exists(file)) return new Settings();
        Settings s = JSON.fromJson(Files.readString(file), Settings.class);
        if (s == null) throw new IOException("Leere Konfigurationsdatei");
        // Gson maps the old PACK setting and unknown font names to null.
        if (s.face==null) s.face=MacroFonts.Face.REGULAR;
        s.scale=Math.clamp(s.scale,50,150);
        s.opacity=opacitySlider((s.opacity-20.0)/80);
        if (s.inventories==null) s.inventories=new LinkedHashSet<>(List.of(InventoryKind.PLAYER));
        s.inventories.remove(null);
        s.homes = Rules.names(s.homes);
        s.warps = Rules.names(s.warps);
        s.warpNames = tidy(s.warpNames);
        s.filterNames = tidy(s.filterNames);
        if (s.order==null) s.order=new EnumMap<>(Kind.class);
        s.order.replaceAll((kind,ids) -> Rules.names(ids));
        s.order.values().removeIf(List::isEmpty);
        return s;
    }

    private static Map<String,String> tidy(Map<String,String> aliases) {
        Map<String,String> out = new LinkedHashMap<>();
        if (aliases != null) aliases.forEach((k,v) -> {
            if (Rules.name(k) && !Rules.label(v).isBlank()) out.put(Rules.key(k), Rules.label(v));
        });
        return out;
    }

    void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Path tmp = Files.createTempFile(path.getParent(),"inventarmakros-", ".tmp");
        try {
            Files.writeString(tmp, JSON.toJson(this) + "\n");
            try {
                Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    Settings copy() { return JSON.fromJson(JSON.toJson(this), Settings.class); }

    String defaultName(boolean filter, String id) {
        return filter ? "Slot " + id : id;
    }

    String display(boolean filter, String id) {
        String label=(filter ? filterNames : warpNames).getOrDefault(Rules.key(id),defaultName(filter,id));
        return filter?label:Rules.capitalized(label);
    }

    void rename(boolean filter, String id, String alias) {
        Map<String,String> names = filter ? filterNames : warpNames;
        String cleaned = Rules.label(alias);
        if (cleaned.isEmpty() || cleaned.equals(defaultName(filter,id)) || (!filter && cleaned.equals(Rules.capitalized(id))))
            names.remove(Rules.key(id));
        else names.put(Rules.key(id), cleaned);
    }
}
