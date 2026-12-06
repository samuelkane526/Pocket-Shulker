package com.easyenderchestmenu.common.interaction;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.SessionContext.ParentOrigin;
import com.easyenderchestmenu.common.menu.VirtualEnderChestMenu;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;

import java.util.OptionalInt;
import java.util.UUID;

/**
 * Handles opening Shulker Boxes in-place from an open Ender Chest or survival
 * InventoryScreen, and returning to the parent screen when Esc is pressed.
 * All methods extract primitives on the client thread before dispatching to
 * the local integrated server.
 */
public final class NestedShulkerHandler {
	private static final Component ENDER_CHEST_TITLE = Component.translatable("container.enderchest");

	private NestedShulkerHandler() {
	}

	public static void openFromEnderChest(UUID playerUuid, int expectedContainerId, int enderSlotIndex) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			if (!(activeMenu instanceof ChestMenu chestMenu)
				|| !(chestMenu.getContainer() instanceof PlayerEnderChestContainer enderChest)) {
				return;
			}
			if (enderSlotIndex < 0 || enderSlotIndex >= enderChest.getContainerSize()) {
				return;
			}

			ItemStack shulkerStack = enderChest.getItem(enderSlotIndex);
			if (!BackingShulkerContainer.isShulkerBox(shulkerStack)) {
				return;
			}

			SessionContext session = SessionContext.getOrCreate(serverPlayer.getUUID());
			ParentOrigin origin = (activeMenu instanceof VirtualEnderChestMenu)
				? ParentOrigin.ENDER_CHEST_HAND
				: ParentOrigin.ENDER_CHEST_BLOCK;

			if (origin == ParentOrigin.ENDER_CHEST_HAND) {
				session.setEnderChestHandOrigin();
			} else if (session.getParentOrigin() != ParentOrigin.ENDER_CHEST_BLOCK) {
				// Fallback if block pos wasn't captured
				session.setEnderChestHandOrigin();
				origin = ParentOrigin.ENDER_CHEST_HAND;
			}
			session.setNestedEnderSlot(enderSlotIndex);

			if (activeMenu instanceof VirtualEnderChestMenu virtualEc) {
				virtualEc.setSuppressCloseSound(true);
			}

			final ParentOrigin resolvedOrigin = origin;
			final BlockPos ecPos = session.getEnderChestPos();
			final ResourceKey<Level> ecDim = session.getEnderChestDimension();

			BackingShulkerContainer backing = new BackingShulkerContainer(
				() -> serverPlayer.getEnderChestInventory().getItem(enderSlotIndex),
				enderChest
			);

			OptionalInt openedId = serverPlayer.openMenu(new SimpleMenuProvider(
				(containerId, playerInventory, player) -> new VirtualShulkerBoxMenu(
					containerId,
					playerInventory,
					backing,
					-1,
					() -> isEnderChestOriginValid(serverPlayer, resolvedOrigin, ecPos, ecDim)
				),
				shulkerStack.getHoverName()
			));

