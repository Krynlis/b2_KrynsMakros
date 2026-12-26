package de.inventarmakros;

import java.net.URI;
import static de.inventarmakros.UiMotion.Kind.*;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

final class Ui {
    private static Identifier mask(String name) {
        return Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/"+name+"_mask.png");
    }
    private static final Identifier GITHUB=mask("github"), BANKNOTE=mask("banknote");
    private static final Identifier ICEPHOENIX=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/icephoenix.png");
    private static final Identifier OVERLAY=mask("overlay"), PALETTE=mask("palette"), SETTINGS=mask("settings");
    private static final Identifier SMITHING=mask("smithing"), CUBE=mask("cube");
    private static final Identifier WING=mask("wing"), CLOCK=mask("clock");
    private static final Identifier CORNERS=Identifier.fromNamespaceAndPath("inventarmakros","textures/gui/corners.png");
    // Five columns of 32 px glyphs with a 2 px transparent gutter on every side.
    enum Icon {
        MAGNET,PICK,FILTER,BOOK,FLAG,
        PLANT,FIRE,UNDO,BAG,CHEST,
        BENCH,SAW,SMITHING,BED,HOME,
        ADD,REFRESH,BUBBLE,SEND,ALERT,
        CUBE,WING,CLOCK
    }
    static final int BUTTON_H=12, GAP=2, INSET=8;
    static final float TITLE=0.88f, BODY=0.76f, CAPTION=0.68f;
    static final int PANEL=0xFF192128, ROW=0xFF242E36, HOVER=0xFF39494E, BORDER=0x1CFFFFFF;
    static final int TEXT=0xFFF2F4F3, MUTED=0xFFB9C5CB, ACCENT=0xFF91E4C9, RED=0xFFFF9995, INPUT=0xEE0F1519;
    static final int LIST_TEXT=0xFFE3E8EA, HIGHLIGHT=0xFFA7F4DA;
    record Box(int x, int y, int w, int h) {
        boolean has(double px, double py) { return px>=x && px<x+w && py>=y && py<y+h; }
        Box part(int dx,int dy,int width,int height) { return new Box(x+dx,y+dy,width,height); }
        Box control(int dx,int dy,int width) { return part(dx,dy,width,BUTTON_H); }
    }
    record Links(Box report,Box themes,Box repo,Box donate) {
        URI at(double x,double y) {
            if (report.has(x,y)) return Panel.ISSUES;
            if (repo.has(x,y)) return Panel.REPO;
            if (donate.has(x,y)) return Panel.DONATE;
            return null;
        }
    }
    private static final UiMotion motion=new UiMotion();
    private final GuiGraphicsExtractor g;
    private final Font font;
    private final int mx,my;
    private final int background;
    final Theme theme;
    private final int cornerU,cornerV,radius;

    Ui(GuiGraphicsExtractor graphics, Font font, int mx, int my, int background,Theme theme) {
        this.theme=theme;
        this.g=graphics;
        SharpText.begin(graphics);
        var mod=Inventarmakros.instance;
        motion.begin(Inventarmakros.now(),System.identityHashCode(Minecraft.getInstance().gui.screen()),
            mod==null || mod.settings==null || mod.settings.animations);
        this.background=background;
        this.font=font;
        this.mx=mx;
        this.my=my;
        int scale=Math.clamp(Minecraft.getInstance().getWindow().getGuiScale(),1,16);
        radius=scale*2;
        cornerU=(scale-1)%4*68+2;
        cornerV=(scale-1)/4*68+2;
    }

