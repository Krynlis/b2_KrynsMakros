package de.inventarmakros;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Cache text at framebuffer resolution. Plain labels can change theme without being rasterized again. */
final class SharpText {
    private enum Mode { LEFT, CENTER, RIGHT, CHAT, FIELD }
    private record Label(Font face,RichLine line,int width,int height,float size,Mode mode,int rgb) {}
    private record Texture(Identifier id,int pixels) {}
    private static final LinkedHashMap<Label,Texture> CACHE=new LinkedHashMap<>(128,.75f,true);
    private static final int LIMIT=384, MAX_PIXELS=4*1024*1024;
    private static WeakReference<GuiGraphicsExtractor> frame=new WeakReference<>(null);
    private static int usedPixels,nextId;
    private static boolean unavailable;

    // Release only between frames. The renderer still needs every texture submitted in this frame.
    static void begin(GuiGraphicsExtractor graphics) {
        if (frame.get()==graphics) return;
        frame=new WeakReference<>(graphics);
        while (CACHE.size()>LIMIT || usedPixels>MAX_PIXELS) {
            var old=CACHE.pollFirstEntry().getValue();
            Minecraft.getInstance().getTextureManager().release(old.id);
            usedPixels-=old.pixels;
        }
    }

    static void clear() {
        for (var entry:CACHE.values()) Minecraft.getInstance().getTextureManager().release(entry.id);
        CACHE.clear();
        usedPixels=0;
    }

    static List<FormattedCharSequence> wrap(Font font,FormattedCharSequence message,int width,float size) {
        return wrap(font,message,width,size,false);
    }

    static List<FormattedCharSequence> wrap(Font font,FormattedCharSequence message,int width,float size,boolean interactive) {
        if (unavailable) return null;
        try {
            var face=MacroFonts.outline(font);
            if (face==null) return null;
            int scale=Minecraft.getInstance().getWindow().getGuiScale();
            return RichLine.read(message,interactive).wrap(face,size*scale*11.6f,width*scale-2);
        } catch (Exception | LinkageError | java.awt.AWTError ex) {
            fallback(ex);
            return null;
        }
    }

    static boolean draw(GuiGraphicsExtractor g,Font font,Ui.Box b,String text,int color,float size,boolean centered) {
        return draw(g,font,b,RichLine.plain(text),color,size,centered?Mode.CENTER:Mode.LEFT);
    }

    static boolean right(GuiGraphicsExtractor g,Font font,Ui.Box b,String text,int color,float size) {
        return draw(g,font,b,RichLine.plain(text),color,size,Mode.RIGHT);
    }

    static boolean chat(GuiGraphicsExtractor g,Font font,Ui.Box box,RichLine line,float size) {
        return draw(g,font,box,line,0xFFDEE5E8,size,Mode.CHAT);
    }

    // EditBox draws the parts on either side of the cursor separately. Respect Minecraft's
    // measured advances so selections, suggestions, mouse hits and the caret stay aligned.
    static boolean field(GuiGraphicsExtractor g,Font font,FormattedCharSequence sequence,int x,int y,int color) {
        if (unavailable) return false;
        int w=font.width(sequence);
        if (w<=0 || (color>>>24)==0) return true;
        return draw(g,font,new Ui.Box(x,y-2,w,12),RichLine.read(sequence),color,0.91f,Mode.FIELD);
    }

