package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.Inventarmakros;
import de.inventarmakros.WeatherTextures;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherRendererMixin {
    @Unique private final WeatherTextures inventarmakros$weather=new WeatherTextures();

    // Use vanilla's dry-weather path without changing the level or its lighting.
    @ModifyExpressionValue(method="extractRenderState",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float inventarmakros$visibleWeather(float intensity) {
        return Inventarmakros.weatherScale()==0f?0f:intensity;
    }

    // Keep vanilla's full strip width, UVs and animation for both types of weather.
    @ModifyExpressionValue(method="prepare",require=2,at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/texture/TextureManager;getTexture(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/AbstractTexture;"))
    private AbstractTexture inventarmakros$weatherTexture(AbstractTexture original) {
        return inventarmakros$weather.forSize(original,Inventarmakros.weatherScale());
    }

    @Inject(method="close",at=@At("HEAD"))
    private void inventarmakros$closeWeather(CallbackInfo ci) {
        inventarmakros$weather.close();
    }
}
