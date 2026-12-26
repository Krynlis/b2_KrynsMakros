package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.inventarmakros.PhoenixTab;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
abstract class PhoenixTabMixin {
    @Unique private int inventarmakros$gap;

    // Reserve a gutter per column only when the whole table still fits.
    @WrapOperation(method="extractRenderState",at=@At(value="INVOKE",target="Ljava/lang/Math;min(II)I"))
    private int inventarmakros$width(int wanted,int available,Operation<Integer> original,@Local(index=12) int columns){
        inventarmakros$gap=PhoenixTab.enabled()&&wanted+10*columns<=available?10:0;
        return original.call(wanted+inventarmakros$gap*columns,available);
    }

    // Minecraft 26.3: move the row content only after vanilla drew its background.
    @ModifyVariable(method="extractRenderState",index=25,at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/PlayerInfo;getProfile()Lcom/mojang/authlib/GameProfile;",ordinal=1))
    private int inventarmakros$content(int x){return x+inventarmakros$gap;}

    @ModifyArg(method="extractRenderState",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractPingIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIILnet/minecraft/client/multiplayer/PlayerInfo;)V"),index=2)
    private int inventarmakros$ping(int x){return x-inventarmakros$gap;}

    @Inject(method="extractPingIcon",at=@At("HEAD"))
    private void inventarmakros$badge(GuiGraphicsExtractor g,int width,int x,int y,PlayerInfo player,CallbackInfo ci){
        if(inventarmakros$gap!=0)PhoenixTab.draw(g,x,y,player);
    }
}
