package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.ChatTimestamp;
import java.time.LocalTime;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiMessage.class)
abstract class ChatTimestampMixin implements ChatTimestamp {
    @Unique private LocalTime inventarmakros$time;

    @Inject(method="<init>",at=@At("RETURN"))
    private void inventarmakros$recordTime(CallbackInfo ci) {
        inventarmakros$time=ChatTimestamp.capture();
    }

    @Override public LocalTime inventarmakros$receivedAt() { return inventarmakros$time; }
    @Override public void inventarmakros$restore(LocalTime time) { inventarmakros$time=time; }

    // Only decorate the vanilla line wrapping input. Keep logs, signatures and filters intact.
    @ModifyExpressionValue(method="splitLines",at=@At(value="FIELD",target=
        "Lnet/minecraft/client/multiplayer/chat/GuiMessage;content:Lnet/minecraft/network/chat/Component;"))
    private Component inventarmakros$timestamp(Component content) {
        return inventarmakros$display(content,ChatTimestamp.enabled());
    }
}
