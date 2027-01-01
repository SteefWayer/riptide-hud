package paradise.riptidehud;

import static paradise.riptidehud.JournalButton.*;
import static paradise.riptidehud.Renderer.*;
import static paradise.riptidehud.RiptideHud.*;
import static paradise.riptidehud.Settings.*;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;

final class OptionsScreen extends Screen {
    private enum Page {
        DISPLAY(
                "Display",
                "The left arc fills as you charge. The right fills as you surface. Release when"
                        + " both arcs match the ready color.",
                HudOption.SHOW_HUD,
                HudOption.LAYOUT,
                HudOption.VISIBILITY,
                HudOption.DEPTH,
                HudOption.STATUS),
        STYLE(
                "Style",
                "The HUD follows Minecraft's GUI scale. Fine-tune the size here.",
                HudOption.SCALE,
                HudOption.OPACITY,
                HudOption.SMOOTH,
                HudOption.WIDTH_OR_FOLLOW,
                HudOption.BACKDROP),
        COLORS(
                "Colors",
                "Enter six hex digits, or click a color square to cycle through presets.",
                HudOption.READY_COLOR,
                HudOption.CHARGE_COLOR,
                HudOption.DRY_COLOR,
                HudOption.WATER_COLOR,
                HudOption.RESET_COLORS),
        TIMING(
                "Timing",
                "Lower depths wait for the surface. Scroll over a number to adjust it.",
                HudOption.THRESHOLD,
                HudOption.ADAPTIVE,
                HudOption.INTERVAL,
                HudOption.DURABILITY,
                HudOption.DETECTION),
        FLIGHT(
                "Flight",
                "Sneak to stop Auto Fly. Set shortcuts in Controls under Key Binds, Riptide HUD.",
                HudOption.LAUNCH,
                HudOption.SWIM,
                HudOption.EQUIP,
                HudOption.DEPLOY,
                HudOption.GLIDE_PITCH,
                HudOption.START_FLIGHT),
        AIM(
                "Aim",
                "Follow the arrow. A diamond means aligned. Water + glide aims down after a water"
                        + " launch.",
                HudOption.GUIDE,
                HudOption.PRESET,
                HudOption.CUSTOM_PITCH,
                HudOption.ANGLE,
                HudOption.AUTO_AIM,
                HudOption.TURN_SPEED),
        INSTRUMENTS(
                "Gauges",
                "Move HUD lets you drag the instruments independently. Their positions follow GUI"
                        + " scale.",
                HudOption.GAUGES,
                HudOption.SPEED,
                HudOption.CLIMB,
                HudOption.NAVIGATION,
                HudOption.COORDINATES,
                HudOption.GAUGE_SIZE);

        final String title;
        final String hint;
        final HudOption[] options;

        Page(String title, String hint, HudOption... options) {
            this.title = title;
            this.hint = hint;
            this.options = options;
        }
    }

    private static final Page[] PAGES = Page.values();
    private Page page = Page.DISPLAY;
    static final int[] PRESETS = {
        0xFF61F8BB,
        0xFF56DFFF,
        0xFF81A6FF,
        0xFFD8A5FF,
        0xFFFF80B6,
        0xFFFF6B84,
        0xFFFFC45B,
        0xFFFFFFFF
    };
    static final Reading DEMO = new Reading(10, .11, true, true, .08, false, true, false);
    static final Reading PART = new Reading(7, .56, true, true, .07, false, true, false);
    static final Reading DRY = new Reading(0, 0, false, false, 0, false, false, false);
    final ArrayList<EditBox> fields = new ArrayList<>();
    final Button[] toggles = new Button[6];
    final ItemStack[] icons = {
        new ItemStack(Items.ENDER_EYE),
        new ItemStack(Items.FEATHER),
        new ItemStack(Items.GLOW_INK_SAC),
        new ItemStack(Items.CLOCK),
        new ItemStack(Items.ELYTRA),
        new ItemStack(Items.SPYGLASS),
        new ItemStack(Items.COMPASS)
    };
    final ItemStack badge = new ItemStack(Items.TRIDENT);
    int left, top, menuWidth, labelX, right, rowHeight, controlX;