    boolean over(Box b) { return b.has(mx,my); }
    // Minecraft applies the requested cursor for this frame only.
    void hand() { g.requestCursor(CursorTypes.POINTING_HAND); }
    static void itemCursor(GuiGraphicsExtractor graphics,Slot hovered) {
        if (hovered!=null && hovered.hasItem()) graphics.requestCursor(CursorTypes.POINTING_HAND);
    }
    private void symbol(Identifier image,int x,int y,int side,boolean hot) {
        g.blit(RenderPipelines.GUI_TEXTURED,image,x,y,0,0,side,side,1,1,1,1,theme.icon(hot));
    }
    void glyph(Icon glyph,int x,int y,int size) {
        glyph(glyph,x,y,size,false);
    }
    private void glyph(Icon glyph,int x,int y,int size,boolean hot) {
        Identifier separate=switch (glyph) {
            case CUBE -> CUBE;
            case SMITHING -> SMITHING;
            case WING -> WING;
            case CLOCK -> CLOCK;
            default -> null;
        };
        if (separate!=null) {
            symbol(separate,x,y,size,hot);
            return;
        }
        int u=glyph.ordinal()%5*36+2, v=glyph.ordinal()/5*36+2;
        g.blit(RenderPipelines.GUI_TEXTURED,OVERLAY,x,y,u,v,size,size,32,32,180,144,theme.icon(hot));
    }
    void glyphButton(Box b,Icon glyph,boolean enabled) {
        buttonBase(b,enabled);
        glyph(glyph,b.x+(b.w-8)/2,b.y+(b.h-8)/2,8,enabled && over(b));
    }
    private int shade(int rgb) { return (background & 0xFF000000) | rgb; }
    void rail(Box b) {
        swatch(b,theme.color(background));
        fill(b.part(0,0,b.w,1),BORDER);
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
    void buttonBase(Box b) {
        buttonBase(b,true);
    }
    private int buttonBase(Box b,boolean enabled) {
        boolean hot=enabled && over(b);
        if (hot) hand();
        float t=buttonSurface(b,enabled,hot);
        if(t>0)fill(b.part(0,2,1,b.h-4),opacity(ACCENT,t));
        return theme.action(enabled,hot).text();
    }
    private static int opacity(int color,float amount) {
        return (color&0xFFFFFF) | (Math.round((color>>>24)*amount)<<24);
    }
    private float buttonSurface(Box b,boolean enabled,boolean hot) {
        float t=motion.sample(BUTTON,b,hot?1:0);
        int base=theme.action(enabled,false).fill();
        if(t>0)base=net.minecraft.util.ARGB.srgbLerp(t,base,theme.action(enabled,true).fill());
        swatch(b,base);
        return t;
    }
    void key(OverlayLayout.Action action,String value) {
        Box b=action.box();
        buttonBase(b);
        int pad=keyPadding(b), textX=8+2*pad;
        glyph(action.icon(),b.x+pad,b.y+(b.h-8)/2,8,over(b));
        int room=b.w-textX-pad;
        if (!value.isEmpty()) {
            int width=Math.min(room/2,Math.max(36,value.length()*4+5));
            caption(b.part(b.w-pad-width,0,width,b.h),value,TEXT);
            room-=width+GAP;
        }
        String label=action.label();
        if (action.icon()==Icon.BOOK && font.width(label)*0.58f>room) label="Quests";
        fit(b.part(textX,0,room,b.h),label,TEXT,BODY);
    }

    private static int keyPadding(Box b) { return b.w<74?3:b.w<85?4:5; }
    static String switchLabel(String label,String detail) {
        return detail.isBlank()?label:label+" · "+detail;
    }
    void switchKey(Box b,Icon icon,String label,String detail,ServerToggles.State state) {
        buttonBase(b);
        int pad=keyPadding(b), textX=8+2*pad;
        glyph(icon,b.x+pad,b.y+(b.h-8)/2,8,over(b));
        int width=b.w<74?17:b.w<85?21:26;
        var track=b.part(b.w-pad-width,1,width,b.h-2);
        switchState(track,state);
        Box inside=b.part(textX,0,track.x-b.x-textX-pad,b.h);
        String full=switchLabel(label,detail);
        // The full profile is also shown in the hover hint.
        if (detail.length()>4 && font.width(full)*0.65f>inside.w) {
            int space=(int)(inside.w/0.65f)-font.width(label+" · ");
            String prefix=detail.substring(0,detail.offsetByCodePoints(0,Math.min(3,detail.codePointCount(0,detail.length()))));
            full=switchLabel(label,clip(detail,Math.max(space,font.width(prefix+"..."))));
        }
        fit(inside,full,TEXT,BODY);
    }

    void setting(Box b,String title,boolean on) {
        buttonBase(b);
        fit(b.part(5,0,b.w-38,b.h),title,TEXT,BODY);
        switchState(b.part(b.w-30,1,26,b.h-2),on?ServerToggles.State.ON:ServerToggles.State.OFF);
    }

    private void switchState(Box track,ServerToggles.State state) {
        swatch(track,theme.field());

        if (state==ServerToggles.State.UNKNOWN) {
            fill(track.part((track.w-5)/2,track.h/2,5,1),MUTED);
            return;
        }
        boolean on=state==ServerToggles.State.ON;
        float position=motion.sample(SWITCH,track,on?1:0);
        if(position>0)rounded(track,opacity(0x2491E4C9,position));
        int color=on?ACCENT:MUTED;
        int knob=track.w>=26?6:0;
        if (knob>0) {
            int x=2+Math.round((track.w-knob-4)*position);
            int tint=net.minecraft.util.ARGB.srgbLerp(position,theme.color(MUTED),theme.color(ACCENT));
            swatch(track.part(x,(track.h-knob)/2,knob,knob),tint);
            color=opacity(color,Math.clamp(((on?position:1-position)-0.66f)*3,0f,1f));
        }
        int space=knob>0?knob+3:0;
        Box label=track.part((on?0:space)+1,0,track.w-space-2,track.h);
        if((color>>>24)>0)label(font,label,on?"An":"Aus",color,CAPTION,true);
    }
    void mixHint(Box footer,String name,String help) {
        rounded(footer,PANEL);
        int cx=footer.x+footer.w/2;
        centeredLine(name,cx,footer.y+4,footer.w-10,0.95f,ACCENT);
        centeredLine(help,cx,footer.y+17,footer.w-10,0.75f,MUTED);
    }
    void fit(Box box,String label,int color,float scale) {
        label(font,box,label,color,scale,false);
    }
    void right(Box b,String text,int color,float size) {
        if (SharpText.right(g,font,b,text,theme.color(color),size)) return;
        int w=Math.min(b.w,(int)Math.ceil(font.width(text)*size));
        fit(b.part(b.w-w,0,w,b.h),text,color,size);
    }
    void heading(Box box,String label) {
        fit(box,label,TEXT,TITLE);
    }
    void title(Box b,Icon icon,String text) {
        glyph(icon,b.x,b.y+(b.h-10)/2,10);
        heading(b.part(14,0,b.w-14,b.h),text);
    }
    void badge(Box box,String label,boolean active) {
        rounded(box,active?0x3A91E4C9:0x15FFFFFF);
        float scale=Math.min(0.67f,(box.h-1)/9f);
        label(font,box,label,active?ACCENT:MUTED,scale,true);
    }
    // Keep the original blue artwork independent of the selected theme.
    private static void phoenix(GuiGraphicsExtractor graphics,int x,int y,int side) {
        graphics.blit(RenderPipelines.GUI_TEXTURED,ICEPHOENIX,x,y,0,0,side,side,1,1,1,1,0xFFFFFFFF);
    }
    static void tabLogo(GuiGraphicsExtractor graphics,int x,int y) { phoenix(graphics,x,y-1,10); }
    void logo(int x,int y) { phoenix(g,x,y,20); }

    void fill(Box b, int color) { g.fill(b.x,b.y,b.x+b.w,b.y+b.h,theme.color(color)); }
    // track is already in framebuffer pixels, including the HUD offset.
    void pixelBar(String id,Box track,int guiScale,double fraction,int color) {
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.identity().scale(1f/guiScale);
            progress(id,track,fraction,0x38FFFFFF,color);
        } finally { pose.popMatrix(); }
    }
    void progress(String id,Box track,double fraction,int background,int color) {
        fill(track,background);
        int filled=Math.round(track.w()*motion.progress(id,(float)fraction));
        if(filled>0)fill(track.part(0,0,filled,track.h()),color);
    }
    void dialog(Box b,int footerY) {
        // A modal obscures the hover target underneath, including vanilla text fields.
        g.requestCursor(CursorType.DEFAULT);
        rounded(b,PANEL);
        fill(b.part(1,1,b.w-2,Math.min(20,b.h-2)),0x09FFFFFF);
        float opening=motion.sample(DIALOG,b,1);
        fill(b.part(INSET,0,Math.min(8+Math.round(24*opening),b.w-2*INSET),1),ACCENT);
        fill(b.part(INSET,footerY,b.w-2*INSET,1),BORDER);
    }
    void listRow(Box b,boolean selected,boolean hot) {
        if (hot) hand();
        float t=motion.sample(ROW_HOVER,b,hot?1:0);
        if(selected)rounded(b,ROW);
        if(t>0)swatch(b,opacity(theme.rowHover(),t));
        if (selected) fill(b.part(0,2,1,b.h-4),ACCENT);
    }
    void slider(Box bar,int start,int end,int value,boolean focused) {
        if (over(bar)) hand();
        int cy=bar.y+bar.h/2;
        swatch(new Box(start,cy-1,end-start,2),theme.thumbTrack());
        if (value>start) fill(new Box(start,cy-1,value-start,2),ACCENT);
        float halo=motion.sample(SLIDER,bar,focused || over(bar)?1:0);
        if (halo>0) rounded(new Box(value-5,cy-5,10,10),opacity(0x4091E4C9,halo));
        rounded(new Box(value-3,cy-4,6,8),focused || over(bar)?HIGHLIGHT:TEXT);
    }
    void text(String label,int x,int y,int maxWidth,int color) {
        scaled(label,x,y,maxWidth,color,1);
    }
    void small(String label,int x,int y,int maxWidth,int color) {
        float factor=Math.min(0.85f,maxWidth/(float)Math.max(1,font.width(label)));
        scaled(label,x,y,maxWidth,color,factor);
    }
    void scaled(String label,int x,int y,int maxWidth,int color,float scale) {
        int height=Math.max(2,Math.round(13*scale));
        Box b=new Box(x,y+Math.round(4*scale-height/2f),maxWidth,height);
        fit(b,clip(label,(int)Math.ceil(maxWidth/scale)),color,scale);
    }
    private void label(Font face,Box box,String label,int color,float size,boolean centered) {
        if (SharpText.draw(g,face,box,label,theme.color(color),size,centered)) return;
        int length=Math.max(1,face.width(label));
        float scale=Math.min(size,box.w/(float)length);
        float x=centered?box.x+(box.w-length*scale)/2f:box.x;
        var matrix=g.pose();
        matrix.pushMatrix();
        try {
            matrix.translate(x,box.y+(box.h-8*scale)/2f).scale(scale);
            g.text(face,label,0,0,theme.color(color),false);
        } finally {
            matrix.popMatrix();
        }
    }
    String clip(String s,int width) {
        return font.width(s)>width ? font.plainSubstrByWidth(s,Math.max(1,width-font.width("...")))+"..." : s;
    }
    void center(Box b,String label,int color) {
        label(font,b.part(2,0,b.w-4,b.h),clip(label,b.w-4),color,1,true);
    }
    void caption(Box b,String text,int color) {
        label(font,b.part(2,0,b.w-4,b.h),text,color,BODY,true);
    }
    void button(Box b,String label) {
        button(b,label,true);
    }
    void button(Box b,String label,boolean enabled) {
        int text=buttonBase(b,enabled);
        label(font,b.part(2,0,b.w-4,b.h),label,text,BODY,true);
    }
    void choice(Box b,String label,boolean selected) {
        button(b,label);
        float t=motion.sample(SELECT,b,selected?1:0);
        int w=Math.round((b.w-6)*t);
        if(w>0)fill(b.part((b.w-w)/2,b.h-2,w,2),opacity(ACCENT,t));
    }
    void dialogInput(Box b,boolean focused) {
        if (over(b)) g.requestCursor(CursorTypes.IBEAM);
        swatch(b,theme.field());
        fill(b.part(2,b.h-1,b.w-4,1),focused?ACCENT:over(b)?MUTED:BORDER);
    }
    void settingsButton(Box box,boolean enabled) {
        boolean hot=enabled&&over(box);
        if(hot)hand();
        iconButton(box,SETTINGS,9,hot);
    }

