package com.pixelgameyt.universalkeybinds.modmenu;

import com.pixelgameyt.universalkeybinds.gui.UKConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** ModMenu integration — only classloaded when ModMenu is installed. */
public class UKModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return UKConfigScreen::new;
    }
}
