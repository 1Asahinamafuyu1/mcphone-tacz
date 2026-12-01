package com.mcphonetacz;

import com.mcphonetacz.net.Net;
import com.mcphonetacz.server.TaczEvents;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Entry point. The App itself is discovered through {@code META-INF/services};
 * this class only wires the network channel and, when TaCZ is present, its events.
 */
@Mod(MCphoneTacz.MOD_ID)
public final class MCphoneTacz {

    public static final String MOD_ID = "mcphone_tacz";

    public MCphoneTacz() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Net.register();
            if (taczLoaded()) {
                TaczEvents.register();
            }
        });
    }

    /** The one guard every TaCZ-touching code path asks before it loads a TaCZ class. */
    public static boolean taczLoaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded("tacz");
    }
}
