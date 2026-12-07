package com.easyenderchestmenu.common.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;

import java.util.function.BooleanSupplier;

/**
 * Handheld or in-inventory 3x3 Crafting Table menu that bypasses world-block
 * distance checks while delegating {@link #stillValid(Player)} to the parent
 * origin validity supplier.
 */
public final class VirtualCraftingMenu extends CraftingMenu implements VirtualWorkstationMenu {
	private final BooleanSupplier parentValidSupplier;

	public VirtualCraftingMenu(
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
