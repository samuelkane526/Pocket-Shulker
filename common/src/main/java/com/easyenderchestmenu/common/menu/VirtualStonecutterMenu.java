package com.easyenderchestmenu.common.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.StonecutterMenu;

import java.util.function.BooleanSupplier;

/**
 * Portable Stonecutter menu that bypasses world-block distance checks while
 * delegating {@link #stillValid(Player)} to the parent origin validity supplier.
 */
public final class VirtualStonecutterMenu extends StonecutterMenu implements VirtualWorkstationMenu {
	private final BooleanSupplier parentValidSupplier;

	public VirtualStonecutterMenu(
		int containerId,
		Inventory playerInventory,
		ContainerLevelAccess access,
		BooleanSupplier parentValidSupplier
	) {
		super(containerId, playerInventory, access);
		this.parentValidSupplier = parentValidSupplier;
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive()
			&& (this.parentValidSupplier == null || this.parentValidSupplier.getAsBoolean());
	}
}
