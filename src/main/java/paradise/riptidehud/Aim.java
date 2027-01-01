package paradise.riptidehud;

import static paradise.riptidehud.RiptideHud.*;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;

import java.lang.reflect.Method;
import java.util.ServiceConfigurationError;

/** Sampled on client ticks. No camera hooks or server-side changes. */
final class Aim {
    private static boolean tried, unavailable;
    private static Object api;
    private static Method isShoulderSurfing, isFreeLooking, getCamera, getPitch, setPitch;
    static float pitch;
    static boolean steered;

    private static void fallback(Throwable ex) {
        unavailable = true;
        LOG.warn("Cannot access Shoulder Surfing camera. Shoulder steering paused.", ex);
    }

    static boolean update(LocalPlayer player, boolean steer) {
        return apply(player, steer, -CONFIG.target());
    }

    static boolean glide(LocalPlayer player) {
        return apply(player, true, CONFIG.glidePitch);
    }

    private static boolean apply(LocalPlayer player, boolean steer, float target) {
        if (steer) steered = false;
        pitch = player.getXRot();
        if (unavailable) return false;
        try {
            if (!tried) {
                tried = true;
                if (FabricLoader.getInstance().isModLoaded("shouldersurfing")) {
                    Class<?> type =
                            Class.forName(
                                    "com.github.exopandora.shouldersurfing.api.client.IShoulderSurfing");
                    api = type.getMethod("getInstance").invoke(null);
                    isShoulderSurfing = type.getMethod("isShoulderSurfing");
                    isFreeLooking = type.getMethod("isFreeLooking");
                    getCamera = type.getMethod("getCamera");
                    getPitch = getCamera.getReturnType().getMethod("getXRot");
                    setPitch = getCamera.getReturnType().getMethod("setXRot", float.class);
                }
            }
            Object camera = null;
            if (api != null && (boolean) isShoulderSurfing.invoke(api)) {
                if ((boolean) isFreeLooking.invoke(api)) return false;
                camera = getCamera.invoke(api);
                pitch = (float) getPitch.invoke(camera);
            }
            if (!steer || !Float.isFinite(pitch)) return false;
            float diff = target - pitch;
            pitch += Math.clamp(diff, -CONFIG.turnStep, CONFIG.turnStep);
            if (camera != null) setPitch.invoke(camera, pitch);
            player.setXRot(pitch);
            steered = true;
            return Math.abs(pitch - target) > .01f;
        } catch (ReflectiveOperationException
                | RuntimeException
                | LinkageError
                | ServiceConfigurationError ex) {
            fallback(ex);
            return false;
        }
    }
}
