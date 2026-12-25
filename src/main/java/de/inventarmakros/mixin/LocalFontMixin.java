package de.inventarmakros.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphProvider;
import de.inventarmakros.MacroFonts;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TrueTypeGlyphProviderDefinition.class)
abstract class LocalFontMixin {
    @Shadow public abstract Identifier location();

    @WrapMethod(method="load")
    private GlyphProvider inventarmakros$localFont(ResourceManager manager, Operation<GlyphProvider> load) {
        if (!MacroFonts.owns(location())) return load.call(manager);
        return MacroFonts.load(location(), resources -> load.call(resources));
    }
}
