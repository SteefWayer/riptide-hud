package paradise.riptidehud;

import static paradise.riptidehud.RiptideHud.*;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ServiceConfigurationError;

final class Renderer {
    static final Identifier GAUGE = id("textures/gui/gauge.png");
    static final int LIGHT = 0xFFEDF7FF, SOFT = 0xFFB2C7DD;
    long lastFrame;
    double displayDepth;
    private static boolean tried, unavailable;
    private static Object renderer;
    private static Field offset;
    private static Method dynamic, obstruction, x, y;

    // Read only. No injected render hooks, camera changes, or required dependency.
    private static void anchor(GuiGraphicsExtractor g) {
        if (!CONFIG.follow || unavailable) return;
        try {
            if (!tried) {
                tried = true;
                if (!FabricLoader.getInstance().isModLoaded("shouldersurfing")) {
                    unavailable = true;
                    return;
                }
                Class<?> api =
                        Class.forName(
                                "com.github.exopandora.shouldersurfing.api.client.IShoulderSurfing");
                renderer =
                        api.getMethod("getCrosshairRenderer")
                                .invoke(api.getMethod("getInstance").invoke(null));
                offset = renderer.getClass().getDeclaredField("crosshairOffset");
                if (!offset.trySetAccessible()) throw new IllegalAccessException("offset");
                dynamic = renderer.getClass().getMethod("isCrosshairDynamic");
                obstruction = renderer.getClass().getMethod("isObstructionCrosshairVisible");
                x = offset.getType().getMethod("x");
                y = offset.getType().getMethod("y");
                LOG.info("Following Shoulder Surfing crosshair offsets");
            }
            if (!(boolean) dynamic.invoke(renderer) && !(boolean) obstruction.invoke(renderer))
                return;
            Object pos = offset.get(renderer);
            if (pos == null) return;
            float dx = ((Number) x.invoke(pos)).floatValue(),
                    dy = ((Number) y.invoke(pos)).floatValue();
            if (Float.isFinite(dx)
                    && Float.isFinite(dy)
                    && Math.abs(dx) < g.guiWidth() / 2f
                    && Math.abs(dy) < g.guiHeight() / 2f) g.pose().translate(dx, -dy);
        } catch (ReflectiveOperationException
                | RuntimeException
                | LinkageError
                | ServiceConfigurationError ex) {
            unavailable = true;
            LOG.warn("Shoulder Surfing offset unavailable. Using the middle of the screen.", ex);
        }
    }

    static int alpha(int c, double a) {
        return (c & 0xffffff) | ((int) Math.round(255 * Settings.bound(a, 0, 1)) << 24);
    }

    static void center(GuiGraphicsExtractor g, String text, int cx, int top, int color) {
        var f = Minecraft.getInstance().font;
        g.text(f, text, cx - f.width(text) / 2, top, color, true);
    }

    static void arc(GuiGraphicsExtractor g, int step, boolean left, int color) {
        int frame = step - 1,
                u = (frame % 8) * 48,
                v = (frame / 8) * 102,
                h = step == 48 ? 114 : 102;
        g.blit(
                RenderPipelines.GUI_TEXTURED,
                GAUGE,
                left ? -68 : 20,
                -51,
                left ? u + 48 : u,
                v,
                48,
                h,
                left ? -48 : 48,
                h,
                384,
                768,
                color);
    }

