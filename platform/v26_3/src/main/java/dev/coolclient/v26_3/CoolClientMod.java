package dev.coolclient.v26_3;

import dev.coolclient.core.CoolClient;
import dev.coolclient.core.util.Log;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 26.3 entrypoint. The old mixin-heavy hook layer is deliberately not
 * loaded here: 26.3 changed the GUI/input/rendering architecture and the
 * version-neutral client is now driven by Fabric lifecycle events plus the
 * dedicated screen adapter.
 */
public final class CoolClientMod implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Pawbis Client");

    @Override
    public void onInitializeClient() {
        Log.setSink(new Log.Sink() {
            @Override
            public void log(String level, String message, Throwable t) {
                if ("ERROR".equals(level)) LOGGER.error(message, t);
                else if ("WARN".equals(level)) LOGGER.warn(message);
                else LOGGER.info(message);
            }
        });

        CoolClient.init(new Platform26());

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("coolclient", "pawbis_hud"), (graphics, deltaTracker) -> {
            CoolClient core = CoolClient.get();
            if (core != null) {
                core.onFrame();
                core.onRenderHud(Platform26.RENDERER.frame(graphics), deltaTracker.getGameTimeDeltaPartialTick(true));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CoolClient core = CoolClient.get();
            if (core != null) core.onTick();
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            CoolClient core = CoolClient.get();
            if (core != null) {
                String address = client.isLocalServer()
                        ? "singleplayer"
                        : client.getCurrentServer() == null ? null : client.getCurrentServer().ip;
                core.onWorldJoin(address);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            CoolClient core = CoolClient.get();
            if (core != null) core.onWorldLeave();
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            CoolClient core = CoolClient.get();
            if (core != null) core.onShutdown();
        });
    }
}
