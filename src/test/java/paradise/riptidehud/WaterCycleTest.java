package paradise.riptidehud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WaterCycleTest {
    private final WaterCycle cycle = new WaterCycle();

    @Test
    void aSingleDryTickDoesNotRearmTheLaunch() {
        cycle.launched();
        for (int i = 0; i < 5; i++) assertFalse(cycle.stuckAfterLaunch(false));
        cycle.stuckAfterLaunch(true);
        assertTrue(cycle.waitingForExit());
        for (int i = 0; i < 5; i++) cycle.stuckAfterLaunch(false);
        assertTrue(cycle.waitingForExit());
        cycle.stuckAfterLaunch(false);
        assertFalse(cycle.waitingForExit());
    }

    @Test
    void submergedTimeoutOnlyAppliesAfterLaunching() {
        for (int i = 0; i < 50; i++) assertFalse(cycle.stuckAfterLaunch(true));
        cycle.launched();
        for (int i = 0; i < 24; i++) assertFalse(cycle.stuckAfterLaunch(true));
        assertTrue(cycle.stuckAfterLaunch(true));
        cycle.reset();
        assertFalse(cycle.waitingForExit());
        assertFalse(cycle.stuckAfterLaunch(true));
    }
}
