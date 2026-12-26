package de.inventarmakros.mixin;

import de.inventarmakros.ShulkerPreview;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=ItemStack.class,priority=900)
abstract class ShulkerMixin {
    @Inject(method="getTooltipImage",at=@At("RETURN"),cancellable=true)
    private void inventarmakros$grid(CallbackInfoReturnable<Optional<TooltipComponent>> ci){
        ItemStack stack=(ItemStack)(Object)this;
        if(ci.getReturnValue().isEmpty() && ShulkerPreview.eligible(stack))ci.setReturnValue(ShulkerPreview.image(stack));
    }

    @Inject(method="addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
        at=@At("HEAD"),cancellable=true)
    private void inventarmakros$replaceList(DataComponentType<?> type,Item.TooltipContext context,TooltipDisplay display,
            Consumer<Component> lines,TooltipFlag flags,CallbackInfo ci){
        if(type==DataComponents.CONTAINER && ShulkerPreview.eligible((ItemStack)(Object)this))ci.cancel();
    }
}
