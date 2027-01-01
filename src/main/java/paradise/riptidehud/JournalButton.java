package paradise.riptidehud;

import static paradise.riptidehud.RiptideHud.CONFIG;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

// Use the normal widget hierarchy for both themes. The classic skin delegates to Minecraft.
final class JournalButton extends Button {
    static final int PAPER = 0xFFEEE1BA, INK = 0xFF473323, RIM = 0xFF38251E;
    final ItemStack icon;
    final int kind;

    JournalButton(
            int x, int y, int w, int h, String text, OnPress click, ItemStack icon, int kind) {
        super(x, y, w, h, Component.literal(text), click, DEFAULT_NARRATION);
        this.icon = icon;
        this.kind = kind;
    }

    static Button create(
            int x, int y, int w, int h, String text, OnPress click, ItemStack icon, int kind) {
        return CONFIG.classic
                ? Button.builder(Component.literal(text), click).bounds(x, y, w, h).build()
                : new JournalButton(x, y, w, h, text, click, icon, kind);
    }

    static void bevel(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int w,
            int h,
            int rim,
            int top,
            int face,
            int shade) {
        g.fill(x, y, x + w, y + h, rim);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, shade);
        g.fill(x + 1, y + 1, x + w - 2, y + h - 2, top);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, face);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        var font = Minecraft.getInstance().font;
        String s = getMessage().getString();
        boolean over = isHoveredOrFocused();
        if (icon != null) {
            boolean selected = kind == 1;
            if (selected || over) {
                g.fill(x, y, x + w, y + h, selected ? PAPER : 0xFF856047);
                g.fill(x, y, x + 2, y + h, selected ? 0xFF358473 : 0xFFEACD94);
            }
            g.fakeItem(icon, x + 4, y + (h - 16) / 2);
            g.text(font, s, x + 23, y + (h - 8) / 2, selected ? INK : 0xFFFFEEC7, !selected);
            return;
        }
        int textColor = INK;
        boolean green = kind == 2 || s.equals("On") || s.equals("Start");
        if (green) {
            bevel(
                    g,
                    x,
                    y,
                    w,
                    h,
                    over ? 0xFFFFF3CE : RIM,
                    0xFF90BE9C,
                    over ? 0xFF45836C : 0xFF336B5A,
                    0xFF234739);
            textColor = 0xFFFBFFE8;
        } else {
            bevel(
                    g,
                    x,
                    y,
                    w,
                    h,
                    over ? 0xFF2C694D : 0xFF694931,
                    0xFFFFF2CD,
                    over ? 0xFFFFECB9 : 0xFFD8BC89,
                    0xFFAC8860);
        }
        g.text(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2, textColor, green);
        if (over && green) g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, 0xFFF9E3A7);
    }
}
