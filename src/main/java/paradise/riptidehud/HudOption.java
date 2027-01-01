package paradise.riptidehud;

import static paradise.riptidehud.Settings.on;

import java.util.Locale;

/** The same setting drives the row label, current value and hover text. */
enum HudOption {
    SHOW_HUD("Show HUD", "Hides the display. Your assist settings stay active."),
    LAYOUT("Layout", "Choose a crosshair ring or the movable panel."),
    VISIBILITY("Visibility", "Show when charging or whenever you hold Riptide."),
    DEPTH("Depth gauge", "Right arc shows surface proximity. Off mirrors charge."),
    STATUS("Status text", "Adds a short prompt below the ring."),

    SCALE("HUD size", "Scales the ring and panel with your GUI."),
    OPACITY("Ring opacity", "Adjusts the ring and its symbols."),
    SMOOTH("Smooth motion", "Interpolates gauges. The release cue stays immediate."),
    WIDTH_OR_FOLLOW("Follow shoulder", "Track Shoulder Surfing's moving crosshair when available."),
    BACKDROP("Panel backdrop", "Changes the panel and gauge background opacity."),

    READY_COLOR("Ready", "Six RGB hex digits. Click the color square to cycle."),
    CHARGE_COLOR("Charging", "Six RGB hex digits. Click the color square to cycle."),
    DRY_COLOR("Dry", "Six RGB hex digits. Click the color square to cycle."),
    WATER_COLOR("Water", "Six RGB hex digits. Click the color square to cycle."),
    RESET_COLORS("Reset colors", "Restores the four default colors."),

    THRESHOLD("Water depth", "Depth above your feet for the release cue. Lower means later."),
    ADAPTIVE("Adaptive cue", "Favors rising and accounts for shallow ground and fast ascents."),
    INTERVAL("Launch delay", "Wait between boosts. Auto Fly waits out the spin."),
    DURABILITY("Wear limit", "Pauses assists when gear is near breaking."),
    DETECTION("Detection", "Detects water and rain. Dry air cannot launch."),

    LAUNCH("Auto launch", "Hold Use to charge. Releases at the surface or in rain."),
    SWIM("Swim up", "Swims up with a charged trident. Waits near the surface until ready."),
    EQUIP("Equip Elytra", "Swaps in inventory wings. Replaced armor stays in your bag."),
    DEPLOY("Deploy Elytra", "Opens equipped wings after Riptide once airborne."),
    GLIDE_PITCH(
            "Glide pitch",
            "Downward angle after a water launch. Choose Water + glide in Aim to use it."),
    START_FLIGHT(
            "Auto Fly",
            "Main-hand Riptide and wings. Sneaking, landing on land or using a rocket stops Auto"
                    + " Fly."),

    GUIDE(
            "Aim guide",
            "Follow the arrow to line up your launch. A diamond means aligned. Follow the return"
                    + " cue after launch."),
    PRESET("Preset", "Choose a launch angle."),
    CUSTOM_PITCH("Custom pitch", "Set an angle above the horizon. Changing this selects Custom."),
    ANGLE("Show degrees", "Shows the suggested angle beside the arrow. Zero means level."),
    AUTO_AIM(
            "Auto aim",
            "Water + glide tilts down after a water launch. Water only leaves the glide to you."
                    + " Rain alone never steers."),
    TURN_SPEED("Turn speed", "Maximum pitch change each tick. Slower turns can delay launch."),

    GAUGES(
            "Flight HUD",
            "Flying shows gauges during Auto Fly, Riptide spins and Elytra glides. Height is your Y"
                    + " level."),
    SPEED(
            "Speed",
            "Blocks per second. Horizontal ignores climbing and falling. Total includes both."),
    CLIMB(
            "Vertical speed",
            "Climb shows your vertical speed. Negative values mean you are descending."),
    NAVIGATION(
            "Navigation",
            "A separate compass shows heading and pitch. Drag it anywhere with Move HUD."),
    COORDINATES(
            "Show X and Z",
            "Adds block coordinates to navigation. Leave off to hide your location."),
    GAUGE_SIZE(
            "Gauge size",
            "Resizes both instruments independently of the crosshair. The HUD follows GUI scale.");

