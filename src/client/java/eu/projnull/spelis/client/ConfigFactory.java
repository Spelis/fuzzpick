package eu.projnull.spelis.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;

public class ConfigFactory {
    public FuzzyConfig config;

    public ConfigFactory(FuzzyConfig config) {
        this.config = config;
    }

    public Screen createScreen(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent).setTitle(Text.of("Fuzzy Config"));

        var entryBuilder = builder.entryBuilder();

        builder.getOrCreateCategory(Text.of("General"))
                .addEntry(entryBuilder.startIntSlider(Text.of("Fuzz Threshold"), config.fuzzThreshold, 0, 100)
                        .setSaveConsumer(newValue -> config.fuzzThreshold = newValue)
                        .build());

        builder.setSavingRunnable(() -> {
            ConfigManager.save(this.config);
        });

        return builder.build();
    }
}
