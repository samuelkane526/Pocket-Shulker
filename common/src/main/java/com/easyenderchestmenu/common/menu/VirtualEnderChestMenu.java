package com.easyenderchestmenu.common.menu;

import com.easyenderchestmenu.common.client.ModQolOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Handheld 27-slot Ender Chest menu that bypasses world-block distance checks
 * and plays Ender Chest close audio when closed normally.
 */
public final class VirtualEnderChestMenu extends ChestMenu {
	private boolean suppressCloseSound = false;

	public VirtualEnderChestMenu(int containerId, Inventory playerInventory, Container enderChestContainer) {
		super(MenuType.GENERIC_9x3, containerId, playerInventory, enderChestContainer, 3);
	}

	public void setSuppressCloseSound(boolean suppressCloseSound) {
		this.suppressCloseSound = suppressCloseSound;
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (!player.level().isClientSide() && !this.suppressCloseSound && ModQolOptions.isContainerSoundsEnabled()) {
			player.level().playSound(
				null,
				player.getX(),
				player.getY(),
				player.getZ(),
				SoundEvents.ENDER_CHEST_CLOSE,
				SoundSource.PLAYERS,
				0.5F,
				player.level().getRandom().nextFloat() * 0.1F + 0.9F
			);
		}
	}
}
