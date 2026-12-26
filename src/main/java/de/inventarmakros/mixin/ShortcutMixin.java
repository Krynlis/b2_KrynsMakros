package de.inventarmakros.mixin;

import de.inventarmakros.Inventarmakros;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class ShortcutMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$shortcut(long window,int action,KeyEvent key,CallbackInfo ci){
        if(action==1 && key.hasAltDown() && !key.hasControlDown() && !key.hasShiftDown()
                && Inventarmakros.shortcut(key.key()))ci.cancel();
    }
}
