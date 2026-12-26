package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.inventarmakros.Inventarmakros;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
abstract class WeatherParticlesMixin {
    // Only rain impacts from the weather tick, including steam on hot blocks.
    // Keep the rest of the tick running so the sound settings still apply.
    @WrapWithCondition(method="tickWeatherEffects",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private boolean inventarmakros$showImpacts(ClientLevel level,ParticleOptions type,
            double x,double y,double z,double vx,double vy,double vz) {
        return Inventarmakros.weatherScale()>0f;
    }
}
