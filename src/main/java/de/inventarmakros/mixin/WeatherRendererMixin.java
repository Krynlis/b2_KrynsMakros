package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.Inventarmakros;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherRendererMixin {
    @Unique private float inventarmakros$inverseSize=1f;

    // Use vanilla's dry-weather path without changing the level or its lighting.
    @ModifyExpressionValue(method="extractRenderState",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float inventarmakros$visibleWeather(float intensity) {
        return Inventarmakros.weatherScale()==0f?0f:intensity;
    }

    @Inject(method="prepare",at=@At("HEAD"))
    private void inventarmakros$prepareSize(CallbackInfo ci) {
        float size=Inventarmakros.weatherScale();
        inventarmakros$inverseSize=size>0f?1f/size:1f;
    }

    // Vanilla draws camera-facing strips. Scale both X/Z half-width divisors
    // and both vertical texture frequencies, leaving the world Y bounds intact.
    @ModifyConstant(method="prepareInstances",
        constant={@Constant(floatValue=2f),@Constant(floatValue=0.25f)},require=4)
    private float inventarmakros$scalePrecipitation(float value) {
        return value*inventarmakros$inverseSize;
    }
}
