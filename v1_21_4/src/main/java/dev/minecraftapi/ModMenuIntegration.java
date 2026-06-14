package dev.minecraftapi;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.minecraftapi.ui.screens.SettingsMenu;
import dev.minecraftapi.ui.framework.UIScreen;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new UIScreen(new SettingsMenu());
    }
}
