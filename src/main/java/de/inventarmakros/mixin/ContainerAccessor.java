package de.inventarmakros.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerAccessor {
    @Accessor("imageWidth") int inventarmakros$imageWidth();
    @Accessor("leftPos") int inventarmakros$leftPos();
    @Accessor("topPos") int inventarmakros$topPos();
    @Accessor("hoveredSlot") Slot inventarmakros$hoveredSlot();
}
