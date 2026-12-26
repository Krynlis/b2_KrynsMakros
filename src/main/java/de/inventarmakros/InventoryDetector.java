package de.inventarmakros;

import de.inventarmakros.mixin.MountAccessor;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.sdl.SDLMouse;
import static de.inventarmakros.InventoryKind.*;

final class InventoryDetector {
    // The opening context belongs to a single screen, including after a resize.
    private final Map<Screen,InventoryKind> known=new WeakHashMap<>();
    private String pending="";
    private long expires;
    private Cursor enderCursor;

    record Cursor(double x,double y,int width,int height) {
        boolean recentered(double currentX,double currentY,int w,int h) {
            return width==w && height==h && x>=0 && x<w && y>=0 && y<h
                && Math.abs(currentX-w/2.0)<=1 && Math.abs(currentY-h/2.0)<=1
                && (Math.abs(currentX-x)>1 || Math.abs(currentY-y)>1);
        }
    }

    // Sample when the old panel leaves, so mouse movement during server latency is preserved.
    void leavingPanel(Minecraft mc) {
        if (!pending.equals("/ec") || Inventarmakros.now()>expires || !mc.isWindowActive()
                || mc.mouseHandler.isMouseGrabbed()) return;
        var window=mc.getWindow();
        enderCursor=new Cursor(mc.mouseHandler.xpos(),mc.mouseHandler.ypos(),
            window.getScreenWidth(),window.getScreenHeight());
    }

    void restoreEnderCursor(Minecraft mc,Screen screen) {
        Cursor saved=enderCursor;
        enderCursor=null;
        if (saved==null || !(screen instanceof ContainerScreen) || mc.gui.screen()!=screen
                || !pending.equals("/ec") || Inventarmakros.now()>expires
                || !mc.isWindowActive() || mc.mouseHandler.isMouseGrabbed()) return;
        var window=mc.getWindow();
        // A close followed by an open centers the cursor. A direct screen switch leaves it alone.
        if (saved.recentered(mc.mouseHandler.xpos(),mc.mouseHandler.ypos(),
                window.getScreenWidth(),window.getScreenHeight())) {
            SDLMouse.SDL_WarpMouseInWindow(window.handle(),(float)saved.x,(float)saved.y);
            mc.mouseHandler.resyncMousePosition();
        }
    }

    void register(Inventarmakros mod) {
        UseBlockCallback.EVENT.register((player,level,hand,hit) -> {
            if (level.isClientSide() && player==Minecraft.getInstance().player && mod.active()) {
                var block=level.getBlockState(hit.getBlockPos()).getBlock();
                remember(BuiltInRegistries.BLOCK.getKey(block).getPath());
                mod.suite.target(Minecraft.getInstance(),hit,pending);
            }
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player,level,hand,entity,hit) -> {
            if (level.isClientSide() && player==Minecraft.getInstance().player && mod.active())
                remember(EntityType.getKey(entity.getType()).getPath());
            return InteractionResult.PASS;
        });
    }

    void remember(String target) {
        enderCursor=null;
        pending=target;
        expires=Inventarmakros.now()+2500;
    }

    void command(String command) {
        remember(switch (command.toLowerCase(Locale.ROOT)) {
            case "pv" -> "/pv";
            case "ec" -> "/ec";
            case "quests tagebuch" -> "/quests";
            default -> "";
        });
    }

    void clear() {
        enderCursor=null;
        pending="";
        known.clear();
    }

    InventoryKind kind(Screen screen) {
        InventoryKind cached=known.get(screen);
        if (cached!=null) return cached;
        String target=Inventarmakros.now()<=expires?pending:"";
        pending="";
        InventoryKind kind=identify(screen,target);
        known.put(screen,kind);
        return kind;
    }

    private static String key(Screen screen) {
        var title=screen.getTitle();
        return title!=null && title.getContents() instanceof TranslatableContents text?text.getKey():"";
    }

    private static InventoryKind identify(Screen screen,String target) {
        return switch (screen) {
            case InventoryScreen s -> PLAYER;
            case CreativeModeInventoryScreen s -> CREATIVE;
            case ContainerScreen s -> storage(s.getMenu().getRowCount(),target,key(s));
            case ShulkerBoxScreen s -> SHULKER;
            case CraftingScreen s -> CRAFTING;
            case FurnaceScreen s -> FURNACE;
            case BlastFurnaceScreen s -> BLAST;
            case SmokerScreen s -> SMOKER;
            case CrafterScreen s -> CRAFTER;
            case SmithingScreen s -> SMITH;
            case StonecutterScreen s -> STONE;
            case AnvilScreen s -> ANVIL;
            case GrindstoneScreen s -> GRIND;
            case EnchantmentScreen s -> ENCHANT;
            case BrewingStandScreen s -> BREW;
            case LoomScreen s -> LOOM;
            case CartographyTableScreen s -> MAP;
            case BeaconScreen s -> BEACON;
            case LecternScreen s -> LECTERN;
            case HopperScreen s -> target.equals("hopper_minecart") ||
                key(s).equals("entity.minecraft.hopper_minecart") ? HOPPER_CART : HOPPER;
            case DispenserScreen s -> target.equals("dropper") ||
                key(s).equals("container.dropper") ? DROPPER : DISPENSER;
            case MerchantScreen s -> target.equals("wandering_trader") ||
                key(s).equals("entity.minecraft.wandering_trader") ? TRADER : MERCHANT;
            case AbstractMountInventoryScreen<?> s -> {
                var entity=((MountAccessor)s).inventarmakros$mount();
                yield mount(EntityType.getKey(entity.getType()).getPath());
            }
            default -> OTHER;
        };
    }
}
