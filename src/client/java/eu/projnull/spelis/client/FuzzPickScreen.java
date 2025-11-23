package eu.projnull.spelis.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.EditBoxWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;


import java.util.*;
import java.util.stream.Collectors;

import me.xdrop.fuzzywuzzy.FuzzySearch;


public class FuzzPickScreen extends Screen {
    private EditBoxWidget inputField;
    HashMap<Identifier, Item> allItems = new HashMap<>();
    private int pickerIndex;
    private double scrollOffset = 0.0;
    private String lastQuery = "";
    public List<Identifier> results;
    public long hoverStart = System.nanoTime();
    private ItemButton keybindItem;
    private ItemButton configItem;

    public ConfigFactory confScreen = new ConfigFactory(ConfigManager.load());

    public FuzzPickScreen() {
        super(Text.of("Fuzzzz"));
        for (Identifier id : Registries.ITEM.getIds()) {
            allItems.put(id, Registries.ITEM.get(id));
        }
    }

    @Override
    protected void init() {
        pickerIndex = 0;
        getFuzzyResults("");
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        inputField = EditBoxWidget.builder().build(this.textRenderer, 300, textRenderer.fontHeight * 2, Text.of(""));

        inputField.setMaxLines(1);
        inputField.setFocused(true);
        inputField.setX(centerX - 150);
        inputField.setY(centerY);
        this.setFocused(inputField);

        keybindItem = new ItemButton(
                new ItemStack(Items.STONE_BUTTON),
                10, 10,
                () -> {} // no click action
        );

        configItem = new ItemButton(
                new ItemStack(Items.COMMAND_BLOCK),
                30, 10,
                () -> client.setScreen(confScreen.createScreen(this))
        );

        this.addDrawableChild(inputField);
    }


    public void getFuzzyResults(String query) {
        hoverStart = System.nanoTime();
        final String safeQuery = (query == null) ? "" : query.toLowerCase(Locale.ROOT);

        // Compute fuzzy match scores for all items:
        // - Pre-filter items containing the query to reduce work for the computer :P
        // - Score each token separately to improve accuracy
        // - Only keep results above the configured threshold
        results = allItems.entrySet().stream().map(entry -> {
            Identifier id = entry.getKey();
            Item item = entry.getValue();
            if (item == null) return null;

            try {
                // Precompute name once
                ItemStack stack = new ItemStack(item);
                String name = stack.getName() != null ? stack.getName().getString() : "";
                String lowerName = name.toLowerCase(Locale.ROOT);
                boolean likely = lowerName.contains(safeQuery);
                int score;
                if (likely) {
                    int best = FuzzySearch.ratio(safeQuery, lowerName);
                    for (String token : lowerName.split(" ")) {
                        int r = FuzzySearch.ratio(safeQuery, token);
                        if (r > best) best = r;
                    }
                    score = best;
                } else {
                    // Still allow fuzzy scoring for stuff like “gras” -> “grass block”
                    score = FuzzySearch.ratio(safeQuery, lowerName);
                }
                if (safeQuery.equals(lowerName)) {
                    score = 101; // should become first
                }

                return score > 0 ? new AbstractMap.SimpleEntry<>(id, score) : null;

            } catch (Exception e) {
                System.err.println("[FuzzPick] Error processing item " + id + ": " + e);
                return null;
            }
        }).filter(Objects::nonNull).filter(entry -> entry.getValue() >= confScreen.config.fuzzThreshold).sorted(Map.Entry.<Identifier, Integer>comparingByValue().reversed()).map(Map.Entry::getKey).collect(Collectors.toList());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        double target = pickerIndex * 19.0;
        scrollOffset += (target - scrollOffset) * delta;
        int size = results.size();
        if (size > 0) {
            pickerIndex = ((pickerIndex % size) + size) % size;
        }
        super.render(context, mouseX, mouseY, delta);
        for (int i = 0; i < results.size(); i++) {
            Identifier id = results.get(i);
            ItemStack stack = new ItemStack(allItems.get(id));

            double yOff = 0.0f;
            if (i - pickerIndex == 0) {
                // Oscillate the selected item slightly for visual feedback
                yOff = Math.sin((System.nanoTime() - hoverStart) / 60_000_000f);
            }
            context.drawItem(stack, (int) (this.width / 2.0 - scrollOffset + (i * 19 - 9)), (int) (this.height / 2.0 + 2.5 * textRenderer.fontHeight + 10 + yOff));
        }
        context.drawTextWithShadow(this.textRenderer, "^", (this.width - textRenderer.getWidth("^")) / 2, (int) (this.height / 2.0 + 2.5 * textRenderer.fontHeight + 29), 0xFFFFFFFF);
        if (!results.isEmpty()) {
            ItemStack stack = new ItemStack(allItems.get(results.get(pickerIndex)));
            List<Text> lines = getTooltipFromItem(MinecraftClient.getInstance(), stack);
            lines.add(Text.of(String.format("Max stack: %d", stack.getMaxCount())));
            context.drawTooltip(this.textRenderer, lines, this.width / 2 + 7, (int) (this.height / 2.0 + 20 + 2.5 * textRenderer.fontHeight + 29));
        }

        keybindItem.render(context,mouseX,mouseY,textRenderer);
        configItem.render(context,mouseX,mouseY,textRenderer);

        if (keybindItem.isMouseOver(mouseX, mouseY)) {
            context.drawTooltip(textRenderer,
                    List.of(Text.of("Enter: Give Item"), Text.of("Shift+Enter: Give Stack"), Text.of("Tab: Next Item"), Text.of("Shift+Tab: Previous Item"), Text.of("Home: First Item"), Text.of("End: Last Item")),
                    mouseX, mouseY
            );
        }
        if (configItem.isMouseOver(mouseX, mouseY)) {
            context.drawTooltip(textRenderer,
                    Text.of("Open Config Screen"),
                    mouseX, mouseY
            );
        }
    }


