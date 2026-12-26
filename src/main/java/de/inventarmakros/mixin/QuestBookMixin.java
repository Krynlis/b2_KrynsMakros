package de.inventarmakros.mixin;

import de.inventarmakros.Inventarmakros;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class QuestBookMixin {
    // At this point vanilla already switched to the client thread and verified the book.
    @Inject(method="handleOpenBook",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"),cancellable=true)
    private void inventarmakros$journal(ClientboundOpenBookPacket packet,CallbackInfo ci){
        if(Inventarmakros.questBook(packet.hand()))ci.cancel();
    }
}
