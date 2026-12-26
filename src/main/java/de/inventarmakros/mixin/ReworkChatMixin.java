package de.inventarmakros.mixin;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import de.inventarmakros.InventoryChat;
import de.inventarmakros.ChatSearch;
import de.inventarmakros.ChatDelivery;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChatScreen.class)
abstract class ReworkChatMixin extends Screen {
    @Shadow protected EditBox input;
    @Shadow protected String initial;
    @Shadow private CommandSuggestions commandSuggestions;
    @Shadow private boolean insertionClickMode(){throw new AssertionError();}
    @Shadow private boolean handleComponentClicked(Style style,boolean insert){throw new AssertionError();}
    @Unique private InventoryChat inventarmakros$view;
    @Unique private ChatSearch inventarmakros$search;

    @ModifyArg(method="init",index=0,at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/components/EditBox;setMaxLength(I)V"))
    private int inventarmakros$inputLimit(int vanilla){
        return ChatDelivery.active()?Math.max(vanilla,ChatDelivery.INPUT_LIMIT):vanilla;
    }

    @Inject(method="handleChatInput",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$sendParts(String text,boolean remember,CallbackInfo ci){
        if(ChatDelivery.submit(text,remember))ci.cancel();
    }

    protected ReworkChatMixin(Component title){super(title);}

    @ModifyArg(method="init",index=1,at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/screens/ChatScreen$1;<init>(Lnet/minecraft/client/gui/screens/ChatScreen;Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/network/chat/Component;)V"))
    private Font inventarmakros$inputFont(Font font){return InventoryChat.chatFont(this,font);}

    @ModifyArg(method="init",index=3,at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/components/CommandSuggestions;<init>(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/components/EditBox;Lnet/minecraft/client/gui/Font;ZZIIZI)V"))
    private Font inventarmakros$suggestionFont(Font font){return InventoryChat.chatFont(this,font);}

    @Inject(method="init",at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/components/CommandSuggestions;updateCommandInfo()V"))
    private void inventarmakros$bind(CallbackInfo ci){
        inventarmakros$search=null;
        inventarmakros$view=InventoryChat.bind(this,input,commandSuggestions);
    }

    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$drawChat(GuiGraphicsExtractor g,int x,int y,float delta,CallbackInfo ci){
        if(inventarmakros$search!=null){
            inventarmakros$search.draw(g,x,y,delta);
            ci.cancel();return;
        }
        var view=inventarmakros$view;
        if(view==null)return;
        view.drawWorld(g,x,y,delta);
        var style=view.styleAt(x,y);
        if(style!=null){
            if(style.getHoverEvent()!=null)((ChatHoverAccessor)g).inventarmakros$hover(font,style,x,y);
            if(style.getClickEvent()!=null)g.requestCursor(CursorTypes.POINTING_HAND);
        }
        ci.cancel();
    }

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$click(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){
        if(inventarmakros$search!=null){
            if(inventarmakros$search.click(event))inventarmakros$search=null;
            ci.setReturnValue(true);return;
        }
        var view=inventarmakros$view;
        if(view==null)return;
        boolean handled=view.worldClick(event,twice);
        if(!handled && event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT){
            var style=view.styleAt(event.x(),event.y());
            if(style!=null && handleComponentClicked(style,insertionClickMode())){
                initial=input.getValue();
                handled=true;
            }
        }
        ci.setReturnValue(handled);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(inventarmakros$search!=null)return true;
        if(inventarmakros$view!=null)return inventarmakros$view.worldDrag(event,dx,dy);
        return super.mouseDragged(event,dx,dy);
    }

    @Inject(method="mouseScrolled",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$scroll(double x,double y,double dx,double dy,CallbackInfoReturnable<Boolean> ci){
        if(inventarmakros$search!=null){inventarmakros$search.scroll(dy);ci.setReturnValue(true);return;}
        if(inventarmakros$view==null)return;
        inventarmakros$view.worldScroll(dy);
        ci.setReturnValue(true);
    }

    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$page(KeyEvent key,CallbackInfoReturnable<Boolean> ci){
        if(inventarmakros$search!=null){
            if(inventarmakros$search.key(key))inventarmakros$search=null;
            ci.setReturnValue(true);return;
        }
        if(ChatSearch.shortcut(key)){
            inventarmakros$search=new ChatSearch(this,input);
            ci.setReturnValue(true);return;
        }
        if(key.isConfirmation() && ChatDelivery.active() && ChatDelivery.longCommand(input.getValue())){
            minecraft.gui.hud.getChat().addClientSystemMessage(Component.literal("Befehl zu lang · maximal 256 Zeichen"));
            ci.setReturnValue(true);return;
        }
        if(inventarmakros$view!=null && inventarmakros$view.page(key))ci.setReturnValue(true);
    }

    @Override public boolean charTyped(CharacterEvent e){
        if(inventarmakros$search==null)return super.charTyped(e);
        inventarmakros$search.character(e);
        return true;
    }

    @Inject(method="removed",at=@At("HEAD"))
    private void inventarmakros$leaveSearch(CallbackInfo ci){
        if(inventarmakros$search!=null){inventarmakros$search.dispose();inventarmakros$search=null;}
    }
}