    static void symbol(GuiGraphicsExtractor g, int icon, int color) {
        if (icon == 0 || icon == 1 || icon == 5)
            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    GAUGE,
                    -18,
                    -60,
                    144 + 36 * icon,
                    624,
                    36,
                    26,
                    36,
                    26,
                    384,
                    768,
                    color);
        if (icon == 0 || icon == 2 || icon == 3 || icon == 4)
            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    GAUGE,
                    -18,
                    34,
                    144 + 36 * icon,
                    718,
                    36,
                    26,
                    36,
                    26,
                    384,
                    768,
                    color);
    }

    private static int lastDepth = -1, lastPercent = -1;
    private static String depthLabel, percentLabel;

    static String depthText(double v) {
        int hundredths = (int) Math.round(v * 100);
        if (hundredths != lastDepth) {
            lastDepth = hundredths;
            depthLabel =
                    (hundredths / 100)
                            + (hundredths % 100 < 10 ? ".0" : ".")
                            + (hundredths % 100)
                            + " b";
        }
        return depthLabel;
    }

    static String percentText(double v) {
        int pct = (int) (v * 100);
        if (pct != lastPercent) {
            lastPercent = pct;
            percentLabel = pct + "%";
        }
        return percentLabel;
    }

    static void ring(
            GuiGraphicsExtractor g,
            Reading s,
            double charge,
            double surface,
            int size,
            boolean auto,
            boolean preview) {
        double a = CONFIG.opacity * .01;
        int c = s.color(CONFIG);
        int trident =
                alpha(
                        s.ready(CONFIG)
                                ? CONFIG.ready
                                : !s.wet() ? CONFIG.dry : s.full() ? LIGHT : CONFIG.wait,
                        a);
        int waterC =
                alpha(!s.wet() ? CONFIG.dry : s.ready(CONFIG) ? CONFIG.ready : CONFIG.water, a);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.scale(size / 144f);
            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    GAUGE,
                    -72,
                    -72,
                    0,
                    624,
                    144,
                    144,
                    144,
                    144,
                    384,
                    768,
                    alpha(0xFFFFFF, a));
            int left = (int) Math.round(Settings.bound(charge, 0, 1) * 48);
            int right =
                    (int) Math.round(Settings.bound(CONFIG.depth ? surface : charge, 0, 1) * 48);
            if (left > 0) arc(g, left, true, trident);
            if (right > 0) arc(g, right, false, CONFIG.depth ? waterC : trident);
            if (s.ready(CONFIG)) symbol(g, 0, alpha(CONFIG.ready, a));
            else {
                if (s.full() && s.water()) symbol(g, 1, alpha(CONFIG.wait, a));
                else if (auto) symbol(g, 5, alpha(CONFIG.ready, a));
                symbol(g, s.rain() ? 3 : s.water() ? 2 : 4, waterC);
            }
        } finally {
            pose.popMatrix();
        }
        if (preview) {
            g.fill(-3, 0, 4, 1, LIGHT);
            g.fill(0, -3, 1, 4, LIGHT);
        }
        if (CONFIG.words || s.guarded()) {
            String state = s.guarded() ? "LOW" : CONFIG.words ? s.status(CONFIG) : "AUTO";
            if (auto && CONFIG.words && !s.guarded()) state = "A · " + state;
            center(g, state, 0, size * 5 / 12 + 2, alpha(s.guarded() ? CONFIG.dry : c, a));
        }
    }

    static int lastGoal = Integer.MIN_VALUE;
    static String label;

    static void marker(GuiGraphicsExtractor g, int size, int goal, float current) {
        float error = goal + current;
        boolean aligned = Math.abs(error) <= 2f;
        int glyph = aligned ? 2 : error > 0 ? 0 : 1;
        int y = aligned ? 0 : -Math.round(Math.clamp(error * .42f, -12f, 12f));
        int tint = alpha(aligned ? CONFIG.ready : CONFIG.wait, CONFIG.opacity * .01);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.scale(size / 48f);
            pose.translate(26, y);
            pose.scale(.25f);
            // The symbols share transparent space between the upper and lower icons.
            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    GAUGE,
                    -20,
                    -20,
                    146 + glyph * 44,
                    664,
                    40,
                    40,
                    40,
                    40,
                    384,
                    768,
                    tint);
        } finally {
            pose.popMatrix();
        }
        if (CONFIG.degrees) {
            if (lastGoal != goal) {
                label = goal + "°";
                lastGoal = goal;
            }
            g.text(
                    Minecraft.getInstance().font,
                    label,
                    Math.round(size * .66f) + 1,
                    Math.round(y * size / 48f) - 4,
                    tint,
                    true);
        }
    }

    static float panelScale(int width, int height) {
        return Math.min(
                CONFIG.scale / 100f,
                Math.min((width - 4f) / CONFIG.width, (height - 4f) / panelHeight()));
    }

    static int panelHeight() {
        return CONFIG.depth ? 53 : 38;
    }

    static int panelWidth(int w, int h) {
        return Math.round(CONFIG.width * panelScale(w, h));
    }

    static int panelHeight(int w, int h) {
        return Math.round(panelHeight() * panelScale(w, h));
    }

    static int left(int w, int h) {
        return (int) Math.round(CONFIG.x * (w - panelWidth(w, h)));
    }

    static int top(int w, int h) {
        return (int) Math.round(CONFIG.y * (h - panelHeight(w, h)));
    }

    static void panel(
            GuiGraphicsExtractor g, Reading s, double charge, double surface, boolean auto) {
        var font = Minecraft.getInstance().font;
        int w = CONFIG.width, h = panelHeight(), color = s.color(CONFIG);
        if (CONFIG.back > 0) {
            int bg = alpha(0x081628, CONFIG.back * .01);
            g.fill(1, 0, w - 1, h, bg);
            g.fill(0, 1, 1, h - 1, bg);
            g.fill(w - 1, 1, w, h - 1, bg);
        }
        g.fill(0, 4, 2, h - 4, color);
        g.text(font, auto ? "RIPTIDE  /  AUTO" : "RIPTIDE", 8, 5, LIGHT, true);
        String percent = percentText(charge);
        g.text(font, percent, w - 8 - font.width(percent), 5, SOFT, true);
        bar(g, w, 17, charge, s.full() ? CONFIG.ready : CONFIG.wait);
        if (CONFIG.depth) {
            String d = s.water() ? depthText(s.depth()) : s.rain() ? "Rain" : "Dry";
            g.text(font, "Water depth", 8, 23, SOFT, true);
            g.text(font, d, w - 8 - font.width(d), 23, LIGHT, true);
            bar(g, w, 34, s.water() ? Settings.bound(s.depth() / 1.85, 0, 1) : 0, CONFIG.water);
            int marker = 8 + (int) Math.round((w - 16) * CONFIG.threshold / 185.0);
            g.fill(marker, 33, marker + 1, 38, CONFIG.ready);
        }
        g.text(
                font,
                s.guarded() ? "LOW DURABILITY" : s.status(CONFIG),
                8,
                h - 12,
                s.guarded() ? CONFIG.dry : color,
                true);
    }

    static void bar(GuiGraphicsExtractor g, int w, int top, double val, int color) {
        g.fill(8, top, w - 8, top + 2, 0xCC364B61);
        int fill = (int) Math.round(val * (w - 16));
        if (fill > 0) g.fill(8, top, 8 + fill, top + 2, color);
    }

    static int ringSize() {
        return 2 * Math.round(24 * CONFIG.scale / 100f);
    }

    void draw(GuiGraphicsExtractor g, Reading s, float delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.nanoTime();
        double elapsed = (now - lastFrame) / 1e9;
        lastFrame = now;
        double target = s.surface(CONFIG);
        if (!CONFIG.smooth || elapsed > .1 || s.ready(CONFIG) || !s.wet()) displayDepth = target;
        else displayDepth += (target - displayDepth) * (1 - Math.exp(-elapsed * 24));
        double charge =
                Settings.bound(
                        (s.ticks() + (s.active() && CONFIG.smooth ? Math.min(delta, .99f) : 0))
                                / 10d,
                        0,
                        1);
        var pose = g.pose();
        pose.pushMatrix();
        try {
            boolean level =
                    CONFIG.guide && !s.wet() && Minecraft.getInstance().player.isAutoSpinAttack();
            if (CONFIG.panel && !level) {
                pose.pushMatrix();
                try {
                    pose.translate(left(w, h), top(w, h));
                    pose.scale(panelScale(w, h));
                    panel(g, s, charge, displayDepth, FLIGHT.active());
                } finally {
                    pose.popMatrix();
                }
            }
            if (!CONFIG.panel || CONFIG.guide && (s.water() || level)) {
                pose.translate(w / 2, h / 2);
                anchor(g);
                if (!CONFIG.panel && !level)
                    ring(g, s, charge, displayDepth, ringSize(), FLIGHT.active(), false);
                if (CONFIG.guide && !s.guarded() && (s.water() || level))
                    marker(
                            g,
                            ringSize(),
                            level ? (FLIGHT.returning() ? -CONFIG.glidePitch : 0) : CONFIG.target(),
                            Aim.pitch);
            }
        } finally {
            pose.popMatrix();
        }
    }
}
