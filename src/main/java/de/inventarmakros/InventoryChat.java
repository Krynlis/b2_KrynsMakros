package de.inventarmakros;

import com.mojang.blaze3d.platform.InputConstants;
import de.inventarmakros.mixin.ChatAccessor;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.input.*;
import net.minecraft.client.multiplayer.chat.*;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringDecomposer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.apache.commons.lang3.StringUtils;
import static de.inventarmakros.Ui.*;

/** A screen-local view of Minecraft's chat. No second message history or saved drafts. */
final class InventoryChat {
    private final Minecraft mc=Minecraft.getInstance();
    private final Inventarmakros mod;
    private final Screen screen;
    private final Box history,input,send;
    private final OverlayLayout.Chat layout;
    private final int rows;
    private final Map<GuiMessage,List<FormattedCharSequence>> cache=new IdentityHashMap<>();
    private final Map<Style,Style> palette=new HashMap<>();
    private Font wrappedFont;
    private int wrappedScale;
    private EditBox field;
    private CommandSuggestions suggestions;
    private final ChatHistory sentHistory=new ChatHistory();
    private boolean recalling;
    private boolean focused,escapeHeld;
    private int openingKey=-1,offset;
    private double wheel;
    private String error="",draft="";

    InventoryChat(Inventarmakros mod,Screen screen,OverlayLayout.Chat layout) {
        this.mod=mod;
        this.screen=screen;
        this.layout=layout;
        input=layout.input();
        send=layout.send();
        history=layout.history();
        rows=layout.rows();
    }

    String draft(){return field==null?draft:field.getValue();}
    void restoreDraft(String text){draft=text;}

    int width() { return history.w(); }
    boolean focused() { return focused; }
    boolean enabled() {
        return !mc.gui.hud.isHidden() && mc.options.chatVisibility().get()!=ChatVisiblity.HIDDEN;
    }
    boolean hit(double x,double y) {
        return enabled() && (input.has(x,y) || send.has(x,y));
    }
    private boolean shortcutsAllowed() {
        if (screen instanceof AnvilScreen) return false;
        var target=screen.getFocused();
        return target==null || !(target instanceof EditBox) && !target.capturesInput();
    }
    boolean mouseShortcut(MouseButtonEvent e) {
        return enabled() && !focused && shortcutsAllowed() && mc.options.keyChat.matchesMouse(e);
    }
    private void focus() {
        if (focused || mc.player==null) return;
        if (field==null) {
            Font font=mod.settings.face.select(mc.font);
            field=Ui.input(font,input,"","Chat");
            field.setWidth(layout.fieldWidth());
            field.setMaxLength(256);
            field.setValue(draft);
            draft="";
            int limit=Math.clamp((int)(history.h()/(12*layout.zoom())),1,10);
            suggestions=new CommandSuggestions(mc,screen,field,font,false,false,1,limit,true,0xF0000000);
            suggestions.setAllowHiding(false);
            field.setResponder(text -> {
                if (!focused) return;
                error="";
                suggestions.setAllowSuggestions(!recalling);
                suggestions.updateCommandInfo();
            });
        } else field.setFocused(true);
        focused=true;
        mod.inventoryChatFocused=true;
        sentHistory.reset();
        var abilities=mc.player.chatAbilities();
        suggestions.setRestrictions(abilities.canSendMessages() && mc.options.chatVisibility().get()==ChatVisiblity.FULL,
            abilities.canSendCommands());
        suggestions.setAllowSuggestions(false);
        suggestions.updateCommandInfo();
        error="";
    }
    void blur() {
        if (!focused) return;
        focused=false;
        mod.inventoryChatFocused=false;
        suggestions.setAllowSuggestions(false);
        field.setSuggestion(null);
        Ui.releaseInput(screen,field);
        openingKey=-1;
        error="";
    }
    private MouseButtonEvent widgetEvent(MouseButtonEvent e,boolean completions) {
        return new MouseButtonEvent(layout.widgetX(e.x()),layout.widgetY(e.y(),completions,screen.height),e.buttonInfo());
    }
    boolean clickSuggestion(MouseButtonEvent e) {
        return focused && enabled() && MacroInput.left(e) && history.has(e.x(),e.y())
            && suggestions.isVisible() && suggestions.mouseClicked(widgetEvent(e,true));
    }
    void click(MouseButtonEvent e) {
        if (!MacroInput.left(e)) return;
        if (send.has(e.x(),e.y())) {
            if (focused) submit();
        } else if (input.has(e.x(),e.y())) {
            focus();
            if (focused) {
                var click=widgetEvent(e,false);
                // The input padding also belongs to the field, including at the smallest scale.
                field.mouseClicked(new MouseButtonEvent(
                    Math.clamp(click.x(),field.getX(),field.getX()+field.getWidth()-1),
                    field.getY()+4,click.buttonInfo()),false);
            }
        }
    }
    void focusFromMouse() { focus(); }
    void drag(MouseButtonEvent e,double dx,double dy) {
        if (focused) field.mouseDragged(widgetEvent(e,false),dx/layout.zoom(),dy/layout.zoom());
    }
    void release(MouseButtonEvent e) {
        if (focused) field.mouseReleased(widgetEvent(e,false));
    }