    URI links(Links links,boolean enabled) {
        URI hover=enabled?links.at(mx,my):null;
        if (hover!=null || enabled && over(links.themes)) hand();
        Box report=links.report;
        buttonSurface(report,true,Panel.ISSUES.equals(hover));
        glyph(Icon.ALERT,report.x+4,report.y+2,8,Panel.ISSUES.equals(hover));
        fit(report.part(15,0,report.w-18,report.h),report.w<62?"Fehler":"Fehler melden",TEXT,BODY);
        iconButton(links.themes,PALETTE,9,enabled && over(links.themes));
        iconButton(links.repo,GITHUB,9,Panel.REPO.equals(hover));
        iconButton(links.donate,BANKNOTE,9,Panel.DONATE.equals(hover));
        return hover;
    }

    private void iconButton(Box box,Identifier texture,int size,boolean highlighted) {
        buttonSurface(box,true,highlighted);
        symbol(texture,box.x+(box.w-size)/2,box.y+(box.h-size)/2,size,highlighted);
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
        rounded(new Box(centerX-width/2,top,width,height),PANEL);
        int y=top+5;
        var heavy=MacroFonts.Face.ARIAL.loaded?MacroFonts.Face.ARIAL:MacroFonts.Face.ARCHIVO;
        Font caption=donate && heavy.loaded?heavy.select(Minecraft.getInstance().font):font;
        for (String line:lines) {
            centeredLine(caption,line,centerX,y,width-16,donate?0.80f:0.90f,donate?0xFFFF5454:TEXT);
            y+=10;
        }
        float scale=0.85f;
        for (String part:address) scale=Math.min(scale,(width-16f)/Math.max(1,font.width(part)));
        for (String part:address) {
            centeredLine(part,centerX,y+2,width-16,scale,ACCENT);
            y+=10;
        }
    }

    private void centeredLine(String line,int centerX,int y,int available,float scale,int color) {
        centeredLine(font,line,centerX,y,available,scale,color);
    }

    private void centeredLine(Font face,String line,int centerX,int y,int available,float scale,int color) {
        label(face,new Box(centerX-available/2,y-2,available,11),line,color,scale,true);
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
