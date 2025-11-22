package eu.projnull.spelis.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class FuzzpickClient implements ClientModInitializer {

    public static KeyBinding openKB;

    public FuzzPickScreen fuzzScreen = new FuzzPickScreen();

    @Override
    public void onInitializeClient() {
        openKB = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.fuzz.open", // Translation key (used for localization)
                InputUtil.Type.KEYSYM, // Key type
                GLFW.GLFW_KEY_LEFT_ALT, // Default key
                KeyBinding.Category.create(Identifier.of("fuzz","fuzz"))
        ));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            FuzzyConfig config = ConfigManager.load();
            if (!config.welcomed) {
                client.execute(() -> {
                    MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(Text.of(String.format("§6[FuzzPick] §fYou can open FuzzPick with the [%s] key.", openKB.getBoundKeyLocalizedText().getString())));
                    MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(Text.of("§6[FuzzPick] §fTo scroll through items in the picker, press [Tab] or [Shift Tab]"));
                });
                config.welcomed = true;
                ConfigManager.save(config);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKB.wasPressed()) {
                if (MinecraftClient.getInstance().player.isCreative()) {
                    client.setScreen(fuzzScreen);
                } else {
                    MinecraftClient.getInstance().getToastManager().add(SystemToast.create(MinecraftClient.getInstance(), SystemToast.Type.WORLD_ACCESS_FAILURE, Text.of("FuzzPick - Warning"), Text.of("This functionality is Creative mode only!")));
                }
            }
        });
    }
}
