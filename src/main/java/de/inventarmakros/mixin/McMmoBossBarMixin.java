package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.inventarmakros.McMmoHud;
import java.util.Collection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BossHealthOverlay.class)
abstract class McMmoBossBarMixin {
    // Change only the render loop's view. The actual events, music and fog remain intact.
    @ModifyExpressionValue(method="extractRenderState",at=@At(value="INVOKE",
        target="Ljava/util/Map;values()Ljava/util/Collection;"))
    private Collection<LerpingBossEvent> inventarmakros$skillBars(Collection<LerpingBossEvent> events,
            GuiGraphicsExtractor g) {
        return McMmoHud.drawBossBars(g,events);
    }
}
