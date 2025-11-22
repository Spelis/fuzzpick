package eu.projnull.spelis.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;


public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(MinecraftClient.getInstance().runDirectory, "config/fuzzz.json");

    public static FuzzyConfig load() {
        if (!CONFIG_FILE.exists()) {
            return new FuzzyConfig(); // default config
        }
        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            return GSON.fromJson(reader, FuzzyConfig.class);
        } catch (IOException e) {
            e.printStackTrace();
            return new FuzzyConfig(); // fallback default
        }
    }

    public static void save(FuzzyConfig config) {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(config, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
