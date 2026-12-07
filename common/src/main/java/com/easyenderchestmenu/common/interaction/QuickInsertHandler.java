package com.easyenderchestmenu.common.interaction;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.UUID;

/**
 * Handles bundle-style quick insertion when right-clicking a Shulker Box slot
 * in InventoryScreen or an open Ender Chest while carrying a non-empty stack.
 */
public final class QuickInsertHandler {
	private QuickInsertHandler() {
	}

	public static void quickInsert(
		UUID playerUuid,
		int expectedContainerId,
		boolean isEnderChestSlot,
		int targetContainerSlot
	) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId) {
				return;
			}

			ItemStack carried = activeMenu.getCarried();
			if (carried.isEmpty() || BackingShulkerContainer.isAnyShulkerBoxItem(carried)) {
				return;
			}

			Container parentContainer = resolveParentContainer(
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

			int initialCount = carried.getCount();

			// Pass 1: Merge into existing matching stacks.
			for (int i = 0; i < BackingShulkerContainer.SIZE && !carried.isEmpty(); i++) {
				ItemStack existing = items.get(i);
				if (!existing.isEmpty()
					&& ItemStack.isSameItemSameComponents(existing, carried)
					&& existing.getCount() < existing.getMaxStackSize()) {
					int transfer = Math.min(carried.getCount(), existing.getMaxStackSize() - existing.getCount());
					if (transfer > 0) {
						existing.grow(transfer);
						carried.shrink(transfer);
					}
				}
			}

			// Pass 2: Place any remainder into empty slots.
			for (int i = 0; i < BackingShulkerContainer.SIZE && !carried.isEmpty(); i++) {
				if (items.get(i).isEmpty()) {
					int transfer = Math.min(carried.getCount(), carried.getMaxStackSize());
					ItemStack inserted = carried.copyWithCount(transfer);
					items.set(i, inserted);
					carried.shrink(transfer);
				}
			}

			int insertedCount = initialCount - carried.getCount();
			if (insertedCount <= 0) {
				return;
			}

			shulkerStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
			activeMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
			parentContainer.setChanged();
			activeMenu.broadcastChanges();

			serverPlayer.level().playSound(
				null,
				serverPlayer.getX(),
				serverPlayer.getY(),
				serverPlayer.getZ(),
				SoundEvents.BUNDLE_INSERT,
				SoundSource.PLAYERS,
				0.8F,
				0.8F + serverPlayer.level().getRandom().nextFloat() * 0.4F
			);
		});
	}

	static Container resolveParentContainer(
		ServerPlayer serverPlayer,
		AbstractContainerMenu activeMenu,
		boolean isEnderChestSlot,
		int targetContainerSlot
	) {
		Container parentContainer;
		if (isEnderChestSlot) {
			if (!(activeMenu instanceof ChestMenu chestMenu)
				|| !(chestMenu.getContainer() instanceof PlayerEnderChestContainer enderChest)) {
				return null;
			}
			parentContainer = enderChest;
		} else {
			Inventory playerInventory = serverPlayer.getInventory();
			if (activeMenu instanceof VirtualShulkerBoxMenu virtualShulker
				&& virtualShulker.getLockedInvIndex() == targetContainerSlot) {
				return null;
			}
			parentContainer = playerInventory;
		}

		if (targetContainerSlot < 0 || targetContainerSlot >= parentContainer.getContainerSize()) {
			return null;
		}
		return parentContainer;
	}

	public static void quickInsertIntoEnderChest(
		UUID playerUuid,
		int expectedContainerId,
		int hoveredMenuSlotIndex
	) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId) {
				return;
			}
			if (hoveredMenuSlotIndex < 0 || hoveredMenuSlotIndex >= activeMenu.slots.size()) {
				return;
			}
			if (!activeMenu.getSlot(hoveredMenuSlotIndex).getItem().is(Items.ENDER_CHEST)) {
				return;
			}
			ItemStack carried = activeMenu.getCarried();
			if (carried.isEmpty()) {
				return;
			}

			PlayerEnderChestContainer enderChest = serverPlayer.getEnderChestInventory();
			int size = enderChest.getContainerSize();
			int initialCount = carried.getCount();

			// Pass 1: Merge into existing matching stacks.
			for (int i = 0; i < size && !carried.isEmpty(); i++) {
				ItemStack existing = enderChest.getItem(i);
				if (!existing.isEmpty()
					&& ItemStack.isSameItemSameComponents(existing, carried)
					&& existing.getCount() < existing.getMaxStackSize()) {
					int transfer = Math.min(carried.getCount(), existing.getMaxStackSize() - existing.getCount());
					if (transfer > 0) {
						existing.grow(transfer);
						carried.shrink(transfer);
					}
				}
			}

			// Pass 2: Place remainder into the next available empty slot.
			for (int i = 0; i < size && !carried.isEmpty(); i++) {
				if (enderChest.getItem(i).isEmpty()) {
					int transfer = Math.min(carried.getCount(), carried.getMaxStackSize());
					enderChest.setItem(i, carried.copyWithCount(transfer));
					carried.shrink(transfer);
				}
			}

			int insertedCount = initialCount - carried.getCount();
			if (insertedCount <= 0) {
				return;
			}

			activeMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
			enderChest.setChanged();
			activeMenu.broadcastChanges();
			SessionContext.updateClientEnderChestSnapshot(enderChest);

			serverPlayer.level().playSound(
				null,
				serverPlayer.getX(),
				serverPlayer.getY(),
				serverPlayer.getZ(),
				SoundEvents.BUNDLE_INSERT,
				SoundSource.PLAYERS,
				0.8F,
				0.8F + serverPlayer.level().getRandom().nextFloat() * 0.4F
			);
		});
	}
}
