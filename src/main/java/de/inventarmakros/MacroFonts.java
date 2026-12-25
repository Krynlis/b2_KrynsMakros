package de.inventarmakros;

import com.mojang.blaze3d.font.*;
import de.inventarmakros.mixin.FontAccessor;
import java.io.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.*;
import org.slf4j.LoggerFactory;

public final class MacroFonts {
    public enum Face {
        PACK("Texturpaket",""), ARIAL("Arial Black","arial_black"), ARCHIVO("Archivo Black","archivo_black");
        final String label,id;
        volatile boolean loaded;
        private Font cached;
        private Font base;
        Face(String label,String id) { this.label=label; this.id=id; }
        boolean available() { return this==PACK || loaded; }
        Face next() {
            Face[] all=values();
            for (int i=1;i<=all.length;i++) {
                Face f=all[(ordinal()+i)%all.length];
                if (f.available()) return f;
            }
            return PACK;
        }
        Font select(Font vanilla) {
            if (this==PACK || !loaded) return vanilla;
            if (cached==null || base!=vanilla) {
                Font.Provider original=((FontAccessor)vanilla).inventarmakros$provider();
                var chosen=new FontDescription.Resource(Identifier.fromNamespaceAndPath("inventarmakros",id));
                cached=new Font(new Font.Provider() {
                    public GlyphSource glyphs(FontDescription ignored) { return original.glyphs(chosen); }
                    public EffectGlyph effect() { return original.effect(); }
                });
                base=vanilla;
            }
            return cached;
        }
    }

    public static boolean owns(Identifier id) {
        return id.getNamespace().equals("inventarmakros") &&
            (id.getPath().equals("arial_black.ttf") || id.getPath().equals("archivo_black.ttf"));
    }

    public static GlyphProvider load(Identifier id, Function<ResourceManager,GlyphProvider> loader) {
        Face face=id.getPath().equals("archivo_black.ttf")?Face.ARCHIVO:Face.ARIAL;
        face.loaded=false;
        try {
            byte[] bytes=FontCache.get(face==Face.ARCHIVO);
            if (bytes!=null) {
                GlyphProvider font=loader.apply(new LocalFont(bytes));
                face.loaded=true;
                return font;
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            LoggerFactory.getLogger("Inventarmakros").warn("Schrift {} konnte nicht geladen werden",face.label,e);
        }
        // The second provider in our font definition is Minecraft's ordinary pack font.
        return new SpaceProvider(Map.of());
    }

    private record LocalFont(byte[] data) implements ResourceManager {
        public InputStream open(Identifier id) { return new ByteArrayInputStream(data); }
        public Optional<Resource> getResource(Identifier id) { return Optional.empty(); }
        public Set<String> getNamespaces() { return Set.of("inventarmakros"); }
        public List<Resource> getResourceStack(Identifier id) { return List.of(); }
        public Map<Identifier,Resource> listResources(String s,Selector filter) { return Map.of(); }
        public Map<Identifier,List<Resource>> listResourceStacks(String s,Selector filter) { return Map.of(); }
        public Stream<PackResources> listPacks() { return Stream.empty(); }
    }
}