    // True means that Minecraft must not also handle this key as an inventory action.
    boolean key(KeyEvent e) {
        if (escapeHeld && e.isEscape()) return true;
        if (!enabled()) { blur(); return false; }
        if (!focused) {
            if (!shortcutsAllowed()) return false;
            boolean tab=e.key()==InputConstants.KEY_TAB;
            if (!tab && !mc.options.keyChat.matches(e)) return false;
            focus();
            if (!tab) openingKey=e.key();
            return true;
        }
        if (e.key()==openingKey) return true;
        openingKey=-1;
        if (e.isEscape()) {
            escapeHeld=true;
            blur();
        } else if (suggestions.keyPressed(e)) {
            // Vanilla selects/cycles an open completion list before history navigation.
            return true;
        } else if (e.isCycleFocus()) {
            // The overlay deliberately does not own Screen.getFocused() (e.g. at an anvil).
            suggestions.showSuggestions(true);
        } else if (e.isUp() || e.isDown()) {
            String value=sentHistory.move(mc.gui.hud.getChat().getRecentChat(),field.getValue(),e.isUp()?1:-1);
            if (value!=null) {
                recalling=sentHistory.browsing();
                try { field.setValue(value); }
                finally { recalling=false; }
            }
        } else if (e.isConfirmation()) submit();
        else if (e.key()==InputConstants.KEY_PAGEUP || e.key()==InputConstants.KEY_PAGEDOWN) {
            int page=Math.max(1,rows-1);
            offset=Math.clamp(offset+(e.key()==InputConstants.KEY_PAGEUP?page:-page),0,10000);
        } else field.keyPressed(e);
        return true;
    }
    boolean keyReleased(KeyEvent e) {
        if (e.isEscape() && escapeHeld) { escapeHeld=false; return true; }
        if (e.key()==openingKey) openingKey=-1;
        return focused;
    }
    boolean character(CharacterEvent e) {
        if (!focused || !enabled()) return false;
        if (openingKey==-1) {
            error="";
            field.charTyped(e);
        }
        return true;
    }
    private void submit() {
        if (!focused || mc.gui.screen()!=screen || !Inventarmakros.visible(screen) || mc.player==null || !enabled()) return;
        String line=StringUtil.trimChatMessage(StringUtils.normalizeSpace(field.getValue().trim()));
        if (line.isBlank()) { blur(); return; }
        boolean command=line.startsWith("/");
        var abilities=mc.player.chatAbilities();
        if (!suggestions.hasAllowedInput()) {
            error=command?"Befehl gesperrt":"Chat gesperrt";
            return;
        }
        if (command? !abilities.canSendCommands() : !abilities.canSendMessages() ||
                mc.options.chatVisibility().get()!=ChatVisiblity.FULL) {
            error=command?"Befehle gesperrt":"Chat gesperrt";
            return;
        }
        if (command && line.length()==1) { error="Befehl fehlt"; return; }
        offset=0;
        blur();
        field.setValue("");
        mc.gui.hud.getChat().addRecentChat(line);
        if (command) mc.getConnection().sendCommand(line.substring(1));
        else mc.getConnection().sendChat(line);
    }

