package de.inventarmakros.mixin;

import de.inventarmakros.Inventarmakros;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class UseItemMixin {
    // Also cover a scroll and right-click arriving in the same client tick.
    @Inject(method="startUseItem",at=@At("HEAD"))
    private void inventarmakros$beforeUse(CallbackInfo ci) {
        Inventarmakros.beforeUse();
    }
}
