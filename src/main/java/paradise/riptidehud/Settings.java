package paradise.riptidehud;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

final class Settings {
    private static final Logger LOG = LoggerFactory.getLogger("RiptideHUD");
    final Path file;
    boolean enabled = true;
    boolean panel = false;
    boolean chargeOnly = true;
    boolean depth = true;
    boolean follow = true;
    boolean smooth = true;
    boolean words = false;
    boolean adaptive = true;

    // Auto Fly itself only lives for the current session.
    boolean launch = false;
    boolean swim = false;
    boolean equip = false;
    boolean glide = false;
    boolean classic = false;
    boolean guide = true;
    boolean autoPitch = false;
    boolean degrees = false;

    boolean returnAim = true;
    boolean totalSpeed = false;
    boolean climb = true;
    boolean navigation = true;
    boolean coordinates = false;
    int glidePitch = 8;
    int gaugeMode = 1;
    int gaugeScale = 90;
    double speedX = .02;
    double speedY = .44;
    double navX = .98;
    double navY = .50;
    static final String[] GAUGES = {"Off", "Flying", "Always"};

    String steering() {
        return !autoPitch ? "Off" : returnAim ? "Water + glide" : "Water only";
    }

    void cycleSteering(int direction) {
        int current = !autoPitch ? 0 : returnAim ? 1 : 2;
        int next = Math.floorMod(current + direction, 3);
        autoPitch = next != 0;
        returnAim = next != 2;
    }

    int aimMode = 0;
    int customPitch = 35;
    int turnStep = 10;
    static final String[] GOALS = {"Balanced", "Speed", "Distance", "Custom"};

    int target() {
        return switch (aimMode) {
            case 0 -> 30;
            case 1 -> 10;
            case 2 -> 75;
            default -> customPitch;
        };
    }

    int scale = 100;
    int opacity = 100;
    int width = 170;
    int back = 75;
    int threshold = 18;
    int interval = 20;
    int guard = 5;
    int ready = 0xFF61F8BB;
    int wait = 0xFFFFC45B;
    int dry = 0xFFFF6B84;
    int water = 0xFF56DFFF;
    double x = .5;
    double y = .68;

    Settings(Path path) {
        file = path;
    }

    void disable() {
        launch = swim = equip = glide = autoPitch = false;
    }

    String toggle(String name) {
        return switch (name) {
            case "display" -> "HUD " + on(enabled = !enabled);
            case "style" -> (panel = !panel) ? "Panel" : "Ring";
            case "launch" -> "Auto launch " + on(launch = !launch);
            case "swim" -> "Swim up " + on(swim = !swim);
            case "equip" -> "Elytra equip " + on(equip = !equip);
            case "glide" -> "Deploy Elytra " + on(glide = !glide);
            case "guide" -> "Aim guide " + on(guide = !guide);
            case "pitch" -> {
                autoPitch = !autoPitch;
                yield "Auto aim  " + steering();
            }
            case "gauges" -> {
                gaugeMode = (gaugeMode + 1) % 3;
                yield "Flight HUD  " + GAUGES[gaugeMode];
            }
            case "return" -> "Glide return " + on(returnAim = !returnAim);
            case "goal" -> {
                aimMode = (aimMode + 1) % 4;
                yield GOALS[aimMode] + "  " + target() + "° up";
            }
            default -> "";
        };
    }

    static String on(boolean b) {
        return b ? "On" : "Off";
    }

    static String rgb(int c) {
        return String.format(Locale.ROOT, "%06X", c & 0xffffff);
    }

    static int parse(String value, int d) {
        return value != null && value.matches("#?[0-9a-fA-F]{6}")
                ? 0xff000000 | Integer.parseInt(value.replace("#", ""), 16)
                : d;
    }

    static double bound(double x, double low, double high) {
        return Double.isFinite(x) ? Math.max(low, Math.min(x, high)) : low;
    }

