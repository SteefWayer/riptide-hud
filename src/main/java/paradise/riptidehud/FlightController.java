package paradise.riptidehud;

import static paradise.riptidehud.ElytraEquipment.hasWings;
import static paradise.riptidehud.RiptideHud.LOG;
import static paradise.riptidehud.RiptideHud.message;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** One running flight session. A player change clears temporary input and charge state. */
final class FlightController {
    private static final int DEPLOY_WINDOW = 48;
    private static final int DEPLOY_RETRY = 8;
    private static final int AIM_WINDOW = 60;
    private static final int CHARGE_TIMEOUT = 160;

    private final Settings settings;
    private final WaterCycle cycle = new WaterCycle();
    private LocalPlayer owner;
    private Reading reading;
    private boolean autoFly;
    private boolean blocked;
    private boolean jumpHeld;
    private boolean useHeld;
    private boolean leftLand;
    private boolean equipTried;

    // Trident state and obstruction detection.
    private boolean startedCharge;
    private boolean startedInWater;
    private boolean wasUsing;
    private boolean wasSpinning;
    private long chargeStarted;
    private int cooldown;
    private int chargeTicks;
    private int recentChargeTicks;
    private int lostContacts;
    private int stalledTicks;
    private double lastRiseY;

    // Wing deployment and pitch transition are independent after a launch.
    private int glideWindow;
    private int deployCooldown;
    private int returnTicks;
    private boolean returning;
    private boolean turning;
    private boolean aiming;

    FlightController(Settings settings) {
        this.settings = settings;
    }

    boolean active() {
        return autoFly;
    }

    boolean ownsFlight(net.minecraft.world.entity.player.Player player) {
        return autoFly && owner == player;
    }

    boolean returning() {
        return returning;
    }

    Reading reading() {
        return reading;
    }

    void allowRetry() {
        blocked = false;
    }

    void onError(Minecraft mc, Throwable err) {
        releaseInputs(mc);
        if (!blocked)
            LOG.error("Assist paused after an error. Reopen Riptide settings to retry.", err);
        blocked = true;
        reset();
        settings.disable();
        message("Assists stopped. Check latest.log");
    }

