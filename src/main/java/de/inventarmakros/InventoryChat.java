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
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.apache.commons.lang3.StringUtils;
import static de.inventarmakros.Ui.*;

/** A screen-local view of Minecraft's chat. No second message history or saved drafts. */
final class InventoryChat {
    private static final float SCALE=0.85f;
    private static final int LINE_HEIGHT=10, INPUT_HEIGHT=15;
    static final int MIN_HEIGHT=INPUT_HEIGHT+4*LINE_HEIGHT+2;
    private final Minecraft mc=Minecraft.getInstance();
    private final Inventarmakros mod;
    private final Screen screen;
    private final Box history,input,send;
    private final int rows;
    private final Map<GuiMessage,List<FormattedCharSequence>> cache=new IdentityHashMap<>();
    private Font wrappedFont;
    private EditBox field;
    private CommandSuggestions suggestions;
    private final ChatHistory sentHistory=new ChatHistory();
    private boolean recalling;
    private boolean focused,escapeHeld;
    private int openingKey=-1,offset;
    private double wheel;
    private String error="";

    InventoryChat(Inventarmakros mod,Screen screen,int top) {
        this.mod=mod;
        this.screen=screen;
        int w=Inventarmakros.layout(screen).chatWidth();
        // Vanilla's bottom-anchored completion menu ends 15 pixels above the screen edge.
        int y=screen.height-INPUT_HEIGHT;
        input=new Box(0,y,w-41,INPUT_HEIGHT);
        send=new Box(w-40,y,40,INPUT_HEIGHT);
        rows=Math.clamp((y-top-2)/LINE_HEIGHT,1,16);
        history=new Box(0,y-rows*LINE_HEIGHT-2,w,rows*LINE_HEIGHT+1);
    }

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
            field.setMaxLength(256);
            int limit=Math.clamp(history.h()/12,1,10);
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
    boolean clickSuggestion(MouseButtonEvent e) {
        return focused && enabled() && MacroInput.left(e) && history.has(e.x(),e.y())
            && suggestions.isVisible() && suggestions.mouseClicked(e);
    }
    void click(MouseButtonEvent e) {
        if (!MacroInput.left(e)) return;
        if (send.has(e.x(),e.y())) {
            if (focused) submit();
        } else if (input.has(e.x(),e.y())) {
            focus();
            if (focused) field.mouseClicked(e,false);
        }
    }
    void focusFromMouse() { focus(); }
    void drag(MouseButtonEvent e,double dx,double dy) {
        if (focused) field.mouseDragged(e,dx,dy);
    }
    void release(MouseButtonEvent e) {
        if (focused) field.mouseReleased(e);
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

    void draw(Ui ui,GuiGraphicsExtractor g,Font font,int mx,int my,float delta) {
        if (!enabled()) { if (focused) blur(); return; }
        if (font!=wrappedFont || cache.size()>100) { cache.clear(); wrappedFont=font; }
        ChatAccessor chat=(ChatAccessor)mc.gui.hud.getChat();
        boolean full=mc.options.chatVisibility().get()==ChatVisiblity.FULL;
        // Keep one window of wrapped lines, even when scrolling past the oldest message.
        Deque<FormattedCharSequence> lines=new ArrayDeque<>(rows);
        int seen=0;
        var visible=chat.inventarmakros$visible();
        for (GuiMessage msg:chat.inventarmakros$messages()) {
            if (!visible.test(msg) || (!full && msg.source()==GuiMessageSource.PLAYER)) continue;
            var wrapped=cache.computeIfAbsent(msg,m -> font.split(m.content(),(int)((history.w()-11)/SCALE)));
            for (int i=wrapped.size()-1;i>=0 && seen<offset+rows;i--) {
                if (lines.size()==rows) lines.removeFirst();
                lines.addLast(wrapped.get(i));
                seen++;
            }
            if (seen==offset+rows) break;
        }
        offset=Math.max(0,seen-rows);
        if (!lines.isEmpty()) {
            int height=LINE_HEIGHT*lines.size()+1;
            ui.panel(history.part(0,history.h()-height,history.w(),height));
            var pose=g.pose();
            int y=input.y()-10;
            for (var line:lines) {
                pose.pushMatrix();
                try {
                    pose.translate(4,y).scale(SCALE);
                    g.text(font,line,0,0,TEXT,false);
                    y-=LINE_HEIGHT;
                } finally { pose.popMatrix(); }
            }
            if (offset>0) ui.fill(history.part(history.w()-3,2,1,history.h()-4),ACCENT);
        }
        if (focused || ui.over(input)) ui.fill(input,focused?INPUT:HOVER);
        else ui.panel(input);
        if (focused) {
            ui.fill(input.part(0,input.h()-1,input.w(),1),ACCENT);
            field.extractRenderState(g,mx,my,delta);
        } else if (field!=null && !field.getValue().isBlank()) {
            ui.text(field.getValue(),4,input.y()+4,input.w()-8,MUTED);
        } else {
            ui.small(shortcutsAllowed() && input.w()>=74?"Chat öffnen · Tab":"Chat",4,input.y()+5,input.w()-8,MUTED);
        }
        boolean ready=focused && !field.getValue().isBlank();
        ui.button(send,"Senden",ready?ACCENT:MUTED);
        if (!error.isBlank()) {
            Box note=history.part(0,history.h()-13,history.w(),13);
            ui.fill(note,INPUT);
            ui.center(note,error,RED);
        } else if (focused) {
            // Keep long usage hints and server-provided names out of the item slots.
            g.nextStratum();
            g.enableScissor(history.x(),history.y(),history.w(),input.y());
            try { suggestions.extractRenderState(g,mx,my); }
            finally { g.disableScissor(); }
        }
    }
}
