package de.inventarmakros;

import java.util.*;
import java.util.regex.Pattern;

final class Rules {
    private static final Pattern SERVER = Pattern.compile("(?i)blockstal\\.de\\.?(?::25565)?");
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{M}\\p{N}_.+\\-]{1,64}");

    static boolean server(String ip) {
        return ip != null && SERVER.matcher(ip.strip()).matches();
    }

    static boolean name(String s) {
        return s != null && NAME.matcher(s).matches();
    }

    static String key(String s) { return s.toLowerCase(Locale.ROOT); }

    private static final Pattern SLOT=Pattern.compile("(?i)invfilter\\s+select-slot\\s+([1-9])");
    static String selectedSlot(String command) {
        var match=SLOT.matcher(command);
        return match.matches()?match.group(1):null;
    }

    static String capitalized(String value) {
        for (int i=0;i<value.length();) {
            int cp=value.codePointAt(i);
            int end=i+Character.charCount(cp);
            if (Character.isLetter(cp)) {
                if (!Character.isLowerCase(cp)) return value;
                return value.substring(0,i)+value.substring(i,end).toUpperCase(Locale.ROOT)+value.substring(end);
            }
            i=end;
        }
        return value;
    }

    static String homeLabel(String id,String language) {
        if (!id.equalsIgnoreCase("bed")) return capitalized(id);
        return language.equals("de") || language.startsWith("de_") ? "Bett" : "Bed";
    }

    static String label(String s) {
        if (s == null) return "";
        String clean = s.replaceAll("[\\p{C}§]", "").strip();
        return clean.substring(0, clean.offsetByCodePoints(0, Math.min(40, clean.codePointCount(0,clean.length()))));
    }

    static List<String> names(Collection<String> raw) {
        Map<String,String> distinct = new LinkedHashMap<>();
        if (raw != null) for (String token : raw) {
            if (name(token)) distinct.putIfAbsent(key(token), token);
        }
        return new ArrayList<>(distinct.values());
    }

    static String command(String verb, String arg) {
        if (!name(arg)) throw new IllegalArgumentException("Ungültiger Name");
        return switch (verb) {
            case "warp", "home", "sethome", "delhome" -> verb + " " + arg;
            case "filter" -> {
                if (!arg.matches("[1-9]")) throw new IllegalArgumentException("Ungültiger Slot");
                yield "invfilter Select-Slot " + arg;
            }
            default -> throw new IllegalArgumentException("Unbekannter Befehl");
        };
    }

    static List<String> suggestions(Collection<String> items, Set<String> players) {
        List<String> names = names(items);
        if (!names.isEmpty() && names.stream().allMatch(n -> players.contains(key(n)))) return List.of();
        return names;
    }
}
