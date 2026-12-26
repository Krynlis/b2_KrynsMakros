package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import de.inventarmakros.McMmoHud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BossHealthOverlay.class)
abstract class McMmoBossBarMixin {
    // Re-evaluate for each event in the vanilla loop, including mixed boss fights.
    @WrapWithCondition(method="extractRenderState",at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/components/BossHealthOverlay;extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V"))
    private boolean inventarmakros$bar(BossHealthOverlay overlay,GuiGraphicsExtractor g,int x,int y,
            BossEvent event,@Share("skillBar") LocalBooleanRef styled) {
        styled.set(McMmoHud.drawBossBar(g,x,y,event));
        return !styled.get();
    }

    @WrapWithCondition(method="extractRenderState",at=@At(value="INVOKE",target=
        "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private boolean inventarmakros$title(GuiGraphicsExtractor g,Font font,Component name,int x,int y,int color,
            @Share("skillBar") LocalBooleanRef styled) {
        return !styled.get();
    }
}
