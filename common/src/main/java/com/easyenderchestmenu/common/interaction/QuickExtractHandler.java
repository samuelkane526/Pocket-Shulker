package com.easyenderchestmenu.common.interaction;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.UUID;

/**
 * Handles bundle-style quick extraction from a Shulker Box slot
 * in InventoryScreen or an open Ender Chest onto an empty cursor.
 */
public final class QuickExtractHandler {
	private QuickExtractHandler() {
	}

	public static void quickExtract(
		UUID playerUuid,
		int expectedContainerId,
		boolean isEnderChestSlot,
		int targetContainerSlot,
		int requestedShulkerSlot
	) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}

			Container parentContainer = QuickInsertHandler.resolveParentContainer(
				serverPlayer,
				activeMenu,
				isEnderChestSlot,
				targetContainerSlot
			);
			if (parentContainer == null) {
				return;
			}

			ItemStack shulkerStack = parentContainer.getItem(targetContainerSlot);
			if (!BackingShulkerContainer.isShulkerBox(shulkerStack)) {
				return;
			}

			NonNullList<ItemStack> items = NonNullList.withSize(BackingShulkerContainer.SIZE, ItemStack.EMPTY);
			ItemContainerContents contents = shulkerStack.getOrDefault(
				DataComponents.CONTAINER,
				ItemContainerContents.EMPTY
			);
			contents.copyInto(items);

			int chosenSlot = resolveTargetSlot(items, requestedShulkerSlot);
			if (chosenSlot < 0) {
				return;
			}

			ItemStack extracted = items.get(chosenSlot).copy();
			items.set(chosenSlot, ItemStack.EMPTY);

			shulkerStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
			activeMenu.setCarried(extracted);
			parentContainer.setChanged();
			activeMenu.broadcastChanges();

			serverPlayer.level().playSound(
				null,
				serverPlayer.getX(),
				serverPlayer.getY(),
				serverPlayer.getZ(),
				SoundEvents.BUNDLE_REMOVE_ONE,
				SoundSource.PLAYERS,
				0.8F,
				0.8F + serverPlayer.level().getRandom().nextFloat() * 0.4F
			);
		});
	}

	private static int resolveTargetSlot(NonNullList<ItemStack> items, int requestedSlot) {
		if (requestedSlot >= 0 && requestedSlot < BackingShulkerContainer.SIZE && !items.get(requestedSlot).isEmpty()) {
			return requestedSlot;
		}
		for (int i = 0; i < BackingShulkerContainer.SIZE; i++) {
			if (!items.get(i).isEmpty()) {
				return i;
			}
		}
		return -1;
	}

	public static void quickExtractFromEnderChest(
		UUID playerUuid,
		int expectedContainerId,
		int hoveredMenuSlotIndex,
		int requestedSlot
	) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			if (hoveredMenuSlotIndex < 0 || hoveredMenuSlotIndex >= activeMenu.slots.size()) {
				return;
			}
			if (!activeMenu.getSlot(hoveredMenuSlotIndex).getItem().is(Items.ENDER_CHEST)) {
				return;
			}

			PlayerEnderChestContainer enderChest = serverPlayer.getEnderChestInventory();
			if (requestedSlot < 0 || requestedSlot >= enderChest.getContainerSize()) {
				return;
			}
			ItemStack targetStack = enderChest.getItem(requestedSlot);
			if (targetStack.isEmpty()) {
				return;
			}

			ItemStack extracted = targetStack.copy();
			enderChest.setItem(requestedSlot, ItemStack.EMPTY);
			activeMenu.setCarried(extracted);
			enderChest.setChanged();
			activeMenu.broadcastChanges();
			SessionContext.updateClientEnderChestSnapshot(enderChest);

			serverPlayer.level().playSound(
				null,
				serverPlayer.getX(),
				serverPlayer.getY(),
				serverPlayer.getZ(),
				SoundEvents.BUNDLE_REMOVE_ONE,
				SoundSource.PLAYERS,
				0.8F,
				0.8F + serverPlayer.level().getRandom().nextFloat() * 0.4F
			);
		});
	}
}
