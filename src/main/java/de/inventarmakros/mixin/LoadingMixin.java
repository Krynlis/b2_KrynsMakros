package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the logo, reload state and both fades. Fonts and mod textures may not be ready yet. */
@Mixin(LoadingOverlay.class)
abstract class LoadingMixin {
    @Shadow private float currentProgress;

    @ModifyExpressionValue(method="extractRenderState",at=@At(value="INVOKE",
        target="Ljava/util/function/IntSupplier;getAsInt()I"))
    private int inventarmakros$dark(int original){return 0xFF090B10;}

    @Inject(method="extractProgressBar",at=@At("HEAD"),cancellable=true)
    private void inventarmakros$progress(GuiGraphicsExtractor g,int left,int top,int right,int bottom,float alpha,CallbackInfo ci){
        int opacity=Math.round(255*Math.clamp(alpha,0f,1f))<<24;
        int y=(top+bottom)/2;
        int end=left+Math.round((right-left)*Math.clamp(currentProgress,0f,1f));
        g.fill(left,y-2,right,y+2,opacity|0x303641);
        if(end>left)g.fill(left,y-2,end,y+2,opacity|0xFFDE41);
        ci.cancel();
    }
}
