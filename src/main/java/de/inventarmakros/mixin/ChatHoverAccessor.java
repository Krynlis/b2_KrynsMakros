package de.inventarmakros.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiGraphicsExtractor.class)
public interface ChatHoverAccessor {
    @Invoker("componentHoverEffect") void inventarmakros$hover(Font font,Style style,int x,int y);
}
