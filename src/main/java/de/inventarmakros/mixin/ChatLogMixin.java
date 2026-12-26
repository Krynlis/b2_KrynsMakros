package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.ChatDelivery;
import de.inventarmakros.Inventarmakros;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatLogMixin {
    @ModifyExpressionValue(method={"addMessageToQueue","addMessageToDisplayQueue"},
        at=@At(value="CONSTANT",args="intValue=100"),require=0)
    private int inventarmakros$moreChat(int limit){
        return ChatDelivery.active()?Math.max(limit,1024):limit;
    }

    @Inject(method="clearMessages",at=@At("HEAD"))
    private void inventarmakros$beforeReset(boolean clearHistory,CallbackInfo ci){
        if(clearHistory)Inventarmakros.closeChatArchive();
    }
}
