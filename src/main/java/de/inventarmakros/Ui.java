package de.inventarmakros;

import java.net.URI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class Ui {
    private static final Identifier GITHUB=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/github.png");
    private static final Identifier BANKNOTE=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/banknote.png");
    private static final Identifier ICEPHOENIX=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/icephoenix.png");
    private static final Identifier OVERLAY=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/overlay.png");
    private static final Identifier PALETTE=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/palette.png");
    private static final Identifier SMITHING=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/smithing.png");
    private static final Identifier CUBE=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/cube.png");
    private static final Identifier CORNERS=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/corners.png");
    // Five columns of 32 px glyphs with a 2 px transparent gutter on every side.
    enum Icon {
        MAGNET,PICK,FILTER,BOOK,FLAG,
        PLANT,FIRE,UNDO,BAG,CHEST,
        BENCH,SAW,SMITHING,BED,HOME,
        ADD,REFRESH,BUBBLE,SEND,ALERT,
        CUBE
    }
    static final int PANEL=0xEA192128, ROW=0xFF242E36, HOVER=0xF039494E, BORDER=0x1CFFFFFF;
    static final int TEXT=0xFFF2F4F3, MUTED=0xFFB9C5CB, ACCENT=0xFF91E4C9, RED=0xFFFF9995, INPUT=0xEE0F1519;
    static final int LIST_TEXT=0xFFE3E8EA, SELECTED=0xB52E514A, HIGHLIGHT=0xFFA7F4DA;
    record Box(int x, int y, int w, int h) {
        boolean has(double px, double py) { return px>=x && px<x+w && py>=y && py<y+h; }
        Box part(int dx,int dy,int width,int height) { return new Box(x+dx,y+dy,width,height); }
    }
    record Links(Box report,Box themes,Box repo,Box donate) {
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
    final Theme theme;
    private final int cornerU,cornerV,radius;

    Ui(GuiGraphicsExtractor graphics, Font font, int mx, int my, int background,Theme theme) {
        this.theme=theme;
        this.g=graphics;
        this.background=background;
        this.font=font;
        this.mx=mx;
        this.my=my;
        int scale=Math.clamp(Minecraft.getInstance().getWindow().getGuiScale(),1,16);
        radius=scale*2;
        cornerU=(scale-1)%4*68+2;
        cornerV=(scale-1)/4*68+2;
    }

    private Identifier styled(Identifier image) {
        return theme==Theme.GRAY?image.withPath(path->path.replace(".png","_gray.png")):image;
    }
    boolean over(Box b) { return b.has(mx,my); }
    void glyph(Icon glyph,int x,int y,int size) {
        if (glyph==Icon.CUBE || glyph==Icon.SMITHING) {
            g.blit(styled(glyph==Icon.CUBE?CUBE:SMITHING),x,y,x+size,y+size,0f,1f,0f,1f);
            return;
        }
        int u=glyph.ordinal()%5*36+2, v=glyph.ordinal()/5*36+2;
        g.blit(styled(OVERLAY),x,y,x+size,y+size,u/180f,(u+32)/180f,v/144f,(v+32)/144f);
    }
    void glyphButton(Box b,Icon glyph) {
        if (over(b)) rounded(b,HOVER);
        glyph(glyph,b.x+(b.w-8)/2,b.y+(b.h-8)/2,8);
    }
    int shade(int rgb) { return (background & 0xFF000000) | rgb; }
    void rail(Box b) {
        int split=b.y+b.h/3;
        g.fillGradient(b.x,b.y,b.x+b.w,split,theme.color(shade(0x293840)),theme.color(background));
        g.fillGradient(b.x,split,b.x+b.w,b.y+b.h,theme.color(background),theme.color(shade(0x18232B)));
    }
    // Sample alpha coverage at screen resolution. No overlap, even with translucent panels.
    void rounded(Box b,int color) {
        swatch(b,theme.color(color));
    }
    void swatch(Box b,int color) {
        if (b.h<5 || b.w<6) { g.fill(b.x,b.y,b.x+b.w,b.y+b.h,color); return; }
        int right=b.x+b.w, bottom=b.y+b.h;
        g.fill(b.x,b.y+2,right,bottom-2,color);
        g.fill(b.x+2,b.y,right-2,b.y+2,color);
        g.fill(b.x+2,bottom-2,right-2,bottom,color);
        corner(b.x,b.y,cornerU,cornerV,color);
        corner(right-2,b.y,cornerU+radius,cornerV,color);
        corner(b.x,bottom-2,cornerU,cornerV+radius,color);
        corner(right-2,bottom-2,cornerU+radius,cornerV+radius,color);
    }
    private void corner(int x,int y,int u,int v,int color) {
        g.blit(RenderPipelines.GUI_TEXTURED,CORNERS,x,y,u,v,2,2,radius,radius,272,272,color);
    }
    void key(OverlayLayout.Action action) {
        Box b=action.box();
        rounded(b,over(b)?HOVER:shade(0x36434C));
        int pad=b.w<85?4:6;
        int size=b.h<16?8:10, textX=pad+size+pad;
        glyph(action.icon(),b.x+pad,b.y+(b.h-size)/2,size);
        int room=b.w-textX-pad;
        String label=action.label();
        if (action.icon()==Icon.BOOK && font.width(label)*0.58f>room) label="Quests";
        caption(b.part(textX,0,room,b.h),label,TEXT,0.75f);
    }

    static String switchLabel(String label,String detail) {
        return detail.isBlank()?label:label+" · "+detail;
    }
    void switchKey(Box b,Icon icon,String label,String detail,ServerToggles.State state) {
        rounded(b,over(b)?HOVER:shade(0x30474B));
        int pad=b.w<74?3:b.w<85?4:6;
        int size=b.w<74 || b.h<16?8:10, textX=pad+size+pad;
        glyph(icon,b.x+pad,b.y+(b.h-size)/2,size);
        int width=b.w<74?17:b.w<85?21:27, height=Math.min(12,b.h-4);
        var track=b.part(b.w-pad-width,(b.h-height)/2,width,height);
        switchState(track,state);
        Box inside=b.part(textX,0,track.x-b.x-textX-pad,b.h);
        String full=switchLabel(label,detail);
        if (detail.isBlank() || font.width(full)*0.65f<=inside.w) {
            caption(inside,full,TEXT,0.75f);
            return;
        }
        // Keep the label and the entire state visible even when the profile name is long.
        int top=inside.h/2, inset=inside.h<16?1:0;
        caption(inside.part(0,0,inside.w,top-inset),label,TEXT,0.7f);
        float scale=inside.h<16?0.62f:0.68f;
        caption(inside.part(0,top,inside.w,inside.h-top-inset),clip(detail,(int)(inside.w/0.65f)),MUTED,scale);
    }

    private void switchState(Box track,ServerToggles.State state) {
        if (state==ServerToggles.State.UNKNOWN) {
            rounded(track,0x97202B32);
            fill(track.part((track.w-5)/2,track.h/2,5,1),MUTED);
            return;
        }
        boolean on=state==ServerToggles.State.ON;
        int color=on?HIGHLIGHT:0xFFFFB8AF;
        rounded(track,on?0xFF255248:0xFF503337);
        int knob=track.w>=27?6:0;
        if (knob>0) rounded(track.part(on?track.w-knob-3:3,(track.h-knob)/2,knob,knob),color);
        int space=knob>0?knob+3:0;
        int cx=track.x+(track.w+(on?-space:space))/2;
        Box label=track.part((on?0:space)+1,0,track.w-space-2,track.h);
        if (!SharpText.draw(g,font,label,on?"An":"Aus",theme.color(color),0.70f,true))
            centeredLine(Component.literal(on?"An":"Aus"),cx,track.y+(track.h-6)/2,track.w-space-3,0.75f,color);
    }
    void mixHint(Box footer,String name,String help) {
        rounded(footer,0xF7132025);
        int cx=footer.x+footer.w/2;
        centeredLine(Component.literal(name),cx,footer.y+4,footer.w-10,0.95f,ACCENT);
        centeredLine(Component.literal(help),cx,footer.y+17,footer.w-10,0.75f,MUTED);
    }
    void fit(Box box,String label,int color,float scale) {
        float factor=Math.min(scale,box.w/(float)Math.max(1,font.width(label)));
        scaled(label,box.x,box.y+Math.round((box.h-8*factor)/2f),box.w,color,factor);
    }
    void heading(Box box,String label) {
        // Minecraft's synthetic bold draws a second, offset copy of each TrueType glyph.
        caption(box,label,ACCENT,0.84f);
    }
    void caption(Box box,String label,int color,float scale) {
        if (!SharpText.draw(g,font,box,label,theme.color(color),scale,false)) fit(box,label,color,scale);
    }
    void badge(Box box,String label,boolean active) {
        rounded(box,active?0x3A91E4C9:0x15FFFFFF);
        float scale=Math.min(0.67f,(box.h-1)/9f);
        int dx=Math.max(0,Math.round((box.w-font.width(label)*scale)/2));
        fit(box.part(dx,0,box.w-dx,box.h),label,active?ACCENT:MUTED,scale);
    }
    void logo(int x,int y) { g.blit(styled(ICEPHOENIX),x,y,x+20,y+20,0f,1f,0f,1f); }

    void fill(Box b, int color) { g.fill(b.x,b.y,b.x+b.w,b.y+b.h,theme.color(color)); }
    void frame(Box b, int color) {
        fill(b,color);
        g.outline(b.x,b.y,b.w,b.h,BORDER);
    }
    void text(String label,int x,int y,int maxWidth,int color) {
        String s=clip(label,maxWidth);
        g.text(font,s,x,y,theme.color(color),false);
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
            g.text(font,clip(label,(int)Math.ceil(maxWidth/scale)),0,0,theme.color(color),false);
        } finally {
            matrix.popMatrix();
        }
    }
    String clip(String s,int width) {
        return font.width(s)>width ? font.plainSubstrByWidth(s,Math.max(1,width-font.width("...")))+"..." : s;
    }
    void center(Box b,String label,int color) {
        String s=clip(label,b.w-4);
        g.text(font,s,b.x+(b.w-font.width(s))/2,b.y+(b.h-8)/2,theme.color(color),false);
    }
    boolean button(Box b, String label, int color) {
        return button(b,label,color,over(b));
    }
    private boolean button(Box b,String label,int color,boolean hover) {
        rounded(b,hover ? HOVER : background);
        if (font.width(label)>b.w-4 || b.h<=16) {
            float scale=Math.clamp((b.w-4f)/Math.max(1,font.width(label)),0.68f,0.85f);
            String s=clip(label,(int)((b.w-4)/scale));
            scaled(s,b.x+(b.w-Math.round(font.width(s)*scale))/2,b.y+(b.h-7)/2,b.w-4,hover?ACCENT:color,scale);
        } else center(b,label,hover && color!=RED?ACCENT:color);
        return hover;
    }
    private void icon(Box b,Identifier texture,int side) {
        int x=b.x()+(b.w()-side)/2, y=b.y()+(b.h()-side)/2;
        g.blit(styled(texture),x,y,x+side,y+side,0f,1f,0f,1f);
    }

    URI links(Links links,boolean enabled) {
        URI hover=enabled?links.at(mx,my):null;
        Box report=links.report;
        if (Panel.ISSUES.equals(hover)) rounded(report,HOVER);
        glyph(Icon.ALERT,report.x+4,report.y+(report.h-10)/2,10);
        fit(report.part(18,0,report.w-20,report.h),report.w<62?"Fehler":"Fehler melden",MUTED,0.69f);
        if (enabled && over(links.themes)) rounded(links.themes,HOVER);
        icon(links.themes,PALETTE,12);
        iconButton(links.repo,GITHUB,11,Panel.REPO.equals(hover));
        iconButton(links.donate,BANKNOTE,11,Panel.DONATE.equals(hover));
        return hover;
    }

    private void iconButton(Box box,Identifier texture,int size,boolean highlighted) {
        if (highlighted) rounded(box,HOVER);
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
        rounded(new Box(centerX-width/2,top,width,height),0xFF132025);
        int y=top+5;
        var heavy=MacroFonts.Face.ARIAL.loaded?MacroFonts.Face.ARIAL:MacroFonts.Face.ARCHIVO;
        Font caption=donate && heavy.loaded?heavy.select(Minecraft.getInstance().font):font;
        for (String line:lines) {
            centeredLine(caption,Component.literal(line),centerX,y,width-16,donate?0.80f:0.90f,donate?0xFFFF5454:TEXT);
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
        centeredLine(font,line,centerX,y,available,scale,color);
    }

    private void centeredLine(Font face,Component line,int centerX,int y,int available,float scale,int color) {
        int length=Math.max(1,face.width(line));
        scale=Math.min(scale,available/(float)length);
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(centerX-length*scale/2f,y).scale(scale);
            g.text(face,line,0,0,theme.color(color),false);
        } finally {
            matrix.popMatrix();
        }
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
