package de.inventarmakros;

import java.text.Normalizer;
import java.util.*;

/** Per-player recipes. A saved mix owns its weights, never the hotbar slot or the running session. */
final class MixProfiles {
    private String selected="";
    private Map<String,Map<String,Integer>> recipes=new LinkedHashMap<>();

    String selected() { return selected; }
    List<String> names() { return List.copyOf(recipes.keySet()); }
    Map<String,Integer> current() { return recipe(selected); }
    Map<String,Integer> recipe(String name) {
        return Collections.unmodifiableMap(recipes.getOrDefault(name,Map.of()));
    }

    private static String clean(String name) {
        return Normalizer.normalize(Rules.label(name),Normalizer.Form.NFC);
    }
    private String find(String name) {
        for (String saved:recipes.keySet()) if (saved.equalsIgnoreCase(name)) return saved;
        return null;
    }
    private String unique(String input,String except) {
        String name=clean(input);
        if (name.isBlank()) throw new IllegalArgumentException("Gib der Mischung einen Namen.");
        String existing=find(name);
        if (existing!=null && !existing.equals(except))
            throw new IllegalArgumentException("Dieser Name ist schon vergeben.");
        return name;
    }

    private static Map<String,Integer> snapshot(Map<String,Integer> source) {
        var plan=new MixPlan(source);
        if (!plan.ready()) throw new IllegalArgumentException(source.isEmpty()?"Wähle zuerst Blöcke aus.":plan.error);
        return new LinkedHashMap<>(source);
    }

    void create(String input,Map<String,Integer> weights) {
        String name=unique(input,null);
        recipes.put(name,snapshot(weights));
        selected=name;
    }
    void update(Map<String,Integer> weights) {
        require(selected);
        recipes.put(selected,snapshot(weights));
    }
    private void require(String name) {
        if (!recipes.containsKey(name)) throw new IllegalArgumentException("Mischung nicht gefunden.");
    }
    void select(String name) {
        require(name);
        selected=name;
    }
    void rename(String from,String input) {
        require(from);
        String name=unique(input,from);
        var renamed=new LinkedHashMap<String,Map<String,Integer>>();
        recipes.forEach((key,value)->renamed.put(key.equals(from)?name:key,value));
        recipes=renamed;
        if (from.equals(selected)) selected=name;
    }
    void delete(String name) {
        require(name);
        recipes.remove(name);
        if (name.equals(selected)) selected=recipes.isEmpty()?"":recipes.keySet().iterator().next();
    }

    void restore(Map<String,Integer> legacy) {
        var loaded=recipes;
        recipes=new LinkedHashMap<>();
        if (loaded!=null) loaded.forEach((key,weights)->{
            String name=clean(key);
            if (name.isEmpty() || weights==null || find(name)!=null) return;
            weights.entrySet().removeIf(e->e.getKey()==null || e.getValue()==null);
            if (!weights.isEmpty()) recipes.put(name,new LinkedHashMap<>(weights));
        });
        if (recipes.isEmpty() && legacy!=null) {
            var old=new LinkedHashMap<>(legacy);
            old.entrySet().removeIf(e->e.getKey()==null || e.getValue()==null);
            if (!old.isEmpty()) recipes.put("Standard",old);
        }
        String current=find(clean(selected));
        selected=current!=null?current:recipes.isEmpty()?"":recipes.keySet().iterator().next();
    }
}