    void reset() {
        leftLand = returning = false;
        returnTicks = 0;
        boolean cancel = startedCharge;
        autoFly = startedCharge = wasSpinning = wasUsing = equipTried = false;
        glideWindow = cooldown = deployCooldown = chargeTicks = recentChargeTicks = 0;
        reading = null;
        cycle.reset();
        startedInWater = false;
        lostContacts = stalledTicks = 0;
        if (!cancel) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null
                || player != owner
                || !player.isAlive()
                || mc.getConnection() != player.connection
                || mc.options.keyUse.isDown()
                || !player.isUsingItem()
                || player.getUsedItemHand() != InteractionHand.MAIN_HAND
                || player.getUseItem().getItem() != Items.TRIDENT) return;
        // Releasing Use fires a charged trident. Cancel like a normal scroll away and back
        // without moving items or changing the player's selected slot.
        int slot = player.getInventory().getSelectedSlot();
        player.stopUsingItem();
        player.connection.send(new ServerboundSetCarriedItemPacket((slot + 1) % 9));
        player.connection.send(new ServerboundSetCarriedItemPacket(slot));
    }

    void toggle(Minecraft mc) {
        if (autoFly) {
            reset();
            message("Auto Fly off");
            return;
        }
        if (mc.player == null || findTridentHand(mc.player) != InteractionHand.MAIN_HAND) {
            message("Hold Riptide in your main hand");
            return;
        }
        leftLand = !mc.player.onGround() || mc.player.isInWater();
        returning = false;
        returnTicks = 0;
        autoFly = true;
        chargeTicks = 0;
        cycle.reset();
        startedInWater = false;
        lostContacts = stalledTicks = 0;
        equipTried = false;
        cooldown = 0;
        message("Auto Fly on  ·  Sneak to stop");
    }

    void disarm(String why) {
        reset();
        message(why + "  ·  Auto Fly off");
    }

    private boolean stopIfLanded(LocalPlayer player) {
        if (!autoFly) return false;
        if (!player.onGround() || inWaterNow(player)) {
            leftLand = true;
            return false;
        }
        if (!leftLand) return false;
        disarm("Landed");
        return true;
    }

    private boolean canAssist(Minecraft mc) {
        var player = mc.player;
        if (player == null
                || mc.gameMode == null
                || mc.level == null
                || mc.gui.overlay() != null
                || !mc.isWindowActive()
                || mc.isPaused()
                || !player.isAlive()
                || player.isSpectator()
                || player.isPassenger()) return false;
        var screen = mc.gui.screen();
        if (autoFly
                && (screen instanceof InventoryScreen
                        || screen instanceof CreativeModeInventoryScreen)) return true;
        if (screen != null && !(autoFly && screen instanceof ChatScreen)) return false;
        return player.containerMenu == player.inventoryMenu
                && player.inventoryMenu.getCarried().isEmpty();
    }

    private static boolean hasRiptide(ItemStack stack, LocalPlayer player) {
        return stack.getItem() == Items.TRIDENT
                && EnchantmentHelper.getTridentSpinAttackStrength(stack, player) > 0;
    }

    private static InteractionHand findTridentHand(LocalPlayer player) {
        if (player.isUsingItem())
            return hasRiptide(player.getUseItem(), player) ? player.getUsedItemHand() : null;
        if (hasRiptide(player.getMainHandItem(), player)) return InteractionHand.MAIN_HAND;
        if (hasRiptide(player.getOffhandItem(), player)) return InteractionHand.OFF_HAND;
        return null;
    }

    void releaseInputs(Minecraft mc) {
        // Only undo state we supplied during this tick. Real presses are already down at tick
        // start.
        if (jumpHeld) mc.options.keyJump.setDown(false);
        if (useHeld) mc.options.keyUse.setDown(false);
        jumpHeld = useHeld = false;
    }

    void prepareTick(Minecraft mc) {
        releaseInputs(mc);
        if (owner != mc.player) {
            reset();
            owner = mc.player;
        }
    }

    void beforeMovement(Minecraft mc) {
        turning = aiming = false;
        if (!autoFly && !settings.swim) return;
        if (blocked || !canAssist(mc)) {
            reset();
            return;
        }
        var player = mc.player;
        if (stopIfLanded(player)) return;
        if ((mc.gui.screen() == null && mc.options.keyShift.isDown())
                || player.getAbilities().flying) {
            if (autoFly) message("Auto Fly off");
            reset();
            return;
        }
        if (!autoFly && !player.isUsingItem()) return;
        var hand = findTridentHand(player);
        if (autoFly
                && (hand != InteractionHand.MAIN_HAND
                        || (player.isUsingItem()
                                && player.getUseItem() != player.getMainHandItem()
                                && !hasRiptide(player.getMainHandItem(), player)))) {
            reset();
            message("Auto Fly off");
            return;
        }
        if (hand == null || belowWearLimit(player.getItemInHand(hand))) {
            if (autoFly) message(hand == null ? "Auto Fly off" : "Low durability. Auto Fly off");
            reset();
            return;
        }
        updateGlidePitch(mc, player);
        assistAscent(mc, player);
        if (autoFly
                && startedCharge
                && player.isUsingItem()
                && mc.gui.screen() == null
                && !mc.options.keyUse.isDown()) {
            useHeld = true;
            mc.options.keyUse.setDown(true);
        }
    }

    private boolean belowWearLimit(ItemStack stack) {
        return ElytraEquipment.belowWearLimit(stack, settings.guard);
    }

    private void updateGlidePitch(Minecraft mc, LocalPlayer player) {
        // One pitch transition after a water launch. Give control back once aligned.
        // No pitch target is armed by rain-only boosts, or merely enabling Auto Fly.
        if (returnTicks > 0) {
            --returnTicks;
            if (!autoFly
                    || !settings.autoPitch
                    || !settings.returnAim
                    || player.onGround()
                    || mc.getCameraEntity() != player) {
                returnTicks = 0;
                returning = false;
            } else if (!player.isInWater()
                    && (player.isAutoSpinAttack() || player.isFallFlying())) {
                boolean aligned = Math.abs(player.getXRot() - settings.glidePitch) < 1.5f;
                if (!Aim.glide(player) && (aligned || !Aim.steered)) returnTicks = 0;
            }
        }
    }

    private void assistAscent(Minecraft mc, LocalPlayer player) {
        // A charge must actually be in progress. Never swim on cooldown or while
        // waiting for an item use to succeed. Let the player settle near the surface.
        if (player.isUsingItem()
                && player.isInWater()
                && !player.isAutoSpinAttack()
                && cooldown == 0
                && !cycle.waitingForExit()
                && inWaterNow(player)) {
            double depth = player.getFluidHeight(FluidTags.WATER);
            if (autoFly && settings.autoPitch && mc.getCameraEntity() == player) {
                // A decoupled camera can reach the target several client ticks
                // before the avatar does. Riptide launches along the avatar's pitch.
                boolean aligned = Math.abs(player.getXRot() + settings.target()) <= 3f;
                turning = Aim.update(player, true);
                aiming = Aim.steered;
                if (aiming && !aligned) turning = true;
            }
            int ticks = player.getTicksUsingItem();
            if (autoFly && startedCharge)
                ticks = Reading.automaticCharge(ticks, System.nanoTime() - chargeStarted);
            if ((!turning || depth > Reading.DEEP_WATER)
                    && Reading.rise(ticks, depth, player.getDeltaMovement().y)
                    && !mc.options.keyJump.isDown()) {
                jumpHeld = true;
                mc.options.keyJump.setDown(true);
            }
        }
    }

    // getFluidHeight is cached before movement. Check present feet position too
    // so the last wet tick can't move the camera outside the water.
    private boolean inWaterNow(LocalPlayer player) {
        var pos = player.blockPosition();
        var fluid = player.level().getFluidState(pos);
        return fluid.is(FluidTags.WATER)
                && player.getY() + .001 < pos.getY() + fluid.getHeight(player.level(), pos);
    }

    void afterMovement(Minecraft mc) {
        var player = mc.player;
        // Don't inspect gear, water, enchants, or movement when the HUD and assists have no work.
        if (!autoFly
                && !settings.launch
                && !settings.swim
                && !settings.equip
                && !settings.glide
                && (!settings.enabled
                        || player == null
                        || (settings.chargeOnly
                                && !player.isUsingItem()
                                && !(settings.guide && player.isAutoSpinAttack())))) {
            reading = null;
            if (startedCharge
                    || wasUsing
                    || wasSpinning
                    || equipTried
                    || glideWindow != 0
                    || cooldown != 0) reset();
            return;
        }
        if (!canAssist(mc) || blocked) {
            reset();
            return;
        }
        if (stopIfLanded(player)) return;
        boolean manualOverride =
                (mc.gui.screen() == null && mc.options.keyShift.isDown())
                        || player.getAbilities().flying;
        boolean spin = player.isAutoSpinAttack();
        advanceTimers(spin);
        var hand = findTridentHand(player);
        if (hand == null || (autoFly && hand != InteractionHand.MAIN_HAND)) {
            reset();
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean using = player.isUsingItem();
        if (using && player.getUseItem() != stack && !hasRiptide(stack, player)) {
            reset();
            return;
        }
        if (!using) {
            startedCharge = startedInWater = false;
            chargeTicks = 0;
        }
        if (!using && !autoFly) equipTried = false;
        boolean wet = player.isInWaterOrRain(),
                water = player.isInWater(),
                guard = belowWearLimit(stack);
        double depth = water ? Math.max(0, player.getFluidHeight(FluidTags.WATER)) : 0;
        if (water && autoFly && startedCharge && settings.adaptive)
            depth = Reading.afterAscent(depth, player.getY() - player.yo);
        Reading now =
                new Reading(
                        using ? player.getTicksUsingItem() : 0,
                        depth,
                        water,
                        wet,
                        player.getDeltaMovement().y,
                        player.onGround(),
                        using,
                        guard);
        boolean leveling = spin && !wet && settings.guide;
        reading = using || !settings.chargeOnly || autoFly || leveling ? now : null;
        if ((water || leveling) && settings.guide && settings.enabled && reading != null)
            Aim.update(player, false);
        if (cycle.stuckAfterLaunch(water)) {
            disarm("Still in water.");
            return;
        }
        wasUsing = using;
        if (using && now.full()) recentChargeTicks = 12;
        if (manualOverride) return;
        if (guard && autoFly) {
            message("Trident durability limit. Auto Fly off");
            reset();
            return;
        }
        if (!prepareWings(mc, player, guard, using) || guard) return;
        handleCharge(mc, player, hand, stack, now, spin);
    }

    private void advanceTimers(boolean spin) {
        if (cooldown > 0) cooldown--;
        if (deployCooldown > 0) deployCooldown--;
        if (glideWindow > 0) glideWindow--;

        if (recentChargeTicks > 0) recentChargeTicks--;
        if (spin && !wasSpinning && (wasUsing || recentChargeTicks > 0)) {
            glideWindow = DEPLOY_WINDOW;
            cooldown = settings.interval;
        }
        wasSpinning = spin;
    }

    private boolean prepareWings(Minecraft mc, LocalPlayer player, boolean guard, boolean using) {
        if (mc.gui.screen() == null
                && !guard
                && settings.equip
                && !equipTried
                && (using || autoFly)
                && !hasWings(player)
                && !player.isFallFlying()) {
            equipTried = true;
            if (!ElytraEquipment.equip(mc, player, settings.guard))
                message("Cannot equip Elytra. Check inventory and binding");
        }
        if (autoFly
                && (!hasWings(player)
                        || belowWearLimit(player.getItemBySlot(EquipmentSlot.CHEST)))) {
            if (mc.gui.screen() instanceof InventoryScreen
                    || mc.gui.screen() instanceof CreativeModeInventoryScreen) return false;
            reset();
            message("Auto Fly needs a usable Elytra");
            return false;
        }
        if ((settings.glide || autoFly)
                && glideWindow > 0
                && !player.isFallFlying()
                && !player.onGround()
                && !player.isInLiquid()
                && !player.onClimbable()
                && deployCooldown == 0
                && hasWings(player)
                && !belowWearLimit(player.getItemBySlot(EquipmentSlot.CHEST))) {
            if (player.tryToStartFallFlying()) {
                player.connection.send(
                        new ServerboundPlayerCommandPacket(
                                player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                deployCooldown = DEPLOY_RETRY;
            }
        }
        // A server correction can revoke the initial predicted glide. Auto Fly
        // keeps the bounded retry window even if the first few ticks looked fine.
        if (!autoFly
                && player.isFallFlying()
                && !player.isInWater()
                && player.getFallFlyingTicks() > 5) glideWindow = 0;
        return true;
    }

    private void handleCharge(
            Minecraft mc,
            LocalPlayer player,
            InteractionHand hand,
            ItemStack stack,
            Reading now,
            boolean spin) {
        boolean water = now.water(), wet = now.wet(), using = now.active();
        if (aiming && water && Math.abs(player.getXRot() + settings.target()) > 3f) turning = true;
        if ((autoFly || settings.launch)
                && using
                && now.ready(settings)
                && (!turning || !water)
                && !spin
                && cooldown == 0) {
            // A client-side 10-tick charge can reach the server one tick early.
            // Reserve the same margin before beginning the final ascent near the surface.
            if (autoFly
                    && startedCharge
                    && Reading.automaticCharge(now.ticks(), System.nanoTime() - chargeStarted)
                            < Reading.CHARGE_TICKS) return;
            if (autoFly && water) {
                cycle.launched();
                returning = settings.autoPitch && settings.returnAim;
                returnTicks = returning ? AIM_WINDOW : 0;
            } else {
                returnTicks = 0;
                returning = false;
            }
            lostContacts = stalledTicks = 0;
            mc.gameMode.releaseUsingItem(player);
            startedCharge = false;
            cooldown = settings.interval;
            glideWindow = DEPLOY_WINDOW;
            wasSpinning = true;
            recentChargeTicks = 0;
            return;
        }
        if (autoFly && startedCharge && using && now.full() && water && !turning) {
            if (stalledTicks == 0 || player.getY() > lastRiseY + .12) {
                stalledTicks = 1;
                lastRiseY = player.getY();
            } else if (++stalledTicks > 26) {
                reset();
                message("Rise blocked. Auto Fly off");
                return;
            }
        } else stalledTicks = 0;
        if (autoFly && startedCharge && using && (!wet || ++chargeTicks > CHARGE_TIMEOUT)) {
            if (!wet) {
                if (startedInWater && ++lostContacts >= 2) {
                    reset();
                    message("Lost water contact. Auto Fly off");
                    return;
                }
                mc.gameMode.releaseUsingItem(player);
                cooldown = 5;
            } else {
                reset();
                message("Auto Fly timed out");
                return;
            }
            startedCharge = false;
            chargeTicks = 0;
            return;
        }
        if (autoFly
                && !using
                && wet
                && (!cycle.waitingForExit() || !water)
                && !spin
                && cooldown == 0
                && !mc.gameMode.isDestroying()
                && !player.getCooldowns().isOnCooldown(stack)) {
            returnTicks = 0;
            returning = false;
            mc.gameMode.useItem(player, hand);
            startedCharge = player.isUsingItem() && hasRiptide(player.getUseItem(), player);
            if (startedCharge) chargeStarted = System.nanoTime();
            startedInWater = startedCharge && water;
            if (!startedCharge) cooldown = 8;
        }
    }
}
