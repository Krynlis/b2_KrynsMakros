package de.inventarmakros;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class Settings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    SuiteData suite=new SuiteData();
    boolean updates=true, animations=true;
    String skippedRelease="";
    boolean enabled = true, autoHomes = true, autoPages = true, hints = true;
    MacroFonts.Face face=MacroFonts.Face.REGULAR;
    Theme theme=Theme.CONTRAST;
    int scale=100;
    int chatScale=100;
    boolean chatTimestamps=true;
    static final int DEFAULT_CHAT_LINES=11, MAX_CHAT_LINES=50;
    int chatLines=DEFAULT_CHAT_LINES;
    static final int DEFAULT_OPACITY=50;
    int opacity=DEFAULT_OPACITY;
    int weatherSize=100;
    boolean hideHud=true;
    boolean mcLevels=true,mcCooldowns=true,mcAuto=true,joinSync=true;
    // New default for existing profiles too. The user's next choice is persisted separately.
    boolean hideServerSidebar=true;
    static final int DEFAULT_HUD_OPACITY=50;
    static final McMmoHud.Position DEFAULT_MC_POSITION=new McMmoHud.Position(1,0);
    static final int DEFAULT_HUD_SCALE=70;
    int mcScale=DEFAULT_HUD_SCALE,mcOpacity=DEFAULT_HUD_OPACITY;
    McMmoHud.Position mcPosition=DEFAULT_MC_POSITION;
    boolean mcXp=true;
    enum SkillOrder {
        DEFAULT("Server"), LOW("Level ↑"), HIGH("Level ↓"), AZ("Name A–Z"), ZA("Name Z–A");
        final String label;
        SkillOrder(String label) { this.label=label; }
    }
    SkillOrder mcOrder=SkillOrder.HIGH;
    Map<String,Integer> skillLevels=new LinkedHashMap<>();
    Map<String,Double> skillProgress=new LinkedHashMap<>();
    Map<String,String> skillXp=new LinkedHashMap<>();
    int mixSlot=-1;
    MixProfiles mixes=new MixProfiles();
    private Map<String,Integer> materials; // Single mix in versions through 1.7.2, read once on upgrade.
    private static Set<InventoryKind> defaultInventories() {
        return new LinkedHashSet<>(InventoryKind.ALL);
    }
    Set<InventoryKind> inventories=defaultInventories();

    int rowHeight(int normal) { return Math.max(1,Math.round(normal*scale/100f)); }
    int warpHeight() { return rowHeight(14); }
    int travelRows(int height) {
        return Math.max(1,(OverlayLayout.metrics(height).listHeight(height)-OverlayLayout.HEADER)/warpHeight());
    }
    static int slider(double ratio) { return 50+5*(int)Math.round(20*Math.clamp(ratio,0.0,1.0)); }
    static int lineSlider(double ratio) {
        return 1+(int)Math.round((MAX_CHAT_LINES-1)*Math.clamp(ratio,0.0,1.0));
    }
    static int opacitySlider(double ratio) { return 20+5*(int)Math.round(16*Math.clamp(ratio,0.0,1.0)); }
    static int weatherSlider(double ratio) { return 5*(int)Math.round(20*Math.clamp(ratio,0.0,1.0)); }
    float weatherScale() { return enabled ? weatherSize/100f : 1f; }
    int mcPanelColor() { return Math.round(255*mcOpacity/100f)<<24 | 0x192128; }
    int panelColor() { return Math.round(255*opacity/100f)<<24 | 0x232E37; }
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
        if (!custom(kind)) return pinned(kind,original);
        Map<String,String> pending=new LinkedHashMap<>();
        for (String id:original) pending.put(Rules.key(id),id);
        List<String> result=new ArrayList<>(original.size());
        for (String id:order.get(kind)) {
            String actual=pending.remove(Rules.key(id));
            if (actual!=null) result.add(actual);
        }
        result.addAll(pending.values());
        return pinned(kind,result);
    }

    private List<String> pinned(Kind kind,List<String> rows) {
        if (suite.favorites.isEmpty()) return rows;
        return rows.stream().sorted(Comparator.comparing(id->!suite.favorites.contains(SuiteData.favorite(kind,id)))).toList();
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
        if (s.suite==null) s.suite=new SuiteData();
        s.suite.normalize();
        if (s.skillLevels==null) s.skillLevels=new LinkedHashMap<>();
        if (s.skillProgress==null) s.skillProgress=new LinkedHashMap<>();
        if (s.skillXp==null) s.skillXp=new LinkedHashMap<>();
        if (s.mcOrder==null) s.mcOrder=SkillOrder.HIGH;
        if (s.face==null) s.face=MacroFonts.Face.REGULAR;
        if (s.theme==null) s.theme=Theme.CONTRAST;
        s.scale=Math.clamp(s.scale,50,150);
        s.chatScale=slider((s.chatScale-50.0)/100);
        s.chatLines=Math.clamp(s.chatLines,1,MAX_CHAT_LINES);
        s.opacity=opacitySlider((s.opacity-20.0)/80);
        s.weatherSize=weatherSlider(s.weatherSize/100.0);
        s.mcScale=slider((s.mcScale-50.0)/100);
        s.mcOpacity=opacitySlider((s.mcOpacity-20.0)/80);
        if (s.mixSlot<0 || s.mixSlot>8) s.mixSlot=-1;
        if (s.mixes==null) s.mixes=new MixProfiles();
        s.mixes.restore(s.materials);
        s.materials=null;
        if (s.inventories==null) s.inventories=defaultInventories();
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
