package paradise.riptidehud;

import static paradise.riptidehud.Renderer.*;
import static paradise.riptidehud.RiptideHud.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Data changes on ticks. Drawing reuses the strings even at high frame rates. */
final class FlightHud {
    static boolean visible;
    private static final String[] DIR = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final String[] live = {"0.0", "0.0", "0.0", "N  0°", "Level", "0", "0"};
    private static final String[] demo = {
        "78.2", "42.8 b/s", "+4.7 b/s", "NE  43°", "8° down", "1019", "3341"
    };
    private static final int WIDTH = 94;
    private static int height = Integer.MIN_VALUE,
            speed = Integer.MIN_VALUE,
            rise = Integer.MIN_VALUE,
            bearing = -1,
            pitch = 999,
            x = Integer.MIN_VALUE,
            z = Integer.MIN_VALUE;

    static String tenths(int n) {
        long abs = Math.abs((long) n);
        return (n < 0 ? "-" : "") + (abs / 10) + "." + abs % 10;
    }

    static void sample(Minecraft mc) {
        var player = mc.player;
        if (!CONFIG.enabled
                || CONFIG.gaugeMode == 0
                || player == null
                || !player.isAlive()
                || player.isSpectator()
                || (CONFIG.gaugeMode == 1
                        && !FLIGHT.active()
                        && !player.isFallFlying()
                        && !player.isAutoSpinAttack())) {
            visible = false;
            return;
        }
        if (visible && (player.tickCount & 1) == 1) return;
        visible = true;
        // Measure the last tick of actual movement. Gravity still applies against solid ground.
        double dx = player.getX() - player.xo,
                dz = player.getZ() - player.zo,
                vertical = player.getY() - player.yo;
        double distance =
                Math.sqrt(dx * dx + dz * dz + (CONFIG.totalSpeed ? vertical * vertical : 0));
        int a = (int) Math.round(player.getY() * 10), s = (int) Math.round(distance * 200);
        int dy = (int) Math.round(vertical * 200);
        if (a != height) {
            height = a;
            live[0] = tenths(a);
        }
        if (s != speed) {
            speed = s;
            live[1] = tenths(s) + " b/s";
        }
        if (dy != rise) {
            rise = dy;
            live[2] = (rise > 0 ? "+" : "") + tenths(rise) + " b/s";
        }
        if (!CONFIG.navigation) return;
        int b = Math.floorMod(Math.round(player.getYRot()) + 180, 360),
                tilt = Math.round(player.getXRot());
        if (b != bearing) {
            bearing = b;
            live[3] = DIR[((b * 8 + 180) / 360) % 8] + "  " + b + "°";
        }
        if (tilt != pitch) {
            pitch = tilt;
            live[4] = tilt == 0 ? "Level" : Math.abs(tilt) + "° " + (tilt < 0 ? "up" : "down");
        }
        if (CONFIG.coordinates) {
            int bx = player.getBlockX(), bz = player.getBlockZ();
            if (x != bx) {
                x = bx;
                live[5] = Integer.toString(x);
            }
            if (z != bz) {
                z = bz;
                live[6] = Integer.toString(z);
            }
        }
    }

    static int baseHeight(int i) {
        return 6 + 11 * (i == 0 ? (CONFIG.climb ? 3 : 2) : (CONFIG.coordinates ? 4 : 2));
    }

    static float scale() {
        return CONFIG.gaugeScale * .01f;
    }

    static int width() {
        return Math.round(WIDTH * scale());
    }

    static int height(int i) {
        return Math.round(baseHeight(i) * scale());
    }

    static int left(int i, int w) {
        return (int) Math.round((i == 0 ? CONFIG.speedX : CONFIG.navX) * Math.max(0, w - width()));
    }

    static int top(int i, int h) {
        return (int)
                Math.round((i == 0 ? CONFIG.speedY : CONFIG.navY) * Math.max(0, h - height(i)));
    }

    static void move(int i, double x, double y, int w, int h) {
        double u = Settings.bound(x / Math.max(1, w - width()), 0, 1),
                v = Settings.bound(y / Math.max(1, h - height(i)), 0, 1);
        if (i == 0) {
            CONFIG.speedX = u;
            CONFIG.speedY = v;
        } else {
            CONFIG.navX = u;
            CONFIG.navY = v;
        }
    }

    static void draw(GuiGraphicsExtractor g) {
        widget(g, 0, false);
        if (CONFIG.navigation) widget(g, 1, false);
    }

    static void widget(GuiGraphicsExtractor g, int i, boolean preview) {
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(left(i, g.guiWidth()), top(i, g.guiHeight()));
            pose.scale(scale());
            face(g, i, preview);
        } finally {
            pose.popMatrix();
        }
    }

    static void line(GuiGraphicsExtractor g, int i, String key, String value, int color) {
        var f = Minecraft.getInstance().font;
        int y = 5 + 11 * i;
        int left = WIDTH - 5 - f.width(value);
        if (left > 9 + f.width(key)) g.text(f, key, 5, y, 0xFFB9C9C9, true);
        g.text(f, value, Math.max(3, left), y, color, true);
    }

    static void face(GuiGraphicsExtractor g, int i, boolean preview) {
        var v = preview ? demo : live;
        if (CONFIG.back > 0)
            g.fill(0, 0, WIDTH, baseHeight(i), alpha(0x101517, CONFIG.back * .009));
        if (i == 0) {
            line(g, 0, "Height", v[0], LIGHT);
            line(g, 1, CONFIG.totalSpeed ? "Total" : "Speed", v[1], CONFIG.water);
            if (CONFIG.climb)
                line(
                        g,
                        2,
                        "Climb",
                        v[2],
                        preview || rise > 0 ? CONFIG.ready : rise < 0 ? CONFIG.wait : LIGHT);
        } else {
            line(g, 0, "Facing", v[3], CONFIG.water);
            line(g, 1, "Pitch", v[4], LIGHT);
            if (CONFIG.coordinates) {
                line(g, 2, "X", v[5], LIGHT);
                line(g, 3, "Z", v[6], LIGHT);
            }
        }
    }
}
