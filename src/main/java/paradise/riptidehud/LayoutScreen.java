package paradise.riptidehud;

import static paradise.riptidehud.Renderer.*;
import static paradise.riptidehud.RiptideHud.*;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Move each visible instrument independently. The ring itself stays on the crosshair. */
final class LayoutScreen extends Screen {
    final OptionsScreen parent;
    final Button[] tools = new Button[3];
    int selected, drag = -1;
    double dx, dy;

    LayoutScreen(OptionsScreen p) {
        super(Component.literal("Move HUD"));
        parent = p;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        drag = -1;
        String[] names = {"Reset", CONFIG.panel ? "Use ring" : "Use panel", "Done"};
        for (int i = 0; i < 3; i++) {
            int action = i;
            tools[i] =
                    addRenderableWidget(
                            JournalButton.create(
                                    width / 2 - 71 + 71 * i,
                                    toolbar() + 3,
                                    68,
                                    19,
                                    names[i],
                                    k -> {
                                        if (action == 0) {
                                            CONFIG.speedX = .02;
                                            CONFIG.speedY = .44;
                                            CONFIG.navX = .98;
                                            CONFIG.navY = .5;
                                            CONFIG.x = .5;
                                            CONFIG.y = .68;
                                            selected = 0;
                                        }
                                        if (action == 1) {
                                            CONFIG.panel = !CONFIG.panel;
                                            selected = CONFIG.panel ? 2 : 0;
                                            rebuildWidgets();
                                        }
                                        if (action == 2) onClose();
                                    },
                                    null,
                                    i == 2 ? 2 : 0));
        }
    }

    boolean shown(int i) {
        return i == 2 ? CONFIG.panel : i == 0 || CONFIG.navigation;
    }

    int x(int i) {
        return i == 2 ? left(width, height) : FlightHud.left(i, width);
    }

    int y(int i) {
        return i == 2 ? top(width, height) : FlightHud.top(i, height);
    }

    int w(int i) {
        return i == 2 ? panelWidth(width, height) : FlightHud.width();
    }

    int h(int i) {
        return i == 2 ? panelHeight(width, height) : FlightHud.height(i);
    }

    boolean hit(int i, double a, double b) {
        return shown(i) && a >= x(i) && a < x(i) + w(i) && b >= y(i) && b < y(i) + h(i);
    }

    int toolbar() {
        for (int j = 0; j < 4; j++) {
            int py =
                    switch (j) {
                        case 0 -> height - 31;
                        case 1 -> 5;
                        case 2 -> height / 2 - 13;
                        default -> height / 3;
                    };
            boolean clear = true;
            for (int i = 0; i < 3; i++)
                if (shown(i)
                        && x(i) < width / 2 + 145
                        && x(i) + w(i) > width / 2 - 145
                        && y(i) < py + 25
                        && y(i) + h(i) > py) clear = false;
            if (clear) return py;
        }
        return y(selected) < height / 2 ? height - 31 : 5;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) {
        g.fill(0, 0, width, height, 0x50000000);
    }

    void box(GuiGraphicsExtractor g, int i, int mx, int my) {
        if (!shown(i)) return;
        int a = x(i), b = y(i), r = a + w(i), bot = b + h(i);
        int color =
                drag == i || hit(i, mx, my)
                        ? 0xFFFFFFFF
                        : i == selected ? CONFIG.ready : 0xAAA9B7BA;
        g.fill(a - 1, b - 1, r + 1, b, color);
        g.fill(a - 1, bot, r + 1, bot + 1, color);
        g.fill(a - 1, b, a, bot, color);
        g.fill(r, b, r + 1, bot, color);
        if (i == 2) {
            var pose = g.pose();
            pose.pushMatrix();
            try {
                pose.translate(a, b);
                pose.scale(panelScale(width, height));
                panel(g, OptionsScreen.DEMO, 1, 1, false);
            } finally {
                pose.popMatrix();
            }
        } else FlightHud.widget(g, i, true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        if (!CONFIG.panel) {
            var pose = g.pose();
            pose.pushMatrix();
            try {
                pose.translate(width / 2, height / 2);
                ring(g, OptionsScreen.PART, .7, .5, ringSize(), false, true);
            } finally {
                pose.popMatrix();
            }
        }
        for (int i = 0; i < 3; i++) if (i != selected) box(g, i, mx, my);
        box(g, selected, mx, my);
        int bar = toolbar();
        for (Button tool : tools) {
            tool.visible = drag < 0;
            tool.setY(bar + 3);
        }
        if (drag < 0) {
            g.fill(
                    width / 2 - 143,
                    bar,
                    width / 2 + 143,
                    bar + 25,
                    CONFIG.classic ? 0xAA000000 : 0xF3483024);
            g.text(
                    font,
                    "Drag HUD",
                    width / 2 - 132,
                    bar + 9,
                    CONFIG.classic ? LIGHT : 0xFFFFECC2,
                    true);
        }
        super.extractRenderState(g, mx, my, dt);
    }

    void move(int i, double a, double b) {
        if (i == 2) {
            CONFIG.x = Settings.bound(a / Math.max(1, width - w(i)), 0, 1);
            CONFIG.y = Settings.bound(b / Math.max(1, height - h(i)), 0, 1);
        } else FlightHud.move(i, a, b, width, height);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (super.mouseClicked(e, twice)) return true;
        if (e.button() != 1) return false;
        int target = -1;
        if (hit(selected, e.x(), e.y())) target = selected;
        else
            for (int i = 2; i >= 0; i--)
                if (hit(i, e.x(), e.y())) {
                    target = i;
                    break;
                }
        if (target < 0) return false;
        clearFocus();
        selected = drag = target;
        dx = e.x() - x(drag);
        dy = e.y() - y(drag);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double mx, double my) {
        if (drag < 0) return false;
        move(drag, e.x() - dx, e.y() - dy);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (drag < 0) return super.mouseReleased(e);
        drag = -1;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (getFocused() instanceof Button) return super.keyPressed(e);
        int x = x(selected), y = y(selected);
        switch (e.key()) {
            case InputConstants.KEY_LEFT -> move(selected, x - 1, y);
            case InputConstants.KEY_RIGHT -> move(selected, x + 1, y);
            case InputConstants.KEY_UP -> move(selected, x, y - 1);
            case InputConstants.KEY_DOWN -> move(selected, x, y + 1);
            case InputConstants.KEY_RETURN -> onClose();
            default -> {
                return super.keyPressed(e);
            }
        }
        return true;
    }

    @Override
    public void removed() {
        CONFIG.save();
        super.removed();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
