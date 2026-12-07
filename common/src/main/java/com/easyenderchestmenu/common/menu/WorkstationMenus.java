package com.easyenderchestmenu.common.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.OptionalInt;
import java.util.function.BooleanSupplier;

/**
 * Shared helpers for identifying and opening portable workstation menus
 * (Crafting Table, Stonecutter, Smithing Table, and Loom).
 */
public final class WorkstationMenus {
	private static final Component CRAFTING_TITLE = Component.translatable("container.crafting");
	private static final Component STONECUTTER_TITLE = Component.translatable("container.stonecutter");
	private static final Component SMITHING_TITLE = Component.translatable("container.upgrade");
	private static final Component LOOM_TITLE = Component.translatable("container.loom");

	private WorkstationMenus() {
	}

	public static boolean isWorkstation(ItemStack stack) {
		return !stack.isEmpty() && (
			stack.is(Items.CRAFTING_TABLE)
				|| stack.is(Items.STONECUTTER)
				|| stack.is(Items.SMITHING_TABLE)
				|| stack.is(Items.LOOM)
		);
	}

	public static OptionalInt openWorkstation(
		ServerPlayer serverPlayer,
		ItemStack workstationStack,
		BooleanSupplier parentValidSupplier
	) {
		MenuProvider provider = createMenuProvider(serverPlayer, workstationStack, parentValidSupplier);
		if (provider == null) {
			return OptionalInt.empty();
		}
		return serverPlayer.openMenu(provider);
	}

	private static MenuProvider createMenuProvider(
		ServerPlayer serverPlayer,
		ItemStack stack,
		BooleanSupplier parentValidSupplier
	) {
		ContainerLevelAccess access = ContainerLevelAccess.create(serverPlayer.level(), serverPlayer.blockPosition());
		if (stack.is(Items.CRAFTING_TABLE)) {
			return new SimpleMenuProvider(
				(id, inv, player) -> new VirtualCraftingMenu(id, inv, access, parentValidSupplier),
				CRAFTING_TITLE
			);
		}
		if (stack.is(Items.STONECUTTER)) {
			return new SimpleMenuProvider(
				(id, inv, player) -> new VirtualStonecutterMenu(id, inv, access, parentValidSupplier),
				STONECUTTER_TITLE
			);
		}
		if (stack.is(Items.SMITHING_TABLE)) {
			return new SimpleMenuProvider(
				(id, inv, player) -> new VirtualSmithingMenu(id, inv, access, parentValidSupplier),
				SMITHING_TITLE
			);
		}
		if (stack.is(Items.LOOM)) {
			return new SimpleMenuProvider(
				(id, inv, player) -> new VirtualLoomMenu(id, inv, access, parentValidSupplier),
				LOOM_TITLE
			);
		}
		return null;
	}
}