			openedId.ifPresent(id -> {
				SessionContext.setClientNestedInfo(id, resolvedOrigin);
				playShulkerOpenSound(serverPlayer);
			});
		});
	}

	public static void openFromPlayerInventory(UUID playerUuid, int expectedContainerId, int invSlotIndex) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			Inventory playerInventory = serverPlayer.getInventory();
			if (invSlotIndex < 0 || invSlotIndex >= playerInventory.getContainerSize()) {
				return;
			}

			ItemStack shulkerStack = playerInventory.getItem(invSlotIndex);
			if (!BackingShulkerContainer.isShulkerBox(shulkerStack)) {
				return;
			}

			SessionContext session = SessionContext.getOrCreate(serverPlayer.getUUID());
			session.setPlayerInventoryOrigin(invSlotIndex);

			BackingShulkerContainer backing = new BackingShulkerContainer(
				() -> serverPlayer.getInventory().getItem(invSlotIndex),
				playerInventory
			);

			OptionalInt openedId = serverPlayer.openMenu(new SimpleMenuProvider(
				(containerId, inv, player) -> new VirtualShulkerBoxMenu(
					containerId,
					inv,
					backing,
					invSlotIndex,
					() -> true
				),
				shulkerStack.getHoverName()
			));

			openedId.ifPresent(id -> {
				SessionContext.setClientNestedInfo(id, ParentOrigin.PLAYER_INVENTORY);
				playShulkerOpenSound(serverPlayer);
			});
		});
	}

	public static void openEnderChestFromInventory(UUID playerUuid, int expectedContainerId, int invSlotIndex) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			Inventory playerInventory = serverPlayer.getInventory();
			if (invSlotIndex < 0 || invSlotIndex >= playerInventory.getContainerSize()) {
				return;
			}
			ItemStack stack = playerInventory.getItem(invSlotIndex);
			if (!stack.is(Items.ENDER_CHEST)) {
				return;
			}
			AirClickHandler.openHandheldEnderChest(serverPlayer);
		});
	}

	public static void returnToParent(UUID playerUuid, int expectedContainerId) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId
				|| !(activeMenu instanceof VirtualShulkerBoxMenu)) {
				return;
			}

			SessionContext session = SessionContext.get(serverPlayer.getUUID());
			if (session == null || session.getParentOrigin() == ParentOrigin.NONE) {
				return;
			}

			// Preserve any item held on the cursor before switching screens.
			ItemStack carried = activeMenu.getCarried();
			if (!carried.isEmpty()) {
				activeMenu.setCarried(ItemStack.EMPTY);
				if (!serverPlayer.getInventory().add(carried)) {
					serverPlayer.drop(carried, false, Prediction.SERVER_ONLY);
				}
			}

			ParentOrigin origin = session.getParentOrigin();
			BlockPos ecPos = session.getEnderChestPos();
			ResourceKey<Level> ecDim = session.getEnderChestDimension();
			SessionContext.clearClientTracking();

			switch (origin) {
				case ENDER_CHEST_HAND -> {
					session.setEnderChestHandOrigin();
					AirClickHandler.openHandheldEnderChest(serverPlayer);
				}
				case ENDER_CHEST_BLOCK -> {
					if (isEnderChestOriginValid(serverPlayer, origin, ecPos, ecDim)) {
						ServerLevel targetLevel = serverPlayer.level().getServer().getLevel(ecDim);
						if (targetLevel != null && targetLevel.getBlockEntity(ecPos) instanceof EnderChestBlockEntity blockEntity) {
							PlayerEnderChestContainer enderChest = serverPlayer.getEnderChestInventory();
							enderChest.setActiveChest(blockEntity);
							session.setEnderChestBlockOrigin(ecPos, ecDim);
							serverPlayer.openMenu(new SimpleMenuProvider(
								(id, inv, player) -> ChestMenu.threeRows(id, inv, enderChest),
								ENDER_CHEST_TITLE
							));
							return;
						}
					}
					session.reset();
					serverPlayer.closeContainer();
				}
				case PLAYER_INVENTORY -> {
					session.reset();
					serverPlayer.closeContainer();
				}
				default -> {
					session.reset();
					serverPlayer.closeContainer();
				}
			}
		});
	}

	private static boolean isEnderChestOriginValid(
		ServerPlayer serverPlayer,
		ParentOrigin origin,
		BlockPos pos,
		ResourceKey<Level> dimension
	) {
		if (!serverPlayer.isAlive()) {
			return false;
		}
		if (origin == ParentOrigin.ENDER_CHEST_HAND) {
			return true;
		}
		if (origin == ParentOrigin.ENDER_CHEST_BLOCK && pos != null && dimension != null) {
			if (!serverPlayer.level().dimension().equals(dimension)) {
				return false;
			}
			if (!serverPlayer.isWithinBlockInteractionRange(pos, 4.0)) {
				return false;
			}
			return serverPlayer.level().getBlockState(pos).getBlock() instanceof EnderChestBlock;
		}
		return false;
	}

	private static void playShulkerOpenSound(ServerPlayer serverPlayer) {
		serverPlayer.level().playSound(
			null,
			serverPlayer.getX(),
			serverPlayer.getY(),
			serverPlayer.getZ(),
			SoundEvents.SHULKER_BOX_OPEN,
			SoundSource.PLAYERS,
			0.5F,
			serverPlayer.level().getRandom().nextFloat() * 0.1F + 0.9F
		);
	}
}
