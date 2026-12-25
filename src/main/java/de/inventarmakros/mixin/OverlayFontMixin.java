package de.inventarmakros.mixin;

import de.inventarmakros.MacroFonts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class OverlayFontMixin {
    // Keep EditBox and CommandSuggestions in charge of all editing and interaction.
    @Inject(method="text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at=@At("HEAD"),cancellable=true)
    private void inventarmakros$widgetText(Font font,FormattedCharSequence text,int x,int y,int color,
                                           boolean shadow,CallbackInfo ci) {
        if (font instanceof MacroFonts.OverlayFont own &&
            own.drawField((GuiGraphicsExtractor)(Object)this,text,x,y,color)) ci.cancel();
    }
}
