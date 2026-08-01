package com.astrocompass;

import dan200.computercraft.api.ComputerCraftAPI;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod("astrocompass")
public class Astrocompass {

    public static final boolean isUsePhoneAPI = false;
    public static final int MAX_SCOPE = 256;

    public Astrocompass(IEventBus modEventBus) {
        // Official CC:T hook: attaches the astrocompass API to every
        // computer and turtle (position is read live from the system).
        ComputerCraftAPI.registerAPIFactory(CoordinateAPI::new);
    }
}
