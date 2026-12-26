package de.inventarmakros;

import java.util.BitSet;

/** Resize the separate opaque islands of a repeating precipitation texture in place. */
final class WeatherSprites {
    // Limit temporary storage even when a pack supplies very large weather textures.
    static final int MAX_PIXELS=1024*1024;
    record Tile(int width,int height,int[] pixels) {}

    static Tile shrink(int[] pixels,int w,int h,float scale) {
        if(w<=0 || h<=0 || (long)w*h!=pixels.length || pixels.length>MAX_PIXELS)
            throw new IllegalArgumentException("Invalid weather texture dimensions");
        if(scale>=1) return new Tile(w,h,pixels);
        if(scale<=0) return new Tile(w,h,new int[pixels.length]);

        // Vanilla includes single-texel flakes. Give them room for fractional sizes.
        int zoom=1;
        while(zoom<8 && zoom*scale<1.5f && pixels.length*zoom*zoom<=MAX_PIXELS/4) zoom*=2;
        int width=w*zoom,height=h*zoom;
        float[] rgba=new float[width*height*4];
        int[] queue=new int[pixels.length];
        BitSet seen=new BitSet(pixels.length);
        for(int seed=0;seed<pixels.length;seed++) {
            if((pixels[seed]>>>24)==0 || seen.get(seed)) continue;
            int sx=seed%w,sy=seed/w;
            int left=sx,right=sx,top=sy,bottom=sy;
            queue[0]=seed;
            seen.set(seed);
            int count=1;
            // Neighbours across either seam belong to the same falling sprite.
            for(int i=0;i<count;i++) {
                int p=queue[i],x=p%w,y=p/w;
                int ux=unwrap(x,sx,w),uy=unwrap(y,sy,h);
                left=Math.min(left,ux); right=Math.max(right,ux);
                top=Math.min(top,uy); bottom=Math.max(bottom,uy);
                for(int dy=-1;dy<=1;dy++) for(int dx=-1;dx<=1;dx++) {
                    int next=Math.floorMod(y+dy,h)*w+Math.floorMod(x+dx,w);
                    if((pixels[next]>>>24)==0 || seen.get(next)) continue;
                    seen.set(next);
                    queue[count++]=next;
                }
            }
            // A continuous sheet has no individual centre. Avoid compressing it into a stripe.
            if(right-left+1>w/2 || bottom-top+1>h/2) return new Tile(w,h,pixels);
            double cx=(left+right+1)*0.5,cy=(top+bottom+1)*0.5;
            for(int i=0;i<count;i++) {
                int p=queue[i];
                double x=(cx+(unwrap(p%w,sx,w)-cx)*scale)*zoom;
                double y=(cy+(unwrap(p/w,sy,h)-cy)*scale)*zoom;
                cover(rgba,width,height,x,y,scale*zoom,pixels[p]);
            }
        }
        int[] out=new int[width*height];
        for(int i=0;i<out.length;i++) {
            int k=i*4;
            float alpha=rgba[k+3];
            if(alpha>=0.5f) out[i]=Math.min(255,Math.round(alpha))<<24
                | Math.round(rgba[k+2]/alpha)<<16 | Math.round(rgba[k+1]/alpha)<<8
                | Math.round(rgba[k]/alpha);
        }
        return new Tile(width,height,out);
    }

    private static int unwrap(int value,int seed,int span) {
        return seed+Math.floorMod(value-seed+span/2,span)-span/2;
    }

    // Accumulate exact coverage with premultiplied colours so thin rain stays visible.
    private static void cover(float[] rgba,int w,int h,double x,double y,double side,int color) {
        for(int v=(int)Math.floor(y);v<y+side;v++) {
            double dy=Math.min(y+side,v+1)-Math.max(y,v);
            for(int u=(int)Math.floor(x);u<x+side;u++) {
                double dx=Math.min(x+side,u+1)-Math.max(x,u);
                float alpha=(float)(dx*dy*(color>>>24));
                int k=4*(Math.floorMod(v,h)*w+Math.floorMod(u,w));
                rgba[k]+=alpha*(color&255);
                rgba[k+1]+=alpha*((color>>>8)&255);
                rgba[k+2]+=alpha*((color>>>16)&255);
                rgba[k+3]+=alpha;
            }
        }
    }
}
