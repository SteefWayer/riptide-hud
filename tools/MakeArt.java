import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;

import javax.imageio.ImageIO;

// Draw the same 48 anti-aliased steps once. In game the left arc shares the right UVs.
class MakeArt {
    static Graphics2D layer(BufferedImage img, int cx, int cy, int color, float width) {
        var g = img.createGraphics();
        g.translate(cx, cy);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(color, true));
        g.setStroke(new BasicStroke(width, 1, 1));
        return g;
    }

    static void line(Graphics2D g, float... pts) {
        Path2D.Float p = new Path2D.Float();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        g.draw(p);
    }

    static void arc(Graphics2D g, int n, boolean marks) {
        g.draw(new Arc2D.Float(-50, -50, 100, 100, -60, 120 * n / 48f, Arc2D.OPEN));
        if (n == 48 && marks) {
            g.setStroke(new BasicStroke(2.5f, 1, 1));
            for (int i = 0; i < 3; i++) {
                line(g, 59, -1, 65, -1);
                g.rotate(Math.PI / 6);
            }
        }
        g.dispose();
    }

    public static void main(String[] args) throws Exception {
        var img = new BufferedImage(384, 768, BufferedImage.TYPE_INT_ARGB);
        for (int n = 0; n < 48; n++)
            arc(layer(img, n % 8 * 48 - 20, n / 8 * 102 + 51, -1, 5.2f), n + 1, true);
        for (int side : new int[] {1, -1}) {
            var g = layer(img, 72, 696, 0xBF051024, 8f);
            g.scale(side, 1);
            arc(g, 48, false);
            g = layer(img, 72, 696, 0x8C829AB3, 5.2f);
            g.scale(side, 1);
            arc(g, 48, true);
        }
        for (int i = 0; i < 6; i++) {
            var g =
                    layer(
                            img,
                            162 + i * 36,
                            684,
                            -1,
                            i == 0 ? 5.2f : i == 4 ? 4f : i == 5 || i == 3 ? 3.5f : 3.2f);
            switch (i) {
                case 0 -> {
                    line(g, -8, -47, 0, -55, 8, -47);
                    line(g, -8, 55, 0, 47, 8, 55);
                }
                case 1 -> line(g, -9, -45, 0, -54, 9, -45);
                case 2 -> line(g, -10, 50, -5, 47, 0, 50, 5, 47, 10, 50);
                case 3 -> {
                    for (int j = -1; j <= 1; j++) line(g, j * 8 - 2, 54, j * 8 + 2, 46);
                }
                case 4 -> {
                    line(g, -6, 44, 6, 56);
                    line(g, 6, 44, -6, 56);
                }
                case 5 -> line(g, -11, -51, -4, -48, 0, -42, 4, -48, 11, -51);
            }
            g.dispose();
        }
        // Pitch markers share the existing atlas. A black keyline is visible on snow.
        for (int glyph = 0; glyph < 3; glyph++) {
            for (int weight = 0; weight < 2; weight++) {
                var g =
                        layer(
                                img,
                                166 + 44 * glyph,
                                684,
                                weight == 0 ? 0xDD151518 : -1,
                                weight == 0 ? 11.2f : 5.4f);
                if (glyph == 2) line(g, -10, 0, 0, -10, 10, 0, 0, 10, -10, 0);
                else {
                    if (glyph == 1) g.scale(1, -1);
                    line(g, -12, 5, 0, -6, 12, 5);
                }
                g.dispose();
            }
        }
        ImageIO.write(
                img,
                "png",
                new File("src/main/resources/assets/riptidehud/textures/gui/gauge.png"));
    }
}
