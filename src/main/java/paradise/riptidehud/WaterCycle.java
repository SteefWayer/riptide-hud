package paradise.riptidehud;

/** Require a sustained exit from the water before another automatic water launch. */
final class WaterCycle {
    private static final int EXIT_TICKS = 6;
    private static final int MAX_SUBMERGED_TICKS = 24;
    private boolean waitingForExit;
    private int dryTicks;
    private int submergedTicks;

    boolean waitingForExit() {
        return waitingForExit;
    }

    void reset() {
        waitingForExit = false;
        dryTicks = 0;
        submergedTicks = 0;
    }

    void launched() {
        reset();
        waitingForExit = true;
    }

    boolean stuckAfterLaunch(boolean inWater) {
        if (!waitingForExit) return false;
        if (!inWater) {
            if (++dryTicks >= EXIT_TICKS) reset();
            return false;
        }
        dryTicks = 0;
        return ++submergedTicks > MAX_SUBMERGED_TICKS;
    }
}
