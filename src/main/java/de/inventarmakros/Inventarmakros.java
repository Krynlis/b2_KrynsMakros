package de.inventarmakros;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import de.inventarmakros.mixin.ContainerAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

public final class Inventarmakros implements ClientModInitializer {
    static OverlayLayout layout(Screen screen) {
        int width=screen instanceof ContainerAccessor container
            ? container.inventarmakros$imageWidth() : 176;
        return OverlayLayout.of(screen.width,width);
    }

    public static int rightWidth(Screen screen) { return layout(screen).rightWidth(); }
    static final Logger LOG=LoggerFactory.getLogger("Inventarmakros");
    static Inventarmakros instance;
    // The render thread only needs the size set for this BlocksTal session.
    private static volatile float weatherScale=1f;
    public static float weatherScale() { return weatherScale; }
    Settings settings;
    final InventoryDetector inventories=new InventoryDetector();
    final BuildingMix mix=new BuildingMix(this);
    final WarpReader warps = new WarpReader();
    private HomeReader homes = new HomeReader();
    private Path file;
    private ClientPacketListener connection;
    private CompletableFuture<List<Integer>> radiusLookup;
    private long nextHomeCheck, lastLookup=-10000, lookupId;
    private boolean readOnly, deletingLast;
    boolean inventoryChatFocused;
    InventoryChat recentChat;
    final ChatDelivery delivery=new ChatDelivery();
    private final ChatArchive archive=new ChatArchive();
    public static void closeChatArchive(){if(instance!=null)instance.archive.close();}
    final ServerToggles toggles=new ServerToggles();
    final FlightBalance flightBalance=new FlightBalance();
    private final QuietReplies replies=new QuietReplies();
    private boolean macroSending;
    final Suite suite=new Suite(this);
    final UpdateHint updates=new UpdateHint(this);
    final McMmoHud mmo=new McMmoHud(this);
    private String notification="";
    private long expires;
    static long now() { return System.nanoTime()/1_000_000L; }

