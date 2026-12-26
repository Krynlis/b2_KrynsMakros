package de.inventarmakros;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.resources.Identifier;

/** Owned by one weather renderer. Only the derived rain and snow textures are ours to close. */
public final class WeatherTextures implements AutoCloseable {
    private record Entry(GpuTexture source,DynamicTexture scaled) {
        void release() { if(scaled!=null) scaled.close(); }
    }
    private final Map<Identifier,Entry> cache=new HashMap<>();
    private float scale=1f;

    public AbstractTexture forSize(AbstractTexture original,float size) {
        if(size!=scale) {
            close();
            scale=size;
        }
        if(size<=0 || size>=1 || !(original instanceof ReloadableTexture texture)) return original;
        Identifier id=texture.resourceId();
        Entry entry=cache.get(id);
        // Resource reloads replace the GPU allocation, even for the same resource ID.
        if(entry==null || entry.source()!=original.getTexture()) {
            if(entry!=null) entry.release();
            DynamicTexture scaled=null;
            try {
                scaled=load(id,size);
            } catch(IOException | RuntimeException error) {
                Inventarmakros.LOG.warn("Wettertextur {} bleibt in Originalgröße",id,error);
            }
            entry=new Entry(original.getTexture(),scaled);
            cache.put(id,entry);
        }
        return entry.scaled()==null?original:entry.scaled();
    }

    private static DynamicTexture load(Identifier id,float size) throws IOException {
        var resources=Minecraft.getInstance().getResourceManager();
        try(var src=NativeImage.read(resources.open(id))) {
            int w=src.getWidth(),h=src.getHeight();
            if((long)w*h>WeatherSprites.MAX_PIXELS) return null;
            int[] pixels=src.getPixelsABGR();
            var tile=WeatherSprites.shrink(pixels,w,h,size);
            if(tile.pixels()==pixels) return null;
            var result=new DynamicTexture(()->"Kryns Makros "+id,tile.width(),tile.height(),false);
            try {
                result.getPixels().getPixelBytes().order(ByteOrder.nativeOrder()).asIntBuffer().put(tile.pixels());
                result.upload();
                return result;
            } catch(RuntimeException error) {
                result.close();
                throw error;
            }
        }
    }

    @Override public void close() {
        cache.values().forEach(Entry::release);
        cache.clear();
    }
}
