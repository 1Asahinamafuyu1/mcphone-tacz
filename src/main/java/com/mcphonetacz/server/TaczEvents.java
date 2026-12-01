package com.mcphonetacz.server;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Registers TaCZ's gun events, but only once the mod is known to be loaded.
 *
 * <p>This class cannot use {@code @Mod.EventBusSubscriber}: that annotation makes Forge
 * load the class on startup, and loading it without TaCZ present throws
 * {@code NoClassDefFoundError} before any guard could run.
 */
public final class TaczEvents {

    private TaczEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(TaczEvents.class);
    }

    @SubscribeEvent
    public static void onFire(GunFireEvent event) {
        TaczServer.onFire(event);
    }

    @SubscribeEvent
    public static void onHurt(EntityHurtByGunEvent event) {
        TaczServer.onHurt(event);
    }

    @SubscribeEvent
    public static void onKill(EntityKillByGunEvent event) {
        TaczServer.onKill(event);
    }
}
