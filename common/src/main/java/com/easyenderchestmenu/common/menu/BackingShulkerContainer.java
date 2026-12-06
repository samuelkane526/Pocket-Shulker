package com.easyenderchestmenu.common.menu;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.function.Supplier;

/**
 * A 27-slot Container backed directly by a Shulker Box ItemStack's
 * {@link DataComponents#CONTAINER} component. Every mutation writes back to
 * the ItemStack and invokes {@code setChanged()} on the parent container
 * (Player Inventory or PlayerEnderChestContainer) for immediate persistence.
 */
public final class BackingShulkerContainer implements Container {
	public static final int SIZE = 27;

	private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private final Supplier<ItemStack> stackSupplier;
	private final Container parentContainer;
	private final ItemStack initialStack;

	public BackingShulkerContainer(Supplier<ItemStack> stackSupplier, Container parentContainer) {
		this.stackSupplier = stackSupplier;
		this.parentContainer = parentContainer;
		this.initialStack = stackSupplier.get();
		ItemContainerContents contents = this.initialStack.getOrDefault(
			DataComponents.CONTAINER,
			ItemContainerContents.EMPTY
		);
		contents.copyInto(this.items);
	}

	public static boolean isShulkerBox(ItemStack stack) {
		return !stack.isEmpty()
			&& stack.getCount() == 1
			&& Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock;
	}

	public static boolean isAnyShulkerBoxItem(ItemStack stack) {
		return !stack.isEmpty() && Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock;
	}

	public ItemStack getInitialStack() {
		return initialStack;
	}

	public boolean isBackingStackIntact() {
		ItemStack current = stackSupplier.get();
		return current == initialStack && isShulkerBox(current);
	}

	private void saveToStack() {
		ItemStack target = stackSupplier.get();
		if (!isShulkerBox(target)) {
			return;
		}
		target.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.items));
		if (this.parentContainer != null) {
			this.parentContainer.setChanged();
		}
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : this.items) {
			if (!stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return slot >= 0 && slot < SIZE ? this.items.get(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = ContainerHelper.removeItem(this.items, slot, amount);
		if (!removed.isEmpty()) {
			this.setChanged();
		}
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(this.items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < 0 || slot >= SIZE) {
			return;
		}
		this.items.set(slot, stack);
		stack.limitSize(this.getMaxStackSize(stack));
		this.setChanged();
	}

	@Override
	public void setChanged() {
		this.saveToStack();
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive() && isBackingStackIntact();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return !isAnyShulkerBoxItem(stack);
	}

	@Override
	public void clearContent() {
		this.items.clear();
		this.setChanged();
	}
}