    static double num(Properties properties, String key, double fallback, double min, double max) {
        try {
            double value = Double.parseDouble(properties.getProperty(key, ""));
            return Double.isFinite(value) ? bound(value, min, max) : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static boolean bool(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        return fallback;
    }

    static Settings load(Path file) {
        Settings settings = new Settings(file);
        Properties properties = new Properties();
        if (!Files.exists(file)) return settings;
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException | IllegalArgumentException | SecurityException ex) {
            LOG.warn("Cannot read {}. Using defaults.", file, ex);
            return settings;
        }
        settings.enabled = bool(properties, "enabled", true);
        settings.panel = bool(properties, "panel", false);
        settings.chargeOnly = bool(properties, "chargeOnly", true);
        settings.depth = bool(properties, "showDepth", true);
        settings.follow = bool(properties, "follow", true);
        settings.smooth = bool(properties, "smooth", true);
        settings.words = bool(properties, "words", false);
        settings.adaptive = bool(properties, "adaptive", true);
        settings.launch = bool(properties, "launch", false);
        settings.swim = bool(properties, "swim", false);
        settings.equip = bool(properties, "equip", false);
        settings.glide = bool(properties, "glide", false);
        settings.classic = bool(properties, "classic", false);
        settings.guide = bool(properties, "guide", true);
        settings.autoPitch = bool(properties, "autoPitch", false);
        settings.degrees = bool(properties, "degrees", false);
        settings.aimMode = (int) num(properties, "aimMode", 0, 0, 3);
        settings.customPitch = (int) num(properties, "customPitch", 35, 1, 90);
        settings.turnStep = (int) num(properties, "turnStep", 10, 3, 18);
        settings.returnAim = bool(properties, "returnAim", true);
        settings.glidePitch = (int) num(properties, "glidePitch", 8, 0, 25);
        settings.gaugeMode = (int) num(properties, "gaugeMode", 1, 0, 2);
        settings.gaugeScale = (int) num(properties, "gaugeScale", 90, 70, 160);
        settings.climb = bool(properties, "climb", true);
        settings.navigation = bool(properties, "navigation", true);
        settings.coordinates = bool(properties, "coordinates", false);
        settings.totalSpeed = bool(properties, "totalSpeed", false);
        settings.speedX = num(properties, "speedX", settings.speedX, 0, 1);
        settings.speedY = num(properties, "speedY", settings.speedY, 0, 1);
        settings.navX = num(properties, "navX", settings.navX, 0, 1);
        settings.navY = num(properties, "navY", settings.navY, 0, 1);
        settings.x = num(properties, "x", settings.x, 0, 1);
        settings.y = num(properties, "y", settings.y, 0, 1);
        settings.threshold = (int) Math.round(num(properties, "threshold", .18, .03, 1.8) * 100);
        settings.width = (int) num(properties, "width", 170, 150, 230);
        settings.scale = (int) num(properties, "scale", 100, 70, 180);
        settings.back = (int) Math.round(num(properties, "opacity", 190, 0, 255) * 100 / 255);
        settings.opacity = (int) num(properties, "ringOpacity", 100, 20, 100);
        settings.interval = (int) num(properties, "interval", 20, 10, 60);
        settings.guard = (int) num(properties, "guard", 5, 1, 50);
        settings.ready = parse(properties.getProperty("ready"), settings.ready);
        settings.wait = parse(properties.getProperty("wait"), settings.wait);
        settings.dry = parse(properties.getProperty("dry"), settings.dry);
        settings.water = parse(properties.getProperty("water"), settings.water);
        return settings;
    }

    boolean save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", String.valueOf(enabled));
        properties.setProperty("panel", String.valueOf(panel));
        properties.setProperty("chargeOnly", String.valueOf(chargeOnly));
        properties.setProperty("showDepth", String.valueOf(depth));
        properties.setProperty("follow", String.valueOf(follow));
        properties.setProperty("smooth", String.valueOf(smooth));
        properties.setProperty("words", String.valueOf(words));
        properties.setProperty("adaptive", String.valueOf(adaptive));
        properties.setProperty("launch", String.valueOf(launch));
        properties.setProperty("swim", String.valueOf(swim));
        properties.setProperty("equip", String.valueOf(equip));
        properties.setProperty("glide", String.valueOf(glide));
        properties.setProperty("classic", String.valueOf(classic));
        properties.setProperty("guide", String.valueOf(guide));
        properties.setProperty("autoPitch", String.valueOf(autoPitch));
        properties.setProperty("degrees", String.valueOf(degrees));
        properties.setProperty("aimMode", String.valueOf(aimMode));
        properties.setProperty("customPitch", String.valueOf(customPitch));
        properties.setProperty("turnStep", String.valueOf(turnStep));
        properties.setProperty("returnAim", String.valueOf(returnAim));
        properties.setProperty("glidePitch", String.valueOf(glidePitch));
        properties.setProperty("gaugeMode", String.valueOf(gaugeMode));
        properties.setProperty("gaugeScale", String.valueOf(gaugeScale));
        properties.setProperty("climb", String.valueOf(climb));
        properties.setProperty("navigation", String.valueOf(navigation));
        properties.setProperty("coordinates", String.valueOf(coordinates));
        properties.setProperty("totalSpeed", String.valueOf(totalSpeed));
        properties.setProperty("speedX", String.valueOf(speedX));
        properties.setProperty("speedY", String.valueOf(speedY));
        properties.setProperty("navX", String.valueOf(navX));
        properties.setProperty("navY", String.valueOf(navY));
        properties.setProperty("x", String.valueOf(x));
        properties.setProperty("y", String.valueOf(y));
        properties.setProperty("width", String.valueOf(width));
        properties.setProperty("threshold", "" + threshold / 100d);
        properties.setProperty("opacity", "" + Math.round(back * 255 / 100d));
        properties.setProperty("ringOpacity", String.valueOf(opacity));
        properties.setProperty("scale", String.valueOf(scale));
        properties.setProperty("interval", String.valueOf(interval));
        properties.setProperty("guard", String.valueOf(guard));
        properties.setProperty("ready", rgb(ready));
        properties.setProperty("wait", rgb(wait));
        properties.setProperty("dry", rgb(dry));
        properties.setProperty("water", rgb(water));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(temporary)) {
                properties.store(out, "Riptide HUD 2.2 - Auto Fly is never saved");
            }
            try {
                Files.move(
                        temporary,
                        file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException | SecurityException ex) {
            LOG.error("Could not save {}", file, ex);
            return false;
        }
    }
}
