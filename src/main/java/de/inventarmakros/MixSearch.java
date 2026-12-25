package de.inventarmakros;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Search aliases only. Never change Minecraft's selected language or the displayed names. */
final class MixSearch {
    private static Language loadedFor;
    private static MixSearch cached;
    private final Map<String,String> aliases=new HashMap<>();

    static MixSearch current() {
        // Minecraft installs a fresh Language on both language and resource pack reloads.
        Language active=Language.getInstance();
        if (cached==null || loadedFor!=active) {
            cached=load(Minecraft.getInstance().getResourceManager());
            loadedFor=active;
        }
        return cached;
    }

    static MixSearch load(ResourceManager resources) {
        var index=new MixSearch();
        for (String code:List.of("de_de","en_us")) {
            for (String namespace:resources.getNamespaces()) {
                var path=Identifier.fromNamespaceAndPath(namespace,"lang/"+code+".json");
                // Include vanilla names even if a resource pack renames a block.
                for (var resource:resources.getResourceStack(path)) {
                    try (var stream=resource.open()) {
                        index.add(stream);
                    } catch (IOException | RuntimeException e) {
                        Inventarmakros.LOG.warn("Baumix: Sprachdatei {} konnte nicht gelesen werden",path,e);
                    }
                }
            }
        }
        return index;
    }

    void add(InputStream stream) {
        Language.loadFromJson(stream,(key,name) -> {
            if (key.startsWith("block.") || key.startsWith("item."))
                aliases.merge(key,normalize(name),(a,b)->a+"\n"+b);
        });
    }

    static String normalize(String text) {
        return Rules.key(text.strip()).replace('_',' ').replace("ä","ae")
            .replace("ö","oe").replace("ü","ue").replace("ß","ss");
    }

    String terms(String id,String displayName,String translationKey) {
        return normalize(displayName)+"\n"+normalize(id)+"\n"+aliases.getOrDefault(translationKey,"");
    }
}
