package com.pixelgameyt.universalkeybinds;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UniversalKeybinds implements ClientModInitializer {
    public static final String MOD_ID = "universalkeybinds";
    public static final Logger LOGGER = LoggerFactory.getLogger("UniversalKeybinds");

    @Override
    public void onInitializeClient() {
        UKConfig.get();
        LOGGER.info("Universal Keybinds ready — your binds can travel now.");
    }
}