    @Override public void onInitializeClient() {
        instance=this;
        ShulkerPreview.register();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->archive.close());
        updates.register();
        mix.register();
        mmo.register();
        inventories.register(this);
        FontCache.start();
        // The game profile is available after Minecraft has initialized.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            clearSession();
            if (handler.getServerData()!=null && Rules.server(handler.getServerData().ip)) {
                config();
                connection=handler;
                if(settings.enabled)archive.join(file,FabricLoader.getInstance().isModLoaded("qualityessentials"));
                weatherScale=settings.weatherScale();
                PhoenixTab.sync(this);
                mmo.data.configure(settings,now());
                suite.join();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client) -> clearSession());
        ClientSendMessageEvents.COMMAND.register(this::outgoing);
        // A cancelled message never reaches GAME. Parse once, before either chat stores it.
        ClientReceiveMessageEvents.ALLOW_GAME.register((message,overlay) ->
            overlay || !active() || !incoming(message));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ScreenEvents.AFTER_INIT.register((client,screen,width,height) -> {
            if (!active()) return;
            inventories.restoreEnderCursor(client,screen);
            suite.open(screen);
            // Items also work in containers where the macro rail is hidden. Draw dialogs last.
            if (screen instanceof ContainerAccessor inventory) {
                ScreenEvents.afterExtract(screen).register((s,g,x,y,t) -> {
                    if (active()) Ui.itemCursor(g,inventory.inventarmakros$hoveredSlot());
                });
            }
            if (selected(screen)) {
                inventoryChatFocused=false;
                new Panel(this,screen).attach();
                if (settings.autoHomes && nextHomeCheck==0 && now()-lastLookup>4500) nextHomeCheck=now();
            }
        });
    }

    Settings config() {
        if (settings!=null) return settings;
        file=FabricLoader.getInstance().getConfigDir().resolve("inventarmakros")
            .resolve(Minecraft.getInstance().getUser().getProfileId()+".json");
        try {
            settings=Settings.load(file);
        } catch (Exception ex) {
            LOG.error("Konfiguration konnte nicht gelesen werden. Original bleibt erhalten.",ex);
            settings=new Settings();
            readOnly=true;
        }
        return settings;
    }

    boolean save(Settings changed) {
        try {
            if (readOnly) throw new java.io.IOException("Konfiguration konnte nicht geladen werden.");
            changed.save(file);
            boolean refreshChat=settings!=null && (changed.chatTimestamps!=settings.chatTimestamps
                || changed.enabled!=settings.enabled);
            if(connection!=null && settings!=null && changed.enabled!=settings.enabled){
                if(changed.enabled)archive.join(file,FabricLoader.getInstance().isModLoaded("qualityessentials"));
                else {archive.close();delivery.clear();EffectPanel.reset();}
            }
            settings=changed;
            if(refreshChat && Minecraft.getInstance().level!=null)
                Minecraft.getInstance().gui.hud.getChat().rescaleChat();
            weatherScale=connection==null?1f:changed.weatherScale();
            PhoenixTab.sync(this);
            if(!changed.joinSync)suite.sync.reset();
            if (!changed.enabled) { clearRequests(); mix.reset(); }
            else if (active()) mmo.data.configure(changed,now());
            return true;
        } catch (Exception ex) {
            LOG.error("Einstellungen konnten nicht gespeichert werden",ex);
            notifyUser("Speichern fehlgeschlagen. Prüfe die Konfigurationsdatei.");
            return false;
        }
    }

    private void clearRequests() {
        suite.reset();
        inventories.clear();
        replies.reset();
        toggles.reset();
        flightBalance.reset();
        mmo.reset();
        radiusLookup=null;
        warps.reset();
        homes=new HomeReader();
        nextHomeCheck=0;
        deletingLast=false;
        lastLookup=-10000;
        lookupId++;
    }

    private void clearSession() {
        archive.close();
        delivery.clear();
        EffectPanel.reset();
        weatherScale=1f;
        clearRequests();
        recentChat=null;
        SharpText.clear();
        mix.reset();
        inventoryChatFocused=false;
        PhoenixTab.reset();
        connection=null;
        expires=0;
    }

    boolean active() {
        return connection!=null && settings!=null && settings.enabled
            && Minecraft.getInstance().getConnection()==connection
            && connection.getServerData()!=null && Rules.server(connection.getServerData().ip);
    }

    private boolean selected(Screen screen) {
        return screen instanceof MenuAccess<?> && active() && settings.inventories.contains(inventories.kind(screen));
    }

    public static boolean hideSidebar(net.minecraft.world.scores.Objective objective) {
        return instance!=null && instance.active() && instance.mmo.hide(objective);
    }

    public static boolean actionBar(Component message) {
        if (message==null||instance==null||!instance.active())return false;
        String text=message.getString();
        if(instance.settings.suite.tile("Jobs").visible() && instance.suite.rewards.accept(text,now())) return true;
        boolean quiet=instance.mmo.message(text)&&instance.settings.suite.tile("mcMMO").visible();
        if(instance.suite.journal.progress(instance.settings.suite,WarpReader.plain(text))){
            instance.suite.dirty();
            quiet|=instance.suite.journal.displayedProgress();
        }
        return quiet;
    }

    public static boolean questBook(net.minecraft.world.InteractionHand hand) {
        if(instance==null||!instance.active()||!instance.suite.journal.pending(now()))return false;
        var player=Minecraft.getInstance().player;
        if(player==null)return false;
        var stack=player.getItemInHand(hand);
        var book=net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess.fromItem(stack);
        if(book==null)return false;
        var result=instance.suite.journal.receive(instance.settings.suite,stack.getHoverName().getString(),
            book.pages().stream().map(Component::getString).toList(),now());
        if(result!=QuestJournal.Result.UNRELATED){
            instance.suite.sync.received(JoinSync.Step.QUESTS);
            if(instance.suite.journal.changed())instance.suite.dirty();
        }
        return result==QuestJournal.Result.AUTOMATIC;
    }

    public static boolean shortcut(int code) { return Suite.shortcut(code); }

    public static boolean hideHud() {
        if (instance==null || instance.settings==null || !instance.settings.hideHud) return false;
        return visible(Minecraft.getInstance().gui.screen());
    }

    public static boolean visible(Screen screen) {
        if (instance==null || !instance.selected(screen)) return false;
        for (var child:screen.children()) if (child instanceof RecipeBookComponent<?> book && book.isVisible()) return false;
        return true;
    }

    void notifyUser(String text) {
        notification=text;
        expires=now()+3600;
    }
    String status() { return now()<expires ? notification : ""; }

    void submit(Screen inventory, String command) {
        Minecraft mc=Minecraft.getInstance();
        if (mc.gui.screen()!=inventory || mc.player==null || !visible(inventory)) return;
        if (!mc.player.chatAbilities().canSendCommands()) {
            notifyUser("Befehle sind hier gesperrt.");
            return;
        }
        // Same history and command path as ChatScreen.handleChatInput. Leave the
        // current menu and cursor untouched. A server may open a different menu.
        mc.gui.hud.getChat().addRecentChat("/"+command);
        sendMacro(command);
        if (settings.hints) {
            notification="Befehl gesendet   /"+command;
            expires=now()+1200;
        }
    }

    void sendMacro(String command) {
        macroSending=true;
        try { connection.sendCommand(command); }
        finally { macroSending=false; }
    }

    private void outgoing(String raw) {
        if (!active()) return;
        long time=now();
        String command=raw.strip().replaceFirst("^/","");
        replies.request(command,macroSending,time);
        // The silent book request must not relabel an unrelated chest as a quest inventory.
        if(suite.journal.sending()&&command.equalsIgnoreCase(QuestJournal.COMMAND))return;
        suite.request(command,time);
        mmo.outgoing(command,time,macroSending);
        toggles.outgoing(command);
        if (command.equalsIgnoreCase(FlightBalance.COMMAND)) flightBalance.takeQuery();
        inventories.command(command);
        warps.request(command,time);
        if (command.equalsIgnoreCase("homes")) {
            homes.start(time);
            deletingLast=false;
            lookupId++;
            nextHomeCheck=0;
        }
        String[] parts=command.split("\\s+");
        if (parts.length!=2 || !Rules.name(parts[1])) return;
        if ("sethome".equalsIgnoreCase(parts[0]) || "delhome".equalsIgnoreCase(parts[0])) {
            lookupId++;
            homes=new HomeReader();
            deletingLast="delhome".equalsIgnoreCase(parts[0]) && settings.homes.size()==1
                && settings.homes.getFirst().equalsIgnoreCase(parts[1]);
            if (settings.autoHomes) nextHomeCheck=time+850;
            notifyUser("Befehl gesendet   /"+command);
        }
    }

    private boolean incoming(Component msg) {
        long time=now();
        String text=msg.getString();
        boolean quiet=mmo.message(text)&&settings.suite.tile("mcMMO").visible();
        quiet|=suite.message(text,time,replies.expects("bal",time));
        quiet|=replies.confirmation(text,time);
        toggles.message(text);
        flightBalance.flying(toggles.state(ServerToggles.FLY)==ServerToggles.State.ON,time);
        if(flightBalance.message(text,Minecraft.getInstance().getUser().getName(),time))
            quiet|=replies.expects("tempfly",time);
        if(warps.busy()&&warps.message(text,time))quiet|=replies.expects("warps",time);
        if (homes.active()) {
            List<String> links=new ArrayList<>();
            msg.visit((style,word) -> {
                String value=switch (style.getClickEvent()) {
                    case ClickEvent.RunCommand run -> run.command();
                    case ClickEvent.SuggestCommand suggest -> suggest.command();
                    case null, default -> "";
                };
                if (value.matches("(?i)^/?home\\s+\\S+$")) links.add(value);
                return Optional.empty();
            },Style.EMPTY);
            if(homes.message(text,links,time))quiet|=replies.expects("homes",time);
        }
        return quiet;
    }

    private void updateHomes(List<String> fresh) {
        suite.sync.received(JoinSync.Step.HOMES);
        if (!settings.homes.equals(fresh)) {
            settings.homes=new ArrayList<>(fresh);
            save(settings);
        }
    }

    static CompletableFuture<Suggestions> complete(ClientPacketListener handler,String input) {
        // The leading slash must remain part of the suggestion packet, but not the command root.
        StringReader reader=new StringReader(input);
        reader.skip();
        var provider=handler.getSuggestionsProvider();
        var context=handler.getCommands().parse(reader,provider).getContext().build(reader.getString());
        return provider.customSuggestion(context).orTimeout(5,TimeUnit.SECONDS);
    }

    CompletableFuture<List<Integer>> magnetRadii() {
        if (!active()) return CompletableFuture.completedFuture(List.of());
        radiusLookup=complete(connection,"/invmag Radius ")
            .thenApply(result->MagnetMenu.values(result.getList().stream().map(Suggestion::getText).toList()))
            .exceptionally(error->List.of());
        return radiusLookup;
    }

    private void lookup() {
        long id=++lookupId;
        lastLookup=now();
        ClientPacketListener handler=connection;
        complete(handler,"/home ").whenComplete((result,err) ->
            Minecraft.getInstance().execute(() -> {
                if (id!=lookupId || !active() || connection!=handler || err!=null || result==null) return;
                var online=handler.getOnlinePlayers().stream()
                    .map(p -> Rules.key(p.getProfile().name())).collect(Collectors.toSet());
                var all=result.getList().stream().map(Suggestion::getText).toList();
                var fresh=Rules.suggestions(all,online);
                if (!fresh.isEmpty() || (deletingLast && all.isEmpty())) updateHomes(fresh);
                // Empty tab replies can mean either zero homes or disabled completions.
                else if (all.isEmpty() && !settings.homes.isEmpty())
                    notifyUser("Keine Tab-Vorschläge. Mit /homes prüfen.");
                deletingLast=false;
            }));
    }

    public static void placed(BlockPlaceContext ctx) {
        if (instance!=null && instance.mix.active() && instance.active()) instance.mix.placed(ctx);
    }

    public static void beforeUse() {
        if (instance!=null && instance.mix.active()) instance.mix.tick(Minecraft.getInstance(),true);
    }

    private void tick(Minecraft mc) {
        delivery.tick(mc);
        if (!active()) return;
        archive.tick(mc);
        EffectPanel.tick(mc);
        mix.tick(mc,false);
        long time=now();
        mmo.tick(mc,time);
        PhoenixTab.tick(time);
        suite.tick(mc,time);
        if (mc.player!=null && flightBalance.takeQuery() && mc.player.chatAbilities().canSendCommands())
            sendMacro(FlightBalance.COMMAND);
        // Home discovery and interactive completions share the same server suggestion provider.
        if (!inventoryChatFocused && (radiusLookup==null || radiusLookup.isDone())
                && nextHomeCheck!=0 && time>=nextHomeCheck && selected(mc.gui.screen())) {
            nextHomeCheck=0;
            if (settings.autoHomes && !homes.active()) lookup();
        }
        if (homes.active()) {
            List<String> result=homes.finish(time);
            if (result!=null) {
                updateHomes(result);
                notifyUser(result.size()+" Homes eingelesen");
            } else if (!homes.active()) {
                if (settings.autoHomes) nextHomeCheck=time;
                notifyUser("Keine lesbare Liste von /homes erhalten.");
            }
        }
        if (warps.busy()) {
            List<String> result=warps.finish(time);
            if (result!=null) {
                suite.sync.received(JoinSync.Step.WARPS);
                settings.warps=result;
                if (save(settings)) notifyUser(result.size()+" Warps eingelesen");
            } else {
                int next=warps.next(time,settings.autoPages);
                // Automatic pagination must never interrupt text entry or close another menu.
                if (next>0 && active()) sendMacro("warps "+next);
            }
        }
        String error=warps.takeError();
        if (error!=null) {
            notifyUser(error);
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Kryn´s Makros] "+error));
        }
    }
}
