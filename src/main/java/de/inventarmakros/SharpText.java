package de.inventarmakros;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Rasterize stable UI labels at framebuffer resolution, once per size. The tint is applied by the GPU. */
final class SharpText {
    private record Label(Font face,String text,int width,int height,int scale,float size,boolean centered) {}
    private static final LinkedHashMap<Label,Identifier> CACHE=new LinkedHashMap<>(64,.75f,true);
    private static final int LIMIT=64;
    private static boolean unavailable;

    static boolean draw(GuiGraphicsExtractor g,Font font,Ui.Box b,String text,int color,float size,boolean centered) {
        if (unavailable || text.isBlank() || b.w()<3 || b.h()<3) return false;
        try {
            var client=Minecraft.getInstance();
            int scale=client.getWindow().getGuiScale();
            if (scale<=0 || (long)b.w()*b.h()*scale*scale>400000) return false;
            Label label=new Label(font,text,b.w(),b.h(),scale,size,centered);
            Identifier id=CACHE.get(label);
            int width=b.w()*scale,height=b.h()*scale;
            if (id==null) {
                var face=MacroFonts.outline(font);
                if (face==null || face.canDisplayUpTo(text)>=0) return false;
                BufferedImage image=raster(face,text,width,height,size*scale*11.6f,centered);
                id=CACHE.size()<LIMIT?Identifier.fromNamespaceAndPath("inventarmakros","labels/"+CACHE.size())
                    :CACHE.pollFirstEntry().getValue();
                var pixels=new NativeImage(width,height,false);
                try {
                    for (int y=0;y<height;y++) for (int x=0;x<width;x++)
                        pixels.setPixel(x,y,image.getRGB(x,y)|0xFFFFFF);
                    var texture=new DynamicTexture(()->"Kryns Makros",pixels);
                    client.getTextureManager().register(id,texture);
                } catch (RuntimeException | LinkageError ex) {
                    pixels.close();
                    throw ex;
                }
                CACHE.put(label,id);
            }
            g.blit(RenderPipelines.GUI_TEXTURED,id,b.x(),b.y(),0,0,b.w(),b.h(),width,height,width,height,color);
            return true;
        } catch (Exception | LinkageError | java.awt.AWTError ex) {
            unavailable=true;
            Inventarmakros.LOG.warn("Native Schrift nicht verfügbar, verwende Minecrafts Schriftwiedergabe.",ex);
            return false;
        }
    }

    static BufferedImage raster(java.awt.Font face,String text,int width,int height,float size,boolean centered) {
        var image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        var context=new FontRenderContext(null,true,true);
        var line=new TextLayout(text,face.deriveFont(size),context);
        var bounds=line.getBounds();
        double shrink=Math.min(1,Math.min((width-1)/bounds.getWidth(),(height-1)/bounds.getHeight()));
        var g=image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            double x=centered?width/2.0-bounds.getCenterX()*shrink:0.5-bounds.getX()*shrink;
            g.translate(x,height/2.0-bounds.getCenterY()*shrink);
            g.scale(shrink,shrink);
            g.fill(line.getOutline(null));
        } finally { g.dispose(); }
        return image;
    }
}
