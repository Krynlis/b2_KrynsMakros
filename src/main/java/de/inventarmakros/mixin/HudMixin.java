package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.Inventarmakros;
import de.inventarmakros.InventoryChat;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Inject(method="extractEffects",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$effects(GuiGraphicsExtractor g,DeltaTracker delta,CallbackInfo ci){
        if(de.inventarmakros.EffectPanel.world(g))ci.cancel();
    }

    // Change the HUD render decision for this frame only. Never write the player's F1 flag.
    @ModifyExpressionValue(method="extractRenderState",
        at=@At(value="FIELD",target="Lnet/minecraft/client/gui/Hud;isHidden:Z"))
    private boolean inventarmakros$hideInMenu(boolean hidden) {
        return hidden || Inventarmakros.hideHud();
    }

    @Inject(method="setOverlayMessage",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$actionBar(net.minecraft.network.chat.Component message,boolean animated,CallbackInfo ci) {
        if(Inventarmakros.actionBar(message))ci.cancel();
    }

    @Inject(method="displayScoreboardSidebar",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$sidebar(GuiGraphicsExtractor graphics,net.minecraft.world.scores.Objective objective,CallbackInfo ci) {
        if (Inventarmakros.hideSidebar(objective)) ci.cancel();
    }

    @Inject(method="extractChat", at=@At("HEAD"), cancellable=true)
    private void inventarmakros$singleChat(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (Inventarmakros.visible(Minecraft.getInstance().gui.screen()) || InventoryChat.drawRecent(graphics)) ci.cancel();
    }
}
