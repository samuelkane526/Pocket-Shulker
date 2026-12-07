package com.easyenderchestmenu.common.menu;

import com.easyenderchestmenu.common.client.ModQolOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;

import java.util.function.BooleanSupplier;

/**
 * 27-slot Shulker Box menu for handheld or in-inventory nested Shulker Boxes.
 * Enforces source-slot locking to prevent moving, swapping, or dropping the
 * currently open Shulker Box, and delegates {@link #stillValid(Player)} to
 * both the backing stack and parent origin validity.
 */
public final class VirtualShulkerBoxMenu extends ShulkerBoxMenu {
	private final BackingShulkerContainer backingContainer;
	private final int lockedInvIndex;
	private final BooleanSupplier parentValidSupplier;
	private boolean suppressCloseSound = false;

	public VirtualShulkerBoxMenu(
		int containerId,
		Inventory playerInventory,
		BackingShulkerContainer backingContainer,
		int lockedInvIndex,
		BooleanSupplier parentValidSupplier
	) {
		super(containerId, playerInventory, backingContainer);
		this.backingContainer = backingContainer;
		this.lockedInvIndex = lockedInvIndex;
		this.parentValidSupplier = parentValidSupplier;
	}

	public int getLockedInvIndex() {
		return lockedInvIndex;
	}

	public void setSuppressCloseSound(boolean suppressCloseSound) {
		this.suppressCloseSound = suppressCloseSound;
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		if (this.lockedInvIndex >= 0) {
			if (slotId >= 0 && slotId < this.slots.size()) {
				Slot slot = this.slots.get(slotId);
				if (slot.container == player.getInventory() && slot.getContainerSlot() == this.lockedInvIndex) {
					return;
				}
			}
			if (input == ContainerInput.SWAP) {
				if (button == this.lockedInvIndex
					|| (this.lockedInvIndex == Inventory.SLOT_OFFHAND && button == Inventory.SLOT_OFFHAND)) {
					return;
				}
			}
		}
		super.clicked(slotId, button, input, player);
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive()
			&& this.backingContainer.stillValid(player)
			&& (this.parentValidSupplier == null || this.parentValidSupplier.getAsBoolean());
	}

	@Override
	public void removed(Player player) {
		this.backingContainer.setChanged();
		super.removed(player);
		if (!player.level().isClientSide() && !this.suppressCloseSound && ModQolOptions.isContainerSoundsEnabled()) {
			player.level().playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.SHULKER_BOX_CLOSE,
				SoundSource.PLAYERS,
				0.5F,
				player.level().getRandom().nextFloat() * 0.1F + 0.9F
			);
		}
	}
}
