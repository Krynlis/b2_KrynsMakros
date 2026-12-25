package de.inventarmakros.mixin;

import de.inventarmakros.Inventarmakros;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class PlacementMixin {
    @Inject(method="place",at=@At("RETURN"))
    private void inventarmakros$placed(BlockPlaceContext ctx,CallbackInfoReturnable<InteractionResult> result) {
        if (ctx.getLevel().isClientSide() && result.getReturnValue().consumesAction())
            Inventarmakros.placed(ctx);
    }
}
