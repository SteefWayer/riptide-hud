package paradise.riptidehud;

record Reading(
        int ticks,
        double depth,
        boolean water,
        boolean wet,
        double vertical,
        boolean ground,
        boolean active,
        boolean guarded) {
    static final int CHARGE_TICKS = 10;
    static final double DEEP_WATER = 1.55;

    // A client catching up from a slow frame can simulate many ticks in one go.
    // Auto Fly also budgets real time for the server to charge the trident.
    static int automaticCharge(int ticks, long elapsedNanos) {
        int elapsedTicks =
                (int) (Math.clamp(elapsedNanos - 75_000_000L, 0L, 500_000_000L) / 50_000_000L);
        return Math.max(0, Math.min(ticks - 2, elapsedTicks));
    }

    // The client cached the fluid contact before moving. During a normal
    // ascent, that sample can be a whole stroke behind the feet.
    static double afterAscent(double cached, double moved) {
        if (cached <= 0 || moved <= 0 || moved > .4) return cached;
        return Math.max(.001, cached - moved);
    }

    static boolean rise(int ticks, double depth, double vertical) {
        if (depth <= 0) return false;
        if (ticks >= CHARGE_TICKS) return true;
        // Reserve headroom until charge completes, including upward momentum.
        return depth > DEEP_WATER + Math.max(0, vertical - .17) * (CHARGE_TICKS - ticks);
    }

    boolean rain() {
        return wet && !water;
    }

    boolean full() {
        return ticks >= CHARGE_TICKS;
    }

    boolean near(Settings cfg) {
        if (!wet) return false;
        if (!water) return true;
        if (depth <= 0) return false;
        double cutoff = cfg.threshold * .01;
        if (cfg.adaptive) {
            if (ground && depth <= 1.01) return true;
            if (vertical < -.025) return false;
            cutoff = Math.max(cutoff, Math.min(.36, vertical * 1.35));
        }
        return depth <= cutoff + 1e-6;
    }

    boolean ready(Settings cfg) {
        return full() && near(cfg);
    }

    String status(Settings cfg) {
        if (!wet) return "DRY";
        if (!active) return rain() ? "RAIN" : "WATER";
        if (!full()) return "CHARGE";
        return ready(cfg) ? "RELEASE" : vertical < -.025 && cfg.adaptive ? "RISE" : "SWIM UP";
    }

    int color(Settings cfg) {
        return !wet ? cfg.dry : ready(cfg) ? cfg.ready : cfg.wait;
    }

    double surface(Settings cfg) {
        if (!wet) return 0;
        if (near(cfg)) return 1;
        return Settings.bound(
                (1.85 - depth) / (1.85 - Math.min(1.75, cfg.threshold * .01)), .035, .975);
    }
}
