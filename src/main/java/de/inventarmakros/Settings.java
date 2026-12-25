package de.inventarmakros;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class Settings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    boolean enabled = true, autoHomes = true, autoPages = true, hints = true;
    MacroFonts.Face face=MacroFonts.Face.PACK;
    int scale=100;

    int rowHeight(int normal) { return Math.max(1,Math.round(normal*scale/100f)); }
    int travelRows(int height) { return Math.max(1,(height-38)/rowHeight(12)); }
    int filterRows() { return Math.max(1,Math.min(9,120/rowHeight(15))); }
    static int slider(double ratio) { return 50+5*(int)Math.round(20*Math.clamp(ratio,0.0,1.0)); }
    List<String> homes = new ArrayList<>(), warps = new ArrayList<>();
    Map<String,String> warpNames = new LinkedHashMap<>(), filterNames = new LinkedHashMap<>();

    static Settings load(Path file) throws IOException {
        if (!Files.exists(file)) return new Settings();
        Settings s = JSON.fromJson(Files.readString(file), Settings.class);
        if (s == null) throw new IOException("Leere Konfigurationsdatei");
        if (s.face==null) s.face=MacroFonts.Face.PACK;
        s.scale=Math.clamp(s.scale,50,150);
        s.homes = Rules.names(s.homes);
        s.warps = Rules.names(s.warps);
        s.warpNames = tidy(s.warpNames);
        s.filterNames = tidy(s.filterNames);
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
        return (filter ? filterNames : warpNames).getOrDefault(Rules.key(id), defaultName(filter,id));
    }

    void rename(boolean filter, String id, String alias) {
        Map<String,String> names = filter ? filterNames : warpNames;
        String cleaned = Rules.label(alias);
        if (cleaned.isEmpty() || cleaned.equals(defaultName(filter,id))) names.remove(Rules.key(id));
        else names.put(Rules.key(id), cleaned);
    }
}
