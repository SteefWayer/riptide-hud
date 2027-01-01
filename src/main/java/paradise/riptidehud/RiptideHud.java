package paradise.riptidehud;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RiptideHud implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("RiptideHUD");
    static final Settings CONFIG =
            Settings.load(
                    FabricLoader.getInstance().getConfigDir().resolve("riptidehud.properties"));
    private static final String[] KEYS = {
        "open", "display", "style", "launch", "swim", "equip", "glide", "fly", "stop", "guide",
        "pitch", "goal", "return", "gauges"
    };
    private final KeyMapping[] binds = new KeyMapping[KEYS.length];

    static final FlightController FLIGHT = new FlightController(CONFIG);
    private final Renderer hud = new Renderer();
    private boolean renderBlocked;

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("riptidehud", path);
    }

    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(id("controls"));
        for (int i = 0; i < KEYS.length; i++) {
            String name = KEYS[i];
            binds[i] =
                    KeyMappingHelper.registerKeyMapping(
                            new KeyMapping(
                                    "key.riptidehud." + name,
                                    name.equals("open")
                                            ? InputConstants.KEY_RBRACKET
                                            : InputConstants.UNKNOWN.getValue(),
                                    category));
        }
        // Observe the actual Use action, including offhand rockets, without consuming it.
        UseItemCallback.EVENT.register(
                (player, level, hand) -> {
                    if (level.isClientSide()
                            && FLIGHT.ownsFlight(player)
                            && player.isFallFlying()
                            && player.getItemInHand(hand).getItem() == Items.FIREWORK_ROCKET)
                        FLIGHT.disarm("Firework");
                    return InteractionResult.PASS;
                });
        UseBlockCallback.EVENT.register(
                (player, level, hand, hit) -> {
                    if (level.isClientSide()
                            && FLIGHT.ownsFlight(player)
                            && player.getItemInHand(hand).getItem() == Items.FIREWORK_ROCKET)
                        FLIGHT.disarm("Firework");
                    return InteractionResult.PASS;
                });

        ClientTickEvents.START_CLIENT_TICK.register(this::startTick);
        ClientTickEvents.END_CLIENT_TICK.register(this::endTick);
        HudElementRegistry.addLast(
                id("timing"),
                (g, dt) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (renderBlocked
                            || !CONFIG.enabled
                            || mc.player == null
                            || mc.gui.hud.isHidden()) return;
                    if (mc.gui.screen() != null && !(mc.gui.screen() instanceof ChatScreen)) return;
                    try {
                        var reading = FLIGHT.reading();
                        if (reading != null && mc.gui.screen() == null)
                            hud.draw(g, reading, dt.getGameTimeDeltaPartialTick(false));
                        if (FlightHud.visible) FlightHud.draw(g);
                    } catch (RuntimeException | LinkageError e) {
                        renderBlocked = true;
                        LOG.error(
                                "HUD suppressed after render error. Reopen settings to retry.", e);
                    }
                });

        LOG.info("Riptide HUD loaded. Auto Fly starts off.");
    }

    private void startTick(Minecraft mc) {
        try {
            FLIGHT.prepareTick(mc);
            if (!handleKeys(mc)) FLIGHT.beforeMovement(mc);
        } catch (RuntimeException | LinkageError error) {
            FLIGHT.onError(mc, error);
        }
    }

    private void endTick(Minecraft mc) {
        try {
            FLIGHT.releaseInputs(mc);
            FLIGHT.afterMovement(mc);
            FlightHud.sample(mc);
        } catch (RuntimeException | LinkageError error) {
            FLIGHT.onError(mc, error);
        }
    }

    // Opening the menu or stopping the assists consumes the rest of this tick's input.
    private boolean handleKeys(Minecraft mc) {
        for (int i = 0; i < binds.length; i++) {
            KeyMapping key = binds[i];
            boolean clicked = false;
            while (key.consumeClick()) clicked = true;
            if (clicked
                    && !key.isUnbound()
                    && mc.player != null
                    && mc.gui.screen() == null
                    && mc.isWindowActive()) {
                change(KEYS[i], mc);
                if (KEYS[i].equals("open") || KEYS[i].equals("stop")) return true;
            }
        }

        return false;
    }

    static void message(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.literal("Riptide  ·  " + text));
    }

    static void stopAll() {
        FLIGHT.reset();
        CONFIG.disable();
        CONFIG.save();
        message("All assists off");
    }

    private void change(String key, Minecraft mc) {
        switch (key) {
            case "open" -> {
                FLIGHT.reset();
                FLIGHT.allowRetry();
                renderBlocked = false;
                mc.gui.setScreen(new OptionsScreen());
            }
            case "fly" -> FLIGHT.toggle(mc);
            case "stop" -> stopAll();
            default -> {
                String change = CONFIG.toggle(key);
                if (!CONFIG.save()) message("Save failed. Check latest.log");
                else message(change);
            }
        }
    }
}
