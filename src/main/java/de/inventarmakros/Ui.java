package de.inventarmakros;

import java.net.URI;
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
    record Links(Box report,Box repo,Box donate) {
        URI at(double x,double y) {
            if (report.has(x,y)) return Panel.ISSUES;
            if (repo.has(x,y)) return Panel.REPO;
            if (donate.has(x,y)) return Panel.DONATE;
            return null;
        }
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
        return button(b,label,color,over(b));
    }
    private boolean button(Box b,String label,int color,boolean hover) {
        fill(b,hover ? HOVER : background);
        if (font.width(label)>b.w-4 || b.h<=16) {
            float scale=Math.clamp((b.w-4f)/Math.max(1,font.width(label)),0.68f,0.85f);
            String s=clip(label,(int)((b.w-4)/scale));
            scaled(s,b.x+(b.w-Math.round(font.width(s)*scale))/2,b.y+(b.h-7)/2,b.w-4,hover?ACCENT:color,scale);
        } else center(b,label,hover && color!=RED?ACCENT:color);
        return hover;
    }
    private void icon(Box b,Identifier texture,int side) {
        int x=b.x()+(b.w()-side)/2, y=b.y()+(b.h()-side)/2;
        g.blit(texture,x,y,x+side,y+side,0f,1f,0f,1f);
    }

    URI links(Links links,boolean enabled) {
        URI hover=enabled?links.at(mx,my):null;
        button(links.report,"Fehler melden",MUTED,Panel.ISSUES.equals(hover));
        iconButton(links.repo,GITHUB,14,Panel.REPO.equals(hover));
        iconButton(links.donate,BANKNOTE,16,Panel.DONATE.equals(hover));
        return hover;
    }

    private void iconButton(Box box,Identifier texture,int size,boolean highlighted) {
        fill(box,highlighted?HOVER:background);
        icon(box,texture,size);
    }

    // Keep every character of the actual click target, even on narrow screens.
    private String[] urlLines(String url,int available) {
        if (font.width(url)*0.70f<=available) return new String[]{url};
        int cut=-1, longest=Integer.MAX_VALUE;
        for (int i=url.indexOf('/',8);i>=0;i=url.indexOf('/',i+1)) {
            int width=Math.max(font.width(url.substring(0,i+1)),font.width(url.substring(i+1)));
            if (width<longest) { cut=i+1; longest=width; }
        }
        return cut<0?new String[]{url}:new String[]{url.substring(0,cut),url.substring(cut)};
    }

    void linkHint(URI url,int centerX,int bottom,int width) {
        if (url==null) return;
        boolean donate=Panel.DONATE.equals(url);
        String[] lines=donate?new String[]{
            "Dieser Link führt zur Spendenseite",
            "des Mod-Erstellers Krynlis.",
            "Die Spende geht nicht an BlocksTal."
        }:new String[]{Panel.ISSUES.equals(url)?"Fehler auf GitHub melden":"GitHub-Repository öffnen"};
        String[] address=urlLines(url.toASCIIString(),width-16);
        int height=10+lines.length*10+address.length*10;
        int top=bottom-height;
        g.nextStratum();
        fill(new Box(centerX-width/2,top,width,height),0xFF000000);
        int y=top+5;
        for (String line:lines) {
            var text=Component.literal(line);
            if (donate) text.withStyle(ChatFormatting.BOLD);
            centeredLine(text,centerX,y,width-16,donate?0.80f:0.90f,donate?0xFFFF5454:TEXT);
            y+=10;
        }
        float scale=0.85f;
        for (String part:address) scale=Math.min(scale,(width-16f)/Math.max(1,font.width(part)));
        for (String part:address) {
            centeredLine(Component.literal(part),centerX,y+2,width-16,scale,ACCENT);
            y+=10;
        }
    }

    private void centeredLine(Component line,int centerX,int y,int available,float scale,int color) {
        int length=Math.max(1,font.width(line));
        scale=Math.min(scale,available/(float)length);
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(centerX-length*scale/2f,y).scale(scale);
            g.text(font,line,0,0,color,false);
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

    // SDL tracks one text input owner. Return it to the anvil's name field after editing.
    static void releaseInput(net.minecraft.client.gui.screens.Screen screen, EditBox field) {
        if (field==null || !field.isFocused()) return;
        field.setFocused(false);
        if (net.minecraft.client.Minecraft.getInstance().gui.screen()==screen
            && screen.getFocused() instanceof EditBox original && original.isFocused()) original.setFocused(true);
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
