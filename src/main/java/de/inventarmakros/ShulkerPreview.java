package de.inventarmakros;

import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** The tooltip is part of the normal layout, so Minecraft handles edges and other tooltip lines. */
public final class ShulkerPreview implements TooltipComponent,ClientTooltipComponent {
    private final NonNullList<ItemStack> slots=NonNullList.withSize(27,ItemStack.EMPTY);
    private final int used,total;

    static void register(){
        ClientTooltipComponentCallback.EVENT.register(component->component instanceof ShulkerPreview image?image:null);
    }
    public static boolean eligible(ItemStack stack){
        if(!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof ShulkerBoxBlock))return false;
        var mod=Inventarmakros.instance;
        if(mod==null||!mod.active())return false;
        var display=stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY,TooltipDisplay.DEFAULT);
        return !display.hideTooltip() && display.shows(DataComponents.CONTAINER) && !stack.has(DataComponents.CONTAINER_LOOT);
    }
    public static Optional<TooltipComponent> image(ItemStack stack){
        return Optional.of(new ShulkerPreview(stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY)));
    }
    private ShulkerPreview(ItemContainerContents contents){
        contents.copyInto(slots);
        int occupied=0,sum=0;
        for(var item:slots)if(!item.isEmpty()){occupied++;sum+=item.getCount();}
        used=occupied;total=sum;
    }
    static String summary(int used,int total){
        return total+(total==1?" Item":" Items")+"  ·  "+used+"/27 Plätze";
    }
    @Override public int getHeight(Font font){return 69;}
    @Override public int getWidth(Font font){return 162;}
    @Override public void extractImage(Font font,int x,int y,int width,int height,GuiGraphicsExtractor g){
        var theme=Inventarmakros.instance.settings.theme;
        g.fill(x,y,x+162,y+1,theme.icon(false));
        for(int i=0;i<27;i++){
            int left=x+i%9*18,top=y+3+i/9*18;
            g.fill(left,top,left+17,top+17,0xF0000000|theme.button);
            var stack=slots.get(i);
            if(stack.isEmpty())continue;
            g.item(stack,left+1,top+1);
            g.itemDecorations(font,stack,left+1,top+1);
        }
        g.text(font,summary(used,total),x,y+59,Ui.MUTED,false);
    }
}
