package de.inventarmakros.mixin;

import de.inventarmakros.Inventarmakros;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** The macro panel draws timed effects in its own space. */
@Mixin(EffectsInInventory.class)
abstract class EffectsMixin {
    @Redirect(method={"canSeeEffects","extractRenderState"}, at=@At(value="FIELD",
        target="Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;width:I"))
    private int inventarmakros$availableWidth(AbstractContainerScreen<?> screen) {
        return Inventarmakros.visible(screen) ? 0 : screen.width;
    }
}
