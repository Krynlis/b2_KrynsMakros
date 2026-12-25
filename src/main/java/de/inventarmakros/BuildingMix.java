package de.inventarmakros;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import static de.inventarmakros.Ui.*;

final class BuildingMix {
    private final Inventarmakros mod;
    private final MixSession session=new MixSession();
    private String message="",detail="";
    private long until,nextCheck;
    private boolean warning;

    BuildingMix(Inventarmakros mod) { this.mod=mod; }
    void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("inventarmakros","baumix"),(g,t) -> {
            Minecraft mc=Minecraft.getInstance();
            if (mc.gui.screen()==null && !mc.gui.hud.isHidden()) drawNotice(g);
        });
    }
    boolean active() { return session.active(); }
    void reset() { session.stop(); until=nextCheck=0; }

    static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }
    static String name(String id) {
        Identifier key=Identifier.tryParse(id);
        if (key==null || !BuiltInRegistries.ITEM.containsKey(key)) return id;
        return BuiltInRegistries.ITEM.getValue(key).getDefaultInstance().getHoverName().getString();
    }
    // Never draw named items, filled containers or other special stacks into the mix.
    static String material(ItemStack stack) {
        if (stack.isEmpty()) return "";
        return stack.getItem() instanceof BlockItem && stack.getComponentsPatch().isEmpty()
            ?id(stack.getItem()):"#protected";
    }
    static Map<String,Integer> inventory(Inventory inventory,int slot,boolean counts) {
        var stock=new LinkedHashMap<String,Integer>();
        for (int i=0;i<36;i++) {
            if (!MixSession.counted(i,slot)) continue;
            var stack=inventory.getItem(i);
            String key=material(stack);
            if (key.isEmpty() || key.equals("#protected")) continue;
            if (counts) stock.merge(key,stack.getCount(),Integer::sum);
            else stock.putIfAbsent(key,i);
        }
        return stock;
    }

    private void notice(String title,String description,boolean warn) {
        message=title;
        detail=description;
        warning=warn;
        until=Inventarmakros.now()+(warn?6500:2400);
    }
    int noticeBottom() { return Inventarmakros.now()<until?42:5; }
    void drawNotice(GuiGraphicsExtractor g) {
        if (Inventarmakros.now()>=until || !mod.active()) return;
        g.nextStratum();
        Ui ui=new Ui(g,mod.settings.face.select(Minecraft.getInstance().font),-1,-1,PANEL,mod.settings.theme);
        Box b=new Box(g.guiWidth()-176,5,171,34);
        ui.rounded(b,0xFA192128);
        ui.fill(b.part(0,4,2,26),warning?RED:ACCENT);
        ui.fit(b.part(8,3,155,13),message,warning?RED:ACCENT,0.87f);
        ui.fit(b.part(8,16,155,14),detail,TEXT,0.8f);
    }

    void mark(int index) {
        if (index<0 || index>8) return;
        if (index==mod.settings.mixSlot) return;
        var cfg=mod.settings.copy();
        cfg.mixSlot=index;
        if (mod.save(cfg)) {
            session.placed();
            notice("Hotbar-Slot "+(index+1)+" markiert",active()?"Baumix an":"Baumix aus",false);
        }
    }
    void changedRecipe(String message) {
        reset();
        String name=mod.settings.mixes.selected();
        notice(message,name.isEmpty()?"Baumix aus":name+" · Baumix aus",false);
    }
    private void stop(String why) {
        session.stop();
        notice("Baumix beendet",why,true);
    }
    void toggle() {
        if (active()) {
            session.stop();
            notice("Baumix aus","Mischung und Slot bleiben gespeichert.",false);
            return;
        }
        var p=Minecraft.getInstance().player;
        if (p==null || p.gameMode()!=GameType.SURVIVAL) { stop("Nur im Survival-Modus verfügbar."); return; }
        var cfg=mod.settings;
        var plan=new MixPlan(cfg.mixes.current());
        if (!plan.ready()) { stop("Rechtsklick auf Baumix, dann Blöcke wählen."); return; }
        if (cfg.mixSlot<0) { stop("Hotbar-Slot mit Mittelklick markieren."); return; }
        session.start(plan);
        // Validate even while the GUI is open, but do not move anything yet.
        check(p,-1);
        if (active()) notice("Baumix an",cfg.mixes.selected()+" · Slot "+(cfg.mixSlot+1),false);
    }

    void placed(BlockPlaceContext ctx) {
        if (!active() || ctx.getHand()!=InteractionHand.MAIN_HAND) return;
        var p=Minecraft.getInstance().player;
        if (p!=null && p==ctx.getPlayer() && p.getInventory().getSelectedSlot()==mod.settings.mixSlot)
            session.placed();
    }
    void tick(Minecraft mc,boolean beforeUse) {
        if (!active() || !mod.active()) return;
        var p=mc.player;
        if (p==null || mc.gameMode==null || p.gameMode()!=GameType.SURVIVAL || !p.isAlive()) {
            stop("Survival-Modus verlassen.");
            return;
        }
        if (mc.gui.screen()!=null || p.containerMenu!=p.inventoryMenu ||
            !p.inventoryMenu.getCarried().isEmpty() || p.isUsingItem()) return;
        int selected=p.getInventory().getSelectedSlot();
        long now=Inventarmakros.now();
        if (!beforeUse && now<nextCheck && !(selected==mod.settings.mixSlot && session.pending())) return;
        nextCheck=now+250;
        check(p,selected);
    }
    private void check(LocalPlayer p,int selected) {
        int slot=mod.settings.mixSlot;
        if (slot<0 || slot>8) { stop("Hotbar-Slot fehlt."); return; }
        var inv=p.getInventory();
        var step=session.next(slot,selected,material(inv.getItem(slot)),inventory(inv,slot,false),
            bound -> ThreadLocalRandom.current().nextLong(bound));
        if (step.missing()!=null) { stop(name(step.missing())+" fehlt."); return; }
        if (step.blocked()) { stop("Slot "+(slot+1)+" leeren oder Mixblock einlegen."); return; }
        if (step.source()<0) return;
        // SWAP is the normal number-key action. No pickup, cursor stack or synthetic placement.
        var menu=p.inventoryMenu;
        var mc=Minecraft.getInstance();
        if (mc.gameMode==null || mc.gui.screen()!=null || p.containerMenu!=menu || !menu.getCarried().isEmpty()
                || slot!=inv.getSelectedSlot() || !MixSession.sourceSlot(step.source())) {
            stop("Inventar hat sich geändert.");
            return;
        }
        int source=menu.findSlot(inv,step.source()).orElse(-1);
        if (source<0 || menu.getSlot(source).container!=inv || menu.getSlot(source).getContainerSlot()!=step.source()) {
            stop("Material nicht erreichbar.");
            return;
        }
        mc.gameMode.handleContainerInput(menu.containerId,source,slot,ContainerInput.SWAP,p);
    }
}