    private final String label;
    private final String hint;

    HudOption(String label, String hint) {
        this.label = label;
        this.hint = hint;
    }

    String label(Settings cfg) {
        return this == WIDTH_OR_FOLLOW && cfg.panel ? "Panel width" : label;
    }

    String help(Settings cfg) {
        if (this == WIDTH_OR_FOLLOW && cfg.panel) return "Adjusts the panel width before scaling.";
        if (this == PRESET)
            return switch (cfg.aimMode) {
                case 0 -> "30° up balances forward speed and lift. Level out after launch.";
                case 1 -> "10° up keeps most of the boost forward. Use over clear water.";
                case 2 ->
                        "75° up trades speed for height. Level out as the Elytra opens. Check"
                                + " overhead first.";
                default -> "Use your own launch angle. The steering and guide use the same target.";
            };
        return hint;
    }

    boolean adjustable(Settings cfg) {
        return switch (this) {
            case SCALE,
                    OPACITY,
                    BACKDROP,
                    THRESHOLD,
                    INTERVAL,
                    DURABILITY,
                    GLIDE_PITCH,
                    CUSTOM_PITCH,
                    TURN_SPEED,
                    GAUGE_SIZE ->
                    true;
            case WIDTH_OR_FOLLOW -> cfg.panel;
            default -> false;
        };
    }

    String value(Settings cfg) {
        return switch (this) {
            case SHOW_HUD -> on(cfg.enabled);
            case LAYOUT -> cfg.panel ? "Panel" : "Ring";
            case VISIBILITY -> cfg.chargeOnly ? "Charging" : "Holding";
            case DEPTH -> on(cfg.depth);
            case STATUS -> on(cfg.words);
            case SCALE -> cfg.scale + "%";
            case OPACITY -> cfg.opacity + "%";
            case SMOOTH -> on(cfg.smooth);
            case WIDTH_OR_FOLLOW -> cfg.panel ? cfg.width + " px" : on(cfg.follow);
            case BACKDROP -> cfg.back + "%";
            case READY_COLOR -> "";
            case CHARGE_COLOR -> "";
            case DRY_COLOR -> "";
            case WATER_COLOR -> "";
            case RESET_COLORS -> "Reset";
            case THRESHOLD -> String.format(Locale.ROOT, "%.2f", cfg.threshold * .01) + " b";
            case ADAPTIVE -> on(cfg.adaptive);
            case INTERVAL -> cfg.interval + " ticks";
            case DURABILITY -> cfg.guard + " uses";
            case DETECTION -> "Automatic";
            case LAUNCH -> on(cfg.launch);
            case SWIM -> on(cfg.swim);
            case EQUIP -> on(cfg.equip);
            case DEPLOY -> on(cfg.glide);
            case GLIDE_PITCH -> cfg.glidePitch == 0 ? "Level" : cfg.glidePitch + "° down";
            case START_FLIGHT -> "Start";
            case GUIDE -> on(cfg.guide);
            case PRESET -> Settings.GOALS[cfg.aimMode] + " " + cfg.target() + "°";
            case CUSTOM_PITCH -> cfg.customPitch + "°";
            case ANGLE -> on(cfg.degrees);
            case AUTO_AIM -> cfg.steering();
            case TURN_SPEED -> cfg.turnStep + "° / tick";
            case GAUGES -> Settings.GAUGES[cfg.gaugeMode];
            case SPEED -> cfg.totalSpeed ? "Total" : "Horizontal";
            case CLIMB -> on(cfg.climb);
            case NAVIGATION -> on(cfg.navigation);
            case COORDINATES -> on(cfg.coordinates);
            case GAUGE_SIZE -> cfg.gaugeScale + "%";
        };
    }
}