    boolean scroll(double x,double y,double dy) {
        if (!enabled() || !history.has(x,y)) return false;
        if (focused && suggestions.isVisible() && suggestions.mouseScrolled(Math.clamp(dy,-1.0,1.0))) return true;
        wheel+=dy;
        int steps=(int)wheel;
        wheel-=steps;
        offset=Math.clamp((long)offset+steps,0,10000);
        return true;
    }

    // Soften the vanilla chat palette in this view only. Keep custom RGB and all other styles.
    private static Style pastel(Style style) {
        if (style.getColor()==null) return style;
        int color=style.getColor().getValue();
        int rgb=switch (color) {
            case 0x55FF55,0x00AA00,0x55FFFF,0x00AAAA -> 0x91E4C9;
            case 0xFFAA00,0xFFFF55 -> 0xEFD092;
            case 0xFF5555,0xAA0000 -> 0xFFB598;
            case 0x5555FF,0x0000AA -> 0xA5CAF6;
            case 0xFF55FF,0xAA00AA -> 0xCCB8F6;
            case 0x555555,0xAAAAAA -> 0xABBAC2;
            case 0xFFFFFF -> 0xDEE5E8;
            default -> color;
        };
        return rgb==color?style:style.withColor(rgb);
    }

    private FormattedCharSequence tinted(FormattedCharSequence line) {
        return sink -> line.accept((index,style,cp) ->
            sink.accept(index,palette.computeIfAbsent(style,InventoryChat::pastel),cp));
    }

    private List<FormattedCharSequence> wrap(Font font,GuiMessage message) {
        int width=history.w()-16;
        var result=SharpText.wrap(font,tinted(sink ->
            StringDecomposer.iterateFormatted(message.content(),Style.EMPTY,sink)),width,layout.textScale());
        if (result!=null) return result;
        return font.split(message.content(),(int)(width/layout.textScale())).stream().map(this::tinted).toList();
    }

    // Keep the text cursor, selection, Tab completions and mouse coordinates in the same units.
    private void drawWidget(GuiGraphicsExtractor g,int mx,int my,float delta,boolean completions) {
        Box clip=completions?history:input;
        int x=layout.anchorX(),y=layout.anchorY(completions);
        int shift=completions?layout.suggestionShift(screen.height):0;
        int mouseX=(int)Math.floor(layout.widgetX(mx));
        int mouseY=(int)Math.floor(layout.widgetY(my,completions,screen.height));
        g.enableScissor(clip.x(),clip.y(),clip.x()+clip.w(),clip.y()+clip.h());
        var pose=g.pose();
        pose.pushMatrix();
        try {
            pose.translate(x,y).scale(layout.zoom()).translate(-x,-y-shift);
            if (completions) suggestions.extractRenderState(g,mouseX,mouseY);
            else field.extractRenderState(g,mouseX,mouseY,delta);
        } finally {
            pose.popMatrix();
            g.disableScissor();
        }
    }

