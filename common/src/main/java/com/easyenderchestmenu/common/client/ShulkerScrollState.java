package com.easyenderchestmenu.common.client;

import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracks client-side scroll-wheel slot selection while hovering over a Shulker Box
 * or Ender Chest for bundle-style quick extraction and preview highlighting.
 */
public final class ShulkerScrollState {
	private static final int COLS = 9;
	private static final int ROWS = 3;

	private static int hoveredContainerId = -1;
	private static int hoveredMenuSlotIndex = -1;
	private static ItemStack hoveredStack = ItemStack.EMPTY;
	private static boolean hoveredIsEnderChest = false;
	private static int selectedSlot = -1;
	private static boolean hasScrolled = false;

	private ShulkerScrollState() {
	}

	public static void clear() {
		hoveredContainerId = -1;
		hoveredMenuSlotIndex = -1;
		hoveredStack = ItemStack.EMPTY;
		hoveredIsEnderChest = false;
		selectedSlot = -1;
		hasScrolled = false;
	}

	public static void resetSelection() {
		selectedSlot = -1;
		hasScrolled = false;
	}

	public static void updateHoveredSlot(int containerId, Slot slot, boolean eligible) {
		if (!eligible || slot == null) {
			clear();
			return;
		}
		ItemStack stack = slot.getItem();
		boolean isShulker = BackingShulkerContainer.isShulkerBox(stack);
		boolean isEnderChest = stack.is(Items.ENDER_CHEST) && ModQolOptions.isHoverViewEnderChestEnabled();
		if (!isShulker && !isEnderChest) {
			clear();
			return;
		}
		if (containerId != hoveredContainerId
			|| slot.index != hoveredMenuSlotIndex
			|| hoveredIsEnderChest != isEnderChest
			|| !ItemStack.isSameItemSameComponents(hoveredStack, stack)) {
			hoveredContainerId = containerId;
			hoveredMenuSlotIndex = slot.index;
			hoveredStack = stack.copy();
			hoveredIsEnderChest = isEnderChest;
			selectedSlot = -1;
			hasScrolled = false;
		}
	}

	public static boolean scroll(int containerId, Slot slot, double scrollY, boolean horizontal) {
		updateHoveredSlot(containerId, slot, true);
		if (hoveredMenuSlotIndex < 0) {
			return false;
		}
		NonNullList<ItemStack> items = hoveredIsEnderChest
			? SessionContext.getClientEnderChestSnapshot()
			: readShulkerContents(slot.getItem());
		List<Integer> nonEmptySlots = collectNonEmptySlots(items, horizontal);
		if (nonEmptySlots.isEmpty()) {
			selectedSlot = -1;
			hasScrolled = false;
			return false;
		}

		int currentSlot = (selectedSlot >= 0
			&& selectedSlot < BackingShulkerContainer.SIZE
			&& !items.get(selectedSlot).isEmpty())
			? selectedSlot
			: firstNonEmptySlot(items);
		int currentIndex = nonEmptySlots.indexOf(currentSlot);
		if (currentIndex < 0) {
			currentIndex = 0;
		}
		int step = scrollY < 0.0 ? 1 : -1;
		int nextIndex = Math.floorMod(currentIndex + step, nonEmptySlots.size());
		selectedSlot = nonEmptySlots.get(nextIndex);
		hasScrolled = true;
		return true;
	}

	public static int resolveShulkerExtractSlot(ItemStack shulkerStack) {
		NonNullList<ItemStack> items = readShulkerContents(shulkerStack);
		if (selectedSlot >= 0
			&& selectedSlot < BackingShulkerContainer.SIZE
			&& !items.get(selectedSlot).isEmpty()) {
			return selectedSlot;
		}
		return firstNonEmptySlot(items);
	}

	public static boolean hasScrolledOnEnderChest() {
		return hoveredIsEnderChest && hasScrolled && selectedSlot >= 0;
	}

	public static int getSelectedEnderChestSlot() {
		return hasScrolledOnEnderChest() ? selectedSlot : -1;
	}

	public static int getHighlightedSlotForTooltip(ItemStack tooltipStack, NonNullList<ItemStack> items) {
		if (!ModKeyMappings.SHULKER_QUICK_EXTRACT.isEnabled()
			|| hoveredMenuSlotIndex < 0
			|| hoveredIsEnderChest
			|| !ItemStack.isSameItemSameComponents(hoveredStack, tooltipStack)) {
			return -1;
		}
		if (selectedSlot >= 0
			&& selectedSlot < BackingShulkerContainer.SIZE
			&& !items.get(selectedSlot).isEmpty()) {
			return selectedSlot;
		}
		return firstNonEmptySlot(items);
	}

	public static int getHighlightedSlotForEnderChestTooltip(NonNullList<ItemStack> items) {
		if (!ModQolOptions.isHoverViewEnderChestEnabled()
			|| hoveredMenuSlotIndex < 0
			|| !hoveredIsEnderChest) {
			return -1;
		}
		if (selectedSlot >= 0
			&& selectedSlot < BackingShulkerContainer.SIZE
			&& !items.get(selectedSlot).isEmpty()) {
			return selectedSlot;
		}
		return firstNonEmptySlot(items);
	}

	private static int firstNonEmptySlot(NonNullList<ItemStack> items) {
		for (int i = 0; i < items.size(); i++) {
			if (!items.get(i).isEmpty()) {
				return i;
			}
		}
		return -1;
	}

	private static NonNullList<ItemStack> readShulkerContents(ItemStack shulkerStack) {
		NonNullList<ItemStack> items = NonNullList.withSize(BackingShulkerContainer.SIZE, ItemStack.EMPTY);
		ItemContainerContents contents = shulkerStack.getOrDefault(
			DataComponents.CONTAINER,
			ItemContainerContents.EMPTY
		);
		contents.copyInto(items);
		return items;
	}

	private static List<Integer> collectNonEmptySlots(NonNullList<ItemStack> items, boolean horizontal) {
		List<Integer> slots = new ArrayList<>();
		if (horizontal) {
			for (int row = 0; row < ROWS; row++) {
				for (int col = 0; col < COLS; col++) {
					int index = row * COLS + col;
					if (index < items.size() && !items.get(index).isEmpty()) {
						slots.add(index);
					}
				}
			}
		} else {
			for (int col = 0; col < COLS; col++) {
				for (int row = 0; row < ROWS; row++) {
					int index = row * COLS + col;
					if (index < items.size() && !items.get(index).isEmpty()) {
						slots.add(index);
					}
				}
			}
		}
		return slots;
	}
}
