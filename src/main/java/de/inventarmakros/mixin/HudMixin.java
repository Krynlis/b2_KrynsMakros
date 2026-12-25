package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.Inventarmakros;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
abstract class HudMixin {
    // Change the HUD render decision for this frame only. Never write the player's F1 flag.
    @ModifyExpressionValue(method="extractRenderState",
        at=@At(value="FIELD",target="Lnet/minecraft/client/gui/Hud;isHidden:Z"))
    private boolean inventarmakros$hideInMenu(boolean hidden) {
        return hidden || Inventarmakros.hideHud();
    }
}