    OptionsScreen() {
        super(Component.literal("Riptide HUD"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    int rows() {
        return page.options.length;
    }

    int rowY(int i) {
        return top + 33 + i * rowHeight;
    }

    Button add(int x, int y, int width, int h, String title, Runnable action, int kind) {
        return addRenderableWidget(
                JournalButton.create(x, y, width, h, title, b -> action.run(), null, kind));
    }

    void refresh() {
        for (int i = 0; i < rows(); i++)
            if (toggles[i] != null) toggles[i].setMessage(Component.literal(value(i)));
    }

    @Override
    protected void init() {
        menuWidth = Math.min(426, width - 10);
        left = (width - menuWidth) / 2;
        top = (height - 228) / 2;
        labelX = left + (menuWidth >= 370 ? 113 : 88);
        right = left + menuWidth - 11;
        controlX = right - Math.min(118, (right - labelX) / 2);
        fields.clear();
        java.util.Arrays.fill(toggles, null);
        rowHeight = rows() == 6 ? 19 : 23;
        add(
                right - 112,
                top + 8,
                112,
                18,
                CONFIG.classic ? "Use journal menu" : "Use classic menu",
                () -> {
                    CONFIG.classic = !CONFIG.classic;
                    rebuildWidgets();
                },
                0);
        for (int i = 0; i < PAGES.length; i++) {
            int index = i;
            var b =
                    addRenderableWidget(
                            JournalButton.create(
                                    left + 9,
                                    top + 32 + 16 * i,
                                    labelX - left - 18,
                                    16,
                                    PAGES[i].title,
                                    k -> select(index),
                                    icons[i],
                                    page == PAGES[i] ? 1 : 0));
            if (CONFIG.classic && PAGES[i] == page) b.active = false;
        }
        for (int i = 0; i < rows(); i++) {
            int index = i, y = rowY(i), h = rowHeight - 2;
            if (page == Page.COLORS && i < 4) {
                var field =
                        new EditBox(
                                font,
                                right - 70,
                                y,
                                70,
                                h,
                                Component.literal(label(i) + " hex color"));
                field.setMaxLength(7);
                field.setValue(rgb(color(i)));
                field.setResponder(
                        s -> {
                            if (s.matches("#?[0-9a-fA-F]{6}")) {
                                setColor(index, parse(s, color(index)));
                                field.setTextColor(LIGHT);
                            } else field.setTextColor(0xFFFF8585);
                        });
                fields.add(field);
                addRenderableWidget(field);
                add(right - 94, y, 21, h, "", () -> act(index, 1), 0);
            } else if (numeric(i)) {
                add(controlX, y, 18, h, "-", () -> act(index, -1), 0);
                add(right - 18, y, 18, h, "+", () -> act(index, 1), 0);
            } else if (!(page.options[i] == HudOption.DETECTION)) {
                toggles[i] =
                        add(controlX, y, right - controlX, h, value(i), () -> act(index, 1), 0);
            }
        }
        int unit = (menuWidth - 19) / 3;
        add(
                left + 9,
                top + 199,
                unit - 3,
                20,
                "Stop assists",
                () -> {
                    stopAll();
                    refresh();
                },
                0);
        add(
                left + 9 + unit,
                top + 199,
                unit - 3,
                20,
                "Move HUD",
                () -> minecraft.gui.setScreen(new LayoutScreen(this)),
                0);
        add(
                left + 9 + unit * 2,
                top + 199,
                menuWidth - 18 - unit * 2,
                20,
                "Done",
                this::onClose,
                2);
    }

    int color(int i) {
        return switch (i) {
            case 0 -> CONFIG.ready;
            case 1 -> CONFIG.wait;
            case 2 -> CONFIG.dry;
            default -> CONFIG.water;
        };
    }

    void setColor(int i, int c) {
        switch (i) {
            case 0 -> CONFIG.ready = c;
            case 1 -> CONFIG.wait = c;
            case 2 -> CONFIG.dry = c;
            case 3 -> CONFIG.water = c;
        }
    }

    void select(int i) {
        page = PAGES[i];
        rebuildWidgets();
    }

    static int step(int v, int d, int n, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v + n * d));
    }

    private String label(int row) {
        return page.options[row].label(CONFIG);
    }

    private String value(int row) {
        return page.options[row].value(CONFIG);
    }

    private boolean numeric(int row) {
        return page.options[row].adjustable(CONFIG);
    }

    private String help(int row) {
        return row < 0 ? page.hint : page.options[row].help(CONFIG);
    }

    private void act(int i, int direction) {
        switch (page.options[i]) {
            case SHOW_HUD -> CONFIG.enabled = !CONFIG.enabled;
            case LAYOUT -> CONFIG.panel = !CONFIG.panel;
            case VISIBILITY -> CONFIG.chargeOnly = !CONFIG.chargeOnly;
            case DEPTH -> CONFIG.depth = !CONFIG.depth;
            case STATUS -> CONFIG.words = !CONFIG.words;
            case SCALE -> CONFIG.scale = step(CONFIG.scale, direction, 10, 70, 180);
            case OPACITY -> CONFIG.opacity = step(CONFIG.opacity, direction, 10, 20, 100);
            case SMOOTH -> CONFIG.smooth = !CONFIG.smooth;
            case WIDTH_OR_FOLLOW -> {
                if (CONFIG.panel) CONFIG.width = step(CONFIG.width, direction, 10, 150, 230);
                else CONFIG.follow = !CONFIG.follow;
            }
            case BACKDROP -> CONFIG.back = step(CONFIG.back, direction, 5, 0, 100);
            case RESET_COLORS -> {
                CONFIG.ready = PRESETS[0];
                CONFIG.wait = PRESETS[6];
                CONFIG.dry = PRESETS[5];
                CONFIG.water = PRESETS[1];
                rebuildWidgets();
            }
            case READY_COLOR, CHARGE_COLOR, DRY_COLOR, WATER_COLOR -> {
                int current = 0;
                for (int index = 0; index < PRESETS.length; index++) {
                    if (PRESETS[index] == color(i)) current = index;
                }
                fields.get(i)
                        .setValue(rgb(PRESETS[Math.floorMod(current + direction, PRESETS.length)]));
            }
            case THRESHOLD -> CONFIG.threshold = step(CONFIG.threshold, direction, 3, 3, 180);
            case ADAPTIVE -> CONFIG.adaptive = !CONFIG.adaptive;
            case INTERVAL -> CONFIG.interval = step(CONFIG.interval, direction, 2, 10, 60);
            case DURABILITY -> CONFIG.guard = step(CONFIG.guard, direction, 1, 1, 50);
            case DETECTION -> {
                return;
            }
            case LAUNCH -> CONFIG.launch = !CONFIG.launch;
            case SWIM -> CONFIG.swim = !CONFIG.swim;
            case EQUIP -> CONFIG.equip = !CONFIG.equip;
            case DEPLOY -> CONFIG.glide = !CONFIG.glide;
            case GLIDE_PITCH -> CONFIG.glidePitch = step(CONFIG.glidePitch, direction, 1, 0, 25);
            case START_FLIGHT -> {
                onClose();
                FLIGHT.toggle(minecraft);
                return;
            }
            case GUIDE -> CONFIG.guide = !CONFIG.guide;
            case PRESET -> CONFIG.aimMode = Math.floorMod(CONFIG.aimMode + direction, GOALS.length);
            case CUSTOM_PITCH -> {
                CONFIG.customPitch = step(CONFIG.customPitch, direction, 1, 1, 90);
                CONFIG.aimMode = 3;
            }
            case ANGLE -> CONFIG.degrees = !CONFIG.degrees;
            case AUTO_AIM -> CONFIG.cycleSteering(direction);
            case TURN_SPEED -> CONFIG.turnStep = step(CONFIG.turnStep, direction, 1, 3, 18);
            case GAUGES ->
                    CONFIG.gaugeMode = Math.floorMod(CONFIG.gaugeMode + direction, GAUGES.length);
            case SPEED -> CONFIG.totalSpeed = !CONFIG.totalSpeed;
            case CLIMB -> CONFIG.climb = !CONFIG.climb;
            case NAVIGATION -> CONFIG.navigation = !CONFIG.navigation;
            case COORDINATES -> {
                CONFIG.coordinates = !CONFIG.coordinates;
                if (CONFIG.coordinates) CONFIG.navigation = true;
            }
            case GAUGE_SIZE -> CONFIG.gaugeScale = step(CONFIG.gaugeScale, direction, 5, 70, 160);
        }
        refresh();
    }

    int hover(int mx, int my) {
        if (mx < labelX || mx >= right || my < rowY(0) || my >= rowY(rows())) return -1;
        return (my - rowY(0)) / rowHeight;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) {
        if (CONFIG.classic) super.extractBackground(g, mx, my, dt);
        else g.fill(0, 0, width, height, 0x820E0A06);
    }

    void frame(GuiGraphicsExtractor g) {
        if (CONFIG.classic) {
            g.fill(left + 5, top + 29, left + menuWidth - 5, top + 196, 0x99000000);
            g.text(font, "Riptide HUD", left + 12, top + 13, -1, true);
            return;
        }
        // Cut-corner leather cover, page edges, spine and a pair of brass rivets.
        int r = left + menuWidth;
        g.fill(left + 3, top + 4, r + 2, top + 231, 0x66000000);
        g.fill(left + 3, top, r - 3, top + 228, RIM);
        g.fill(left, top + 3, r, top + 225, RIM);
        bevel(
                g,
                left + 2,
                top + 2,
                menuWidth - 4,
                224,
                0xFF52311F,
                0xFFAB7652,
                0xFF75472F,
                0xFF462C22);
        bevel(g, left + 5, top + 5, menuWidth - 10, 218, 0xFF3B241E, 0xFFFFF3D0, PAPER, 0xFFB09870);
        g.fill(left + 7, top + 30, labelX - 9, top + 149, 0xFF5A3D2F);
        g.fill(labelX - 9, top + 31, labelX - 8, top + 148, 0xFFCBAD81);
        g.fill(left + 8, top + 28, r - 8, top + 29, 0xFFAC8B61);
        g.fill(left + 8, top + 29, r - 8, top + 30, 0xFFFFF4D6);
        for (int i = 0; i < 2; i++) {
            int y = top + 10 + 201 * i;
            g.fill(left + 2, y, left + 5, y + 7, 0xFF422F22);
            g.fill(left + 2, y + 1, left + 5, y + 5, 0xFFD7A546);
            g.fill(left + 2, y + 1, left + 4, y + 2, 0xFFFFE598);
        }
        g.fakeItem(badge, left + 11, top + 9);
        g.text(font, "Riptide HUD", left + 32, top + 13, INK, false);
    }

    void preview(GuiGraphicsExtractor g, int x, int y, int v, int hover) {
        // A tiny dusk seascape makes light and dark outlines easy to check.
        bevel(g, x, y, v, 46, 0xFF392D29, 0xFF856445, 0xFF447187, 0xFFFDF2CA);
        int r = x + v - 2;
        g.fill(x + 2, y + 14, r, y + 21, 0xFF7196A1);
        g.fill(x + 2, y + 21, r, y + 24, 0xFFEDB585);
        g.fill(x + 2, y + 24, r, y + 44, 0xFF205263);
        g.fill(x + 10, y + 17, x + 16, y + 23, 0xFFFFE9AE);
        g.fill(x + 2, y + 25, x + 21, y + 26, 0xFF89ABAA);
        g.fill(x + 9, y + 29, x + 15, y + 30, 0xFFE0BE85);
        g.fill(x + 5, y + 34, x + 12, y + 35, 0xFF51848B);
        g.fill(r - 18, y + 28, r - 5, y + 29, 0xFF6D96A2);
        g.fill(r - 10, y + 35, r, y + 36, 0xFF447C88);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            Reading sample =
                    page == Page.COLORS && hover == 2
                            ? DRY
                            : page == Page.COLORS && hover == 0 ? DEMO : PART;
            if (page == Page.INSTRUMENTS) {
                int group = hover == 3 || hover == 4 ? 1 : 0;
                float scale =
                        Math.min(
                                CONFIG.gaugeScale * .009f,
                                Math.min((v - 5) / 94f, 41f / FlightHud.baseHeight(group)));
                pose.translate(
                        x + (v - 94 * scale) * .5f,
                        y + 23 - FlightHud.baseHeight(group) * scale * .5f);
                pose.scale(scale);
                FlightHud.face(g, group, true);
            } else if (CONFIG.panel && page != Page.AIM) {
                float scale = Math.min(CONFIG.scale * .01f, (v - 8f) / CONFIG.width);
                pose.translate(
                        x + (v - CONFIG.width * scale) * .5f, y + 23 - panelHeight() * scale * .5f);
                pose.scale(scale);
                panel(g, sample, sample.ticks() * .1, sample.surface(CONFIG), false);
            } else {
                pose.translate(
                        x + v / 2 - (CONFIG.degrees && CONFIG.guide ? (v < 80 ? 10 : 6) : 0),
                        y + (CONFIG.words ? 18 : 23));
                int size =
                        Math.min(
                                CONFIG.words
                                        ? 30
                                        : CONFIG.guide && CONFIG.degrees && v < 80 ? 34 : 42,
                                2 * Math.round(ringSize() * .39f));
                ring(g, sample, sample.ticks() * .1, sample.surface(CONFIG), size, false, true);
                if (CONFIG.guide && sample.water())
                    marker(
                            g,
                            size,
                            CONFIG.target(),
                            hover == 3 && page == Page.AIM ? -CONFIG.target() : 0);
            }
        } finally {
            pose.popMatrix();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        frame(g);
        int focus = hover(mx, my), ink = CONFIG.classic ? -1 : INK;
        for (int i = 0; i < rows(); i++) {
            int y = rowY(i), h = rowHeight - 2;
            if (i == focus)
                g.fill(labelX - 4, y, right, y + h, CONFIG.classic ? 0x30FFFFFF : 0x30B98847);
            if (i > 0 && !CONFIG.classic) g.fill(labelX - 3, y - 1, right, y, 0x33A88960);
            int baseline = y + (h - 8) / 2;
            g.text(font, label(i), labelX, baseline, ink, CONFIG.classic);
            if (numeric(i) || page.options[i] == HudOption.DETECTION) {
                String v = value(i);
                g.text(
                        font,
                        v,
                        (controlX + right - font.width(v)) / 2,
                        baseline,
                        ink,
                        CONFIG.classic);
            }
        }
        preview(g, left + 9, top + 150, labelX - left - 16, focus);
        if (!CONFIG.classic) g.fill(labelX - 4, top + 150, right, top + 151, 0xFFA8885E);
        int ty = top + 155;
        for (var line : font.split(Component.literal(help(focus)), right - labelX - 2)) {
            if (ty >= top + 189) break;
            g.text(font, line, labelX, ty, CONFIG.classic ? LIGHT : 0xFF5A4432, CONFIG.classic);
            ty += 10;
        }
        super.extractRenderState(g, mx, my, dt);
        if (page == Page.COLORS)
            for (int i = 0; i < 4; i++) {
                int y = rowY(i);
                g.fill(right - 91, y + 3, right - 76, y + 18, 0xFF221B18);
                g.fill(right - 90, y + 4, right - 77, y + 17, color(i));
            }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        int i = hover((int) e.x(), (int) e.y());
        if (i >= 0
                && e.button() == 3
                && (numeric(i)
                        || page == Page.COLORS
                        || page.options[i] == HudOption.PRESET
                        || page.options[i] == HudOption.AUTO_AIM
                        || page.options[i] == HudOption.GAUGES)) {
            act(i, -1);
            return true;
        }
        if (super.mouseClicked(e, twice)) return true;
        if (i >= 0 && e.button() == 1 && !(page == Page.COLORS && i < 4)) {
            act(i, numeric(i) && e.x() < (controlX + right) / 2 ? -1 : 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int i = hover((int) x, (int) y);
        if (i < 0 || !numeric(i) || dy == 0) return false;
        act(i, dy > 0 ? 1 : -1);
        return true;
    }

    @Override
    public void removed() {
        if (!CONFIG.save()) message("Save failed. Check latest.log");
        super.removed();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(null);
    }
}