    private static void giveItem(ItemStack stack) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || stack == null || stack.isEmpty()) return;

        int slot = client.player.getInventory().getSelectedSlot();

        if (client.getServer() != null) {
            ServerPlayerEntity serverPlayer = client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
            if (serverPlayer != null) {
                serverPlayer.getInventory().setStack(slot, stack.copy());
                if (client.player.currentScreenHandler != null) client.player.currentScreenHandler.sendContentUpdates();
                return;
            }
        }

        if (client.getNetworkHandler() != null) {
            ClientPlayerEntity player = MinecraftClient.getInstance().player;
            if (player != null) {
                player.getInventory().setStack(slot, stack.copy());
                client.getNetworkHandler().sendPacket(new CreativeInventoryActionC2SPacket(36 + slot, stack));
            }
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        int modifiers = input.modifiers();

        if (keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_ENTER) {
            MinecraftClient.getInstance().setScreen(null);
            Identifier itemId = results.get(pickerIndex);
            Item item = Registries.ITEM.get(itemId);
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item, 1+((item.getMaxCount()-1)*(modifiers&GLFW.GLFW_MOD_SHIFT)));
                giveItem(stack);
            }
            return true;
        }

        if (FuzzpickClient.openKB.wasPressed()) {
            MinecraftClient.getInstance().setScreen(null);
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_TAB) {
            pickerIndex += ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0) ? -1 : 1;
            hoverStart = System.nanoTime();
        }

        if (keyCode == GLFW.GLFW_KEY_HOME) pickerIndex = 0;
        if (keyCode == GLFW.GLFW_KEY_END) pickerIndex = results.size() - 1;

        if (this.inputField.keyPressed(input)) return true;

        return super.keyPressed(input);
    }
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (configItem.mouseClicked(click.x(),click.y(),click.button())) return true;
        return super.mouseClicked(click,doubled);
    }

    @Override
    public void tick() {
        String query = inputField.getText();
        if (!query.equals(lastQuery)) {
            lastQuery = query;
            getFuzzyResults(query);
            pickerIndex = 0;
            hoverStart = System.nanoTime();
        }
    }
}