    void draw(Ui ui,GuiGraphicsExtractor g,Font font,int mx,int my,float delta) {
        if (!enabled()) { if (focused) blur(); return; }
        int scale=mc.getWindow().getGuiScale();
        if (font!=wrappedFont || scale!=wrappedScale || cache.size()>100) {
            cache.clear();
            palette.clear();
            wrappedFont=font;
            wrappedScale=scale;
        }
        if (palette.size()>1024) palette.clear();
        ChatAccessor chat=(ChatAccessor)mc.gui.hud.getChat();
        boolean full=mc.options.chatVisibility().get()==ChatVisiblity.FULL;
        // Keep one window of wrapped lines, even when scrolling past the oldest message.
        Deque<FormattedCharSequence> lines=new ArrayDeque<>(rows);
        int seen=0;
        var visible=chat.inventarmakros$visible();
        String previous=null;
        for (GuiMessage msg:chat.inventarmakros$messages()) {
            if (!visible.test(msg) || (!full && msg.source()==GuiMessageSource.PLAYER)) continue;
            var prefs=mod.settings.suite;
            if(prefs.ads||prefs.afk||prefs.duplicates){
                String plain=msg.content().getString();
                if(prefs.hidden(plain)||prefs.duplicates&&plain.equals(previous))continue;
                previous=plain;
            }
            var wrapped=cache.computeIfAbsent(msg,m -> wrap(font,m));
            for (int i=wrapped.size()-1;i>=0 && seen<offset+rows;i--) {
                if (lines.size()==rows) lines.removeFirst();
                lines.addLast(wrapped.get(i));
                seen++;
            }
            if (seen==offset+rows) break;
        }
        offset=Math.max(0,seen-rows);
        Box panel=layout.panel();
        ui.rail(panel);
        int head=layout.heading();
        if (head>0) {
            ui.fill(panel.part(1,1,panel.w()-2,head-2),0x0FFFFFFF);
            ui.title(panel.part(7,0,43,head),Icon.BUBBLE,"Chat");
            if (panel.w()>=129) {
                ui.fit(panel.part(panel.w()-56,0,26,head),"Verlauf",MUTED,0.64f);
                ui.badge(panel.part(panel.w()-25,(head-11)/2,19,11),"↑ ↓",false);
            }
            ui.fill(panel.part(7,head-1,panel.w()-14,1),BORDER);
            ui.fill(panel.part(7,head-1,14,1),ACCENT);
        }
        if (!lines.isEmpty()) {
            var pose=g.pose();
            int y=input.y()-layout.lineHeight()-2;
            for (var line:lines) {
                var box=new Box(7,y,history.w()-16,layout.lineHeight());
                y-=layout.lineHeight();
                if (line instanceof RichLine rich && SharpText.chat(g,font,box,rich,layout.textScale())) continue;
                pose.pushMatrix();
                try {
                    pose.translate(box.x(),box.y()).scale(layout.textScale());
                    g.text(font,line,0,0,0xFFDEE5E8,false);
                } finally { pose.popMatrix(); }
            }
            if (offset>0) ui.fill(history.part(history.w()-3,2,1,history.h()-4),ACCENT);
        }
        ui.dialogInput(input,focused);
        if (focused) {
            drawWidget(g,mx,my,delta,false);
        } else if (!draft().isBlank()) {
            ui.fit(input.part(4,0,input.w()-8,input.h()),ui.clip(draft(),layout.fieldWidth()),MUTED,0.91f*layout.zoom());
        } else {
            boolean badge=shortcutsAllowed() && input.w()>=70;
            if (badge) ui.badge(input.part(input.w()-25,(input.h()-11)/2,20,11),"Tab",false);
            ui.fit(input.part(5,0,input.w()-(badge?32:10),input.h()),
                input.w()>=114*layout.zoom()?"Nachricht schreiben …":"Chat",MUTED,0.72f*layout.zoom());
        }
        ui.buttonBase(send);
        if (send.w()>=48) {
            ui.fit(send.part(6,0,send.w()-21,send.h()),"Senden",TEXT,BODY);
            ui.glyph(Icon.SEND,send.x()+send.w()-13,send.y()+(send.h()-8)/2,8);
        } else ui.glyph(Icon.SEND,send.x()+(send.w()-10)/2,send.y()+(send.h()-10)/2,10);
        if (!error.isBlank()) {
            Box note=history.part(0,history.h()-13,history.w(),13);
            ui.fill(note,INPUT);
            ui.center(note,error,RED);
        } else if (focused) {
            // Keep long usage hints and server-provided names out of the item slots.
            g.nextStratum();
            drawWidget(g,mx,my,delta,true);
        }
    }
}
