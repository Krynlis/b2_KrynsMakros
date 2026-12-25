package de.inventarmakros;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;

final class Ui {
    private static final Identifier GITHUB=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/github.png");
    private static final Identifier BANKNOTE=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/banknote.png");
    private static final Identifier ICEPHOENIX=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/icephoenix.png");
    static final int PANEL=0xCC000000, ROW=0xFF121416, HOVER=0xF01B2928, BORDER=0x2FFFFFFF;
    static final int TEXT=0xFFE9EDEC, MUTED=0xFFADB6B5, ACCENT=0xFF88E1CC, RED=0xFFFF9995, INPUT=0xFF070809;
    record Box(int x, int y, int w, int h) {
        boolean has(double px, double py) { return px>=x && px<x+w && py>=y && py<y+h; }
        Box part(int dx,int dy,int width,int height) { return new Box(x+dx,y+dy,width,height); }
    }
    private final GuiGraphicsExtractor g;
    private final Font font;
    private final int mx,my;
    private final int background;

    Ui(GuiGraphicsExtractor graphics, Font font, int mx, int my, int background) {
        this.g=graphics;
        this.background=background;
        this.font=font;
        this.mx=mx;
        this.my=my;
    }

    boolean over(Box b) { return b.has(mx,my); }
    void logo(int x,int y) { g.blit(ICEPHOENIX,x,y,x+20,y+20,0f,1f,0f,1f); }
    void panel(Box b) { fill(b,background); }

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
        float factor=Math.min(0.85f,maxWidth/(float)Math.max(1,font.width(label)));
        scaled(label,x,y,maxWidth,color,factor);
    }
    void scaled(String label,int x,int y,int maxWidth,int color,float scale) {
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
        fill(b,hover ? HOVER : background);
        if (font.width(label)>b.w-4 || b.h<=16) {
            float scale=Math.clamp((b.w-4f)/Math.max(1,font.width(label)),0.68f,0.85f);
            String s=clip(label,(int)((b.w-4)/scale));
            scaled(s,b.x+(b.w-Math.round(font.width(s)*scale))/2,b.y+(b.h-7)/2,b.w-4,hover?ACCENT:color,scale);
        } else center(b,label,hover && color!=RED?ACCENT:color);
        return hover;
    }
    void repository(Box b,boolean allowHover) {
        boolean hover=allowHover && over(b);
        fill(b,hover?HOVER:background);
        int side=Math.min(14,b.h()-3);
        int x=b.x()+(b.w()-side)/2, y=b.y()+(b.h()-side)/2;
        g.blit(GITHUB,x,y,x+side,y+side,0f,1f,0f,1f);
        if (hover) {
            g.nextStratum();
            String label="GitHub-Repository öffnen";
            int width=font.width(label)+14;
            Box tip=new Box(b.x()+b.w()-width,b.y()-22,width,19);
            fill(tip,ROW);
            center(tip,label,ACCENT);
        }
    }
    void sponsor(Box b,boolean allowHover) {
        boolean hover=allowHover && over(b);
        panel(b);
        int side=16;
        int x=b.x()+(b.w()-side)/2, y=b.y()+(b.h()-side)/2;
        g.blit(BANKNOTE,x,y,x+side,y+side,0f,1f,0f,1f);
        if (!hover) return;
        g.nextStratum();
        Component[] lines={
            Component.literal("Dieser Link führt zur Spendenseite").withStyle(ChatFormatting.BOLD),
            Component.literal("des Mod-Erstellers Krynlis.").withStyle(ChatFormatting.BOLD),
            Component.literal("Die Spende geht nicht an BlocksTal.").withStyle(ChatFormatting.BOLD)
        };
        int width=1;
        for (Component line:lines) width=Math.max(width,font.width(line));
        float scale=Math.min(0.8f,(b.x()+b.w()-24f)/width);
        int w=(int)Math.ceil(width*scale)+24;
        int left=b.x()+b.w()-w,top=b.y()-41;
        fill(new Box(left,top,w,38),0xFA050303);
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(left+7,top+5).scale(scale);
            for (int i=0;i<lines.length;i++) g.text(font,lines[i],0,i*13,0xFFFF5454,false);
        } finally {
            matrix.popMatrix();
        }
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
