package paradise.riptidehud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ReadingTest {
    private final Settings settings = new Settings(java.nio.file.Path.of("unused"));

    @Test
    void autoFlyWaitsForBothTheClientAndRealTime() {
        assertEquals(0, Reading.automaticCharge(0, 0));
        assertEquals(10, Reading.automaticCharge(12, 575_000_000L));
        assertTrue(Reading.automaticCharge(15, 370_000_000L) < 10);
        assertTrue(Reading.automaticCharge(11, 800_000_000L) < 10);
    }

    @Test
    void ascentCorrectsStaleContactButIgnoresTeleports() {
        assertEquals(.14, Reading.afterAscent(.25, .11), 1e-8);
        assertEquals(0, Reading.afterAscent(0, .15));
        assertEquals(.25, Reading.afterAscent(.25, -.11));
        assertEquals(.001, Reading.afterAscent(.12, .15));
        assertEquals(.87, Reading.afterAscent(.87, 5));
    }

    @Test
    void shallowWaterRequiresAFullChargeBeforeSwimming() {
        for (int ticks = 0; ticks < 10; ticks++) {
            assertFalse(Reading.rise(ticks, .22, 0));
            assertFalse(Reading.rise(ticks, 1.54, .12));
            assertTrue(Reading.rise(ticks, 2, .12));
            assertFalse(
                    new Reading(ticks, .05, true, true, .2, false, true, false).ready(settings));
        }
        assertTrue(Reading.rise(10, .47, -.02));
        assertFalse(Reading.rise(14, 0, .03));
    }

    @Test
    void rainAllowsReleaseAndDryAirDoesNot() {
        Reading rain = new Reading(10, 0, false, true, 0, false, true, false);
        assertTrue(rain.rain());
        assertTrue(rain.ready(settings));
        assertEquals("RELEASE", rain.status(settings));
        assertFalse(new Reading(11, 0, false, false, -.1, false, true, false).ready(settings));
    }

    @Test
    void adaptiveReleaseAccountsForVerticalMotionAndShallowGround() {
        assertFalse(new Reading(40, .4, true, true, .2, false, true, false).ready(settings));
        assertFalse(new Reading(20, .10, true, true, -.1, false, true, false).ready(settings));
        assertTrue(new Reading(10, .12, true, true, .08, false, true, false).ready(settings));
        assertTrue(new Reading(11, .8, true, true, 0, true, true, false).ready(settings));
    }

    @Test
    void fixedDepthIncludesTheThreshold() {
        settings.adaptive = false;
        assertFalse(new Reading(10, .19, true, true, .2, false, true, false).ready(settings));
        assertTrue(new Reading(10, .18, true, true, .2, false, true, false).ready(settings));
    }
}
