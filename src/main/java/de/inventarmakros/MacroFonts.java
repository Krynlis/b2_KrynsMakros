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
    /** Only our own edit fields and completion lists receive this font. */
    public static final class OverlayFont extends Font {
        private OverlayFont(Provider provider) { super(provider); }
        public boolean drawField(GuiGraphicsExtractor graphics,net.minecraft.util.FormattedCharSequence text,
                                 int x,int y,int color) {
            return SharpText.field(graphics,this,text,x,y,color);
        }
    }

    public enum Face {
        REGULAR("Arial","arial"), ARIAL("Arial Black","arial_black"), ARCHIVO("Archivo Black","archivo_black");
        final String label,id;
        volatile boolean loaded;
        private Font cached;
        private Font base;
        private java.awt.Font outline;
        Face(String label,String id) { this.label=label; this.id=id; }
        Face effective() {
            if (loaded) return this;
            for (Face f:values()) if (f.loaded) return f;
            return REGULAR;
        }
        Face next() {
            Face[] all=values();
            int current=effective().ordinal();
            for (int i=1;i<=all.length;i++) {
                Face f=all[(current+i)%all.length];
                if (f.loaded) return f;
            }
            return REGULAR;
        }
        Font select(Font vanilla) {
            return effective().font(vanilla);
        }
        private Font font(Font vanilla) {
            if (cached==null || base!=vanilla) {
                Font.Provider original=((FontAccessor)vanilla).inventarmakros$provider();
                var chosen=new FontDescription.Resource(Identifier.fromNamespaceAndPath("inventarmakros",id));
                cached=new OverlayFont(new Font.Provider() {
                    public GlyphSource glyphs(FontDescription ignored) { return original.glyphs(chosen); }
                    public EffectGlyph effect() { return original.effect(); }
                });
                base=vanilla;
            }
            return cached;
        }
    }

    static java.awt.Font outline(Font selected) throws Exception {
        for (Face face:Face.values()) {
            if (face.cached!=selected) continue;
            if (!face.loaded) return Unicode.FACE;
            if (face.outline==null) {
                byte[] bytes=FontCache.get(face);
                if (bytes==null) return Unicode.FACE;
                face.outline=java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT,new ByteArrayInputStream(bytes));
            }
            return face.outline;
        }
        return null;
    }

    private static final class Unicode {
        static final java.awt.Font FACE=new java.awt.Font(java.awt.Font.SANS_SERIF,java.awt.Font.PLAIN,1);
    }

    public static boolean owns(Identifier id) {
        return id.getNamespace().equals("inventarmakros") &&
            (id.getPath().equals("arial.ttf") || id.getPath().equals("arial_black.ttf") || id.getPath().equals("archivo_black.ttf"));
    }

    public static GlyphProvider load(Identifier id, Function<ResourceManager,GlyphProvider> loader) {
        Face face=switch (id.getPath()) {
            case "arial.ttf" -> Face.REGULAR;
            case "arial_black.ttf" -> Face.ARIAL;
            case "archivo_black.ttf" -> Face.ARCHIVO;
            default -> throw new IllegalArgumentException(id.toString());
        };
        face.loaded=false;
        try {
            byte[] bytes=FontCache.get(face);
            if (bytes!=null) {
                GlyphProvider font=loader.apply(new LocalFont(bytes));
                face.loaded=true;
                return font;
            }
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            LoggerFactory.getLogger("Inventarmakros").warn("Schrift {} konnte nicht geladen werden",face.label,e);
        }
        // Missing glyphs use the Unicode fallback, never the default pack font.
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
