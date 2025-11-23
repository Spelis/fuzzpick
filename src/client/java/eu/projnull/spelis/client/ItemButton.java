package eu.projnull.spelis.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class ItemButton {
    private final ItemStack stack;
    private final int x;
    private final int y;
    private final int size = 16;
    private final Runnable onClick;

    public ItemButton(ItemStack stack, int x, int y, Runnable onClick) {
        this.stack = stack;
        this.x = x;
        this.y = y;
        this.onClick = onClick;
    }

    public void render(DrawContext ctx, int mouseX, int mouseY, TextRenderer text) {
        ctx.drawItem(stack, x, y);
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + size
                && mouseY >= y && mouseY < y + size;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isMouseOver(mouseX, mouseY)) {
            if (onClick != null) onClick.run();
            return true;
        }
        return false;
    }

    public ItemStack getStack() {
        return stack;
    }

    public int getX() { return x; }
    public int getY() { return y; }
}
