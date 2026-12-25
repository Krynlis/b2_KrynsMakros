package de.inventarmakros;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class Ui {
    static final int PANEL=0xF41A1D21, ROW=0xFF25292E, HOVER=0xFF343E42, BORDER=0xFF41474E;
    static final int TEXT=0xFFF2F4F5, MUTED=0xFFB2B9C1, ACCENT=0xFF88E1CC, RED=0xFFFF9995, INPUT=0xFF121519;
    record Box(int x, int y, int w, int h) {
        boolean has(double px, double py) { return px>=x && px<x+w && py>=y && py<y+h; }
        Box part(int dx,int dy,int width,int height) { return new Box(x+dx,y+dy,width,height); }
    }
    private final GuiGraphicsExtractor g;
    private final Font font;
    private final int mx,my;

    Ui(GuiGraphicsExtractor graphics, Font font, int mx, int my) {
        this.g=graphics;
        this.font=font;
        this.mx=mx;
        this.my=my;
    }

    boolean over(Box b) { return b.has(mx,my); }

    void fill(Box b, int color) { g.fill(b.x,b.y,b.x+b.w,b.y+b.h,color); }
    void frame(Box b, int color) {
        fill(b,color);
        g.outline(b.x,b.y,b.w,b.h,BORDER);
    }
    void text(String label,int x,int y,int maxWidth,int color) {
        String s=clip(label,maxWidth);
        g.text(font,s,x,y,color,false);
    }
    void small(String label,int x,int y,int maxWidth,int color) {
        final float scale=0.85f;
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(x,y).scale(scale);
            g.text(font,clip(label,(int)(maxWidth/scale)),0,0,color,false);
        } finally {
            matrix.popMatrix();
        }
    }
    String clip(String s,int width) {
        return font.width(s)>width ? font.plainSubstrByWidth(s,Math.max(1,width-font.width("...")))+"..." : s;
    }
    void center(Box b,String label,int color) {
        String s=clip(label,b.w-4);
        g.text(font,s,b.x+(b.w-font.width(s))/2,b.y+(b.h-8)/2,color,false);
    }
    boolean button(Box b, String label, int color) {
        boolean hover=over(b);
        fill(b,hover ? HOVER : ROW);
        g.outline(b.x,b.y,b.w,b.h,hover ? ACCENT : BORDER);
        center(b,label,color);
        return hover;
    }
    void refresh(Box b) {
        if (over(b)) fill(b,HOVER);
        int color=over(b)?ACCENT:TEXT;
        // Two short, opposite arrows.
        fill(b.part(4,5,8,1),color);
        fill(b.part(10,4,1,3),color);
        fill(b.part(9,3,1,5),color);
        fill(b.part(4,10,8,1),color);
        fill(b.part(5,9,1,3),color);
        fill(b.part(6,8,1,5),color);
    }

    static EditBox input(Font font, Box b, String initial, String description) {
        EditBox field=new EditBox(font,b.x+4,b.y+(b.h-8)/2,b.w-8,10,Component.literal(description));
        field.setMaxLength(40);
        field.setBordered(false);
        field.setTextShadow(false);
        field.setTextColor(TEXT);
        field.setValue(initial);
        field.setFocused(true);
        field.setHighlightPos(0);
        return field;
    }
}
