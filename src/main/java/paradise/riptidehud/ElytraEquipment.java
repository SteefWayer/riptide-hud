package paradise.riptidehud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Uses ordinary inventory swaps so the selected trident and mouse cursor stay put. */
final class ElytraEquipment {
    private ElytraEquipment() {}

    static boolean hasWings(LocalPlayer player) {
        return LivingEntity.canGlideUsing(
                player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST);
    }

    private static void swap(Minecraft mc, LocalPlayer player, int slot, int hotbar) {
        mc.gameMode.handleContainerInput(
                player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, player);
    }

    static boolean equip(Minecraft mc, LocalPlayer player, int wearLimit) {
        if (hasWings(player)) return true;
        var menu = player.inventoryMenu;
        var inventory = player.getInventory();
        if (player.containerMenu != menu || !menu.getCarried().isEmpty() || menu.slots.size() != 46)
            return false;
        int chest = InventoryMenu.ARMOR_SLOT_START + 1;
        var armor = menu.getSlot(chest);
        if (!armor.mayPickup(player) || armor.getItem().getCount() > 1) return false;
        int source = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate.getItem() == Items.ELYTRA
                    && candidate.getCount() == 1
                    && !belowWearLimit(candidate, wearLimit)
                    && LivingEntity.canGlideUsing(candidate, EquipmentSlot.CHEST)
                    && armor.mayPlace(candidate)) {
                source = i;
                break;
            }
        }
        if (source < 0) return false;
        if (source < 9) {
            swap(mc, player, chest, source);
            return hasWings(player);
        }
        var previousArmor = armor.getItem().copy();
        int bufferSlot = (inventory.getSelectedSlot() + 1) % 9;
        for (int i = 0; i < 9; i++)
            if (i != inventory.getSelectedSlot() && inventory.getItem(i).isEmpty()) {
                bufferSlot = i;
                break;
            }
        var bufferStack = inventory.getItem(bufferSlot).copy();
        var sourceSlot = menu.getSlot(source);
        if (sourceSlot.getItem() != inventory.getItem(source)
                || !sourceSlot.mayPickup(player)
                || (!previousArmor.isEmpty() && !sourceSlot.mayPlace(previousArmor))) return false;
        // Three ordinary hotbar swaps keep the cursor empty and the selected trident in place.
        swap(mc, player, source, bufferSlot);
        if (inventory.getItem(bufferSlot).getItem() != Items.ELYTRA
                || !ItemStack.matches(bufferStack, inventory.getItem(source))) return false;
        try {
            swap(mc, player, chest, bufferSlot);
        } finally {
            if (ItemStack.matches(bufferStack, inventory.getItem(source))
                    && (inventory.getItem(bufferSlot).getItem() == Items.ELYTRA
                            || ItemStack.matches(previousArmor, inventory.getItem(bufferSlot))))
                swap(mc, player, source, bufferSlot);
        }
        return hasWings(player);
    }

    static boolean belowWearLimit(ItemStack stack, int wearLimit) {
        return stack.isDamageableItem()
                && stack.getMaxDamage() - stack.getDamageValue() <= wearLimit;
    }
}
