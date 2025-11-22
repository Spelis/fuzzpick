package eu.projnull.spelis.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ModMenuIntegration implements ModMenuApi {
    public FuzzyConfig conf = ConfigManager.load();
    public ConfigFactory cf = new ConfigFactory(conf);

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> cf.createScreen(parent);
    }
}
