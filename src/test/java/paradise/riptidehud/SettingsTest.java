package paradise.riptidehud;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

class SettingsTest {
    @TempDir Path temp;

    private Path file() {
        return temp.resolve("riptidehud.properties");
    }

    @Test
    void firstRunRequiresExplicitOptIn() {
        Settings s = Settings.load(file());
        assertFalse(s.launch || s.swim || s.equip || s.glide || s.autoPitch);
        assertFalse(s.panel || s.classic || s.degrees || s.coordinates);
        assertTrue(s.guide && s.returnAim);
        assertEquals(30, s.target());
        assertEquals(8, s.glidePitch);
        assertEquals(1, s.gaugeMode);
        assertEquals(90, s.gaugeScale);
    }

    @Test
    void steeringCyclesInBothDirections() {
        Settings s = Settings.load(file());
        assertEquals("Off", s.steering());
        s.cycleSteering(1);
        assertEquals("Water + glide", s.steering());
        s.cycleSteering(1);
        assertEquals("Water only", s.steering());
        s.cycleSteering(1);
        assertEquals("Off", s.steering());
        s.cycleSteering(-1);
        assertEquals("Water only", s.steering());
        s.disable();
        assertFalse(s.autoPitch);
    }

    @Test
    void shortcutsKeepTheChosenReturnMode() {
        Settings s = Settings.load(file());
        s.toggle("pitch");
        assertEquals("Water + glide", s.steering());
        s.toggle("return");
        assertEquals("Water only", s.steering());
        for (int expected : new int[] {2, 0, 1}) {
            s.toggle("gauges");
            assertEquals(expected, s.gaugeMode);
        }
    }

    @Test
    void presetsAndCustomPitchSurviveReload() {
        Settings s = Settings.load(file());
        s.toggle("goal");
        assertEquals(10, s.target());
        s.toggle("goal");
        assertEquals(75, s.target());
        s.toggle("goal");
        s.customPitch = 61;
        s.classic = true;
        s.degrees = true;
        s.autoPitch = true;
        s.guide = false;
        s.turnStep = 7;
        assertTrue(s.save());
        Settings saved = Settings.load(file());
        assertEquals(61, saved.target());
        assertTrue(saved.classic && saved.degrees && saved.autoPitch && !saved.guide);
        assertEquals(7, saved.turnStep);
    }

    @Test
    void savesIndependentPositionsAndExistingSettings() {
        Settings s = Settings.load(file());
        s.speedX = .84;
        s.speedY = .12;
        s.navX = .4;
        s.navY = .7;
        s.gaugeScale = 125;
        s.coordinates = true;
        s.climb = false;
        s.navigation = false;
        s.totalSpeed = true;
        s.glidePitch = 13;
        s.gaugeMode = 2;
        s.autoPitch = true;
        s.returnAim = false;
        s.x = .3;
        s.y = .2;
        s.equip = true;
        s.width = 203;
        s.scale = 140;
        s.ready = 0xFF112233;
        s.adaptive = false;
        assertTrue(s.save());
        Settings saved = Settings.load(file());
        assertArrayEquals(
                new double[] {.84, .12, .4, .7, .3, .2},
                new double[] {
                    saved.speedX, saved.speedY, saved.navX, saved.navY, saved.x, saved.y
                });
        assertEquals(125, saved.gaugeScale);
        assertTrue(saved.coordinates && !saved.climb && !saved.navigation && saved.totalSpeed);
        assertEquals(2, saved.gaugeMode);
        assertEquals("Water only", saved.steering());
        assertEquals(13, saved.glidePitch);
        assertTrue(saved.equip && !saved.adaptive);
        assertEquals(203, saved.width);
        assertEquals(140, saved.scale);
        assertEquals(0xff112233, saved.ready);
    }

    @Test
    void legacyPropertiesStillLoad() throws IOException {
        Files.writeString(
                file(),
                """
                chargeOnly=false
                panel=true
                ready=EA901A
                scale=150
                """);
        Settings s = Settings.load(file());
        assertTrue(!s.chargeOnly && s.panel && s.guide && !s.autoPitch && !s.classic);
        assertEquals(0xffea901a, s.ready);
        assertEquals(150, s.scale);
    }

    @Test
    void invalidPropertiesFallBackOrClampToBounds() throws IOException {
        Files.writeString(
                file(),
                """
                scale=-6
                threshold=NaN
                ready=broken
                x=1.5
                opacity=255
                navX=NaN
                navY=-1
                speedX=3
                speedY=Infinity
                glidePitch=55
                gaugeMode=-7
                gaugeScale=200
                guide=invalid
                """);
        Settings s = Settings.load(file());
        assertTrue(s.guide);
        assertEquals(70, s.scale);
        assertEquals(18, s.threshold);
        assertEquals(0xff61f8bb, s.ready);
        assertEquals(100, s.back);
        assertEquals(25, s.glidePitch);
        assertEquals(0, s.gaugeMode);
        assertEquals(160, s.gaugeScale);
        assertArrayEquals(
                new double[] {1, .98, 0, 1, .44},
                new double[] {s.x, s.navX, s.navY, s.speedX, s.speedY});
    }

    @Test
    void menuDescribesTheSelectedHudLayout() {
        Settings s = Settings.load(file());
        for (HudOption option : HudOption.values()) {
            assertFalse(option.label(s).isBlank(), option.name());
            assertFalse(option.help(s).isBlank(), option.name());
            assertNotNull(option.value(s), option.name());
        }
        HudOption control = HudOption.WIDTH_OR_FOLLOW;
        assertFalse(control.adjustable(s));
        assertEquals("Follow shoulder", control.label(s));
        s.panel = true;
        assertTrue(control.adjustable(s));
        assertEquals("Panel width", control.label(s));
        assertEquals("170 px", control.value(s));
    }
}