    private static boolean draw(GuiGraphicsExtractor g,Font font,Ui.Box b,RichLine line,int color,float size,Mode mode) {
        if (line.text().isBlank() || b.w()<=0 || b.h()<=0) return true;
        if (unavailable) return false;
        try {
            var client=Minecraft.getInstance();
            // Rasterize at the final pixel density of scaled HUD labels and chat widgets.
            float scale=client.getWindow().getGuiScale()*g.pose().m00();
            if (scale<=0 || (long)b.w()*b.h()*scale*scale>400000) return false;
            int width=Math.max(1,Math.round(b.w()*scale)),height=Math.max(2,Math.round(b.h()*scale));
            boolean rich=mode==Mode.CHAT || mode==Mode.FIELD;
            var label=new Label(font,line,width,height,size*scale*11.6f,mode,rich?color & 0xFFFFFF:0xFFFFFF);
            var entry=CACHE.get(label);
            if (entry==null) {
                var face=MacroFonts.outline(font);
                if (face==null) return false;
                var image=rich?rasterLine(line.layout(face,label.size,label.rgb),width,height,mode)
                    :raster(face,line.text(),width,height,label.size,mode);
                var id=Identifier.fromNamespaceAndPath("inventarmakros","labels/"+nextId++);
                var pixels=new NativeImage(width,height,false);
                try {
                    int[] data=((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();
                    for (int y=0;y<height;y++) for (int x=0;x<width;x++)
                        pixels.setPixel(x,y,data[y*width+x] | (rich?0:0xFFFFFF));
                    var texture=new DynamicTexture(()->"Kryns Makros",pixels);
                    client.getTextureManager().register(id,texture);
                } catch (RuntimeException | LinkageError ex) {
                    pixels.close();
                    throw ex;
                }
                entry=new Texture(id,width*height);
                usedPixels+=entry.pixels;
                CACHE.put(label,entry);
            }
            g.blit(RenderPipelines.GUI_TEXTURED,entry.id,b.x(),b.y(),0,0,b.w(),b.h(),width,height,width,height,
                rich?color | 0xFFFFFF:color);
            return true;
        } catch (Exception | LinkageError | java.awt.AWTError ex) {
            fallback(ex);
            return false;
        }
    }

    private static void fallback(Throwable ex) {
        unavailable=true;
        Inventarmakros.LOG.warn("Native Schrift nicht verfügbar, verwende Minecrafts Schriftwiedergabe.",ex);
    }

    static BufferedImage raster(java.awt.Font face,String text,int width,int height,float size,boolean centered) {
        return raster(face,text,width,height,size,centered?Mode.CENTER:Mode.LEFT);
    }

    private static BufferedImage raster(java.awt.Font face,String text,int width,int height,float size,Mode mode) {
        var line=face.canDisplayUpTo(text)<0?new TextLayout(text,face.deriveFont(size),RichLine.CONTEXT)
            :RichLine.plain(text).layout(face,size,0xFFFFFF);
        return rasterLine(line,width,height,mode);
    }

    static BufferedImage rasterChat(TextLayout line,int width,int height) {
        return rasterLine(line,width,height,Mode.CHAT);
    }

    private static BufferedImage rasterLine(TextLayout line,int width,int height,Mode mode) {
        var image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        var bounds=line.getBounds();
        boolean field=mode==Mode.FIELD;
        double inset=field?0:0.5;
        double advance=field?line.getAdvance():line.getVisibleAdvance();
        double left=Math.min(0,bounds.getMinX());
        double right=Math.max(advance,bounds.getMaxX());
        double xScale=field?width/Math.max(1,advance):Math.min(1,(width-2*inset)/Math.max(1,right-left));
        double yScale=mode==Mode.CHAT || field?1:xScale;
        yScale=Math.min(yScale,(height-1)/Math.max(1,bounds.getHeight()));
        double x=switch(mode) {
            case FIELD -> 0;
            case CENTER -> width/2.0-(right+left)*xScale/2;
            case RIGHT -> width-inset-right*xScale;
            default -> inset-left*xScale;
        };
        // A shared baseline keeps words and numbers level regardless of ascenders or descenders.
        double baseline=height/2.0+(line.getAscent()-line.getDescent())*yScale/2;
        baseline=Math.max(-bounds.getMinY()*yScale,Math.min(height-bounds.getMaxY()*yScale,baseline));
        var g=image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setColor(Color.WHITE);
            g.translate(x,baseline);
            g.scale(xScale,yScale);
            line.draw(g,0,0);
        } finally { g.dispose(); }
        return image;
    }
}
