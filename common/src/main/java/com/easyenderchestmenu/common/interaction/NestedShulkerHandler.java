package com.easyenderchestmenu.common.interaction;

import com.easyenderchestmenu.common.client.ModQolOptions;
import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.SessionContext.BlockShulkerFrame;
import com.easyenderchestmenu.common.menu.SessionContext.EnderChestBlockFrame;
import com.easyenderchestmenu.common.menu.SessionContext.EnderChestHandFrame;
import com.easyenderchestmenu.common.menu.SessionContext.ParentFrame;
import com.easyenderchestmenu.common.menu.SessionContext.ParentOrigin;
import com.easyenderchestmenu.common.menu.SessionContext.PlayerInventoryFrame;
import com.easyenderchestmenu.common.menu.SessionContext.VirtualShulkerFrame;
import com.easyenderchestmenu.common.menu.SessionContext.WorkstationFrame;
import com.easyenderchestmenu.common.menu.VirtualEnderChestMenu;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import com.easyenderchestmenu.common.menu.VirtualWorkstationMenu;
import com.easyenderchestmenu.common.menu.WorkstationMenus;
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
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;

import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Handles opening Shulker Boxes, Ender Chests, and portable workstations in-place
 * from any supported container screen, and returning along the parent-screen
 * stack when Esc is pressed.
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
			BooleanSupplier parentValid = captureAndPushCurrentParent(serverPlayer, activeMenu, session);
			session.setLockedInvIndex(-1);
			session.setNestedEnderSlot(enderSlotIndex);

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
					parentValid
				),
				shulkerStack.getHoverName()
			));

			openedId.ifPresent(id -> {
				SessionContext.setClientNestedInfo(id, session.getTopParentOrigin());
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
			if (activeMenu instanceof VirtualShulkerBoxMenu virtualShulker
				&& virtualShulker.getLockedInvIndex() == invSlotIndex) {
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
			BooleanSupplier parentValid = captureAndPushCurrentParent(serverPlayer, activeMenu, session);
			session.setLockedInvIndex(invSlotIndex);
			session.setNestedEnderSlot(-1);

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
					parentValid
				),
				shulkerStack.getHoverName()
			));

			openedId.ifPresent(id -> {
				SessionContext.setClientNestedInfo(id, session.getTopParentOrigin());
				playShulkerOpenSound(serverPlayer);
			});
		});
	}

	public static void openEnderChestFromScreen(UUID playerUuid, int expectedContainerId, int menuSlotIndex) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			if (menuSlotIndex < 0 || menuSlotIndex >= activeMenu.slots.size()) {
				return;
			}
			if (!activeMenu.getSlot(menuSlotIndex).getItem().is(Items.ENDER_CHEST)) {
				return;
			}

			SessionContext session = SessionContext.getOrCreate(serverPlayer.getUUID());
			captureAndPushCurrentParent(serverPlayer, activeMenu, session);
			session.setLockedInvIndex(-1);
			session.setNestedEnderSlot(-1);

			OptionalInt openedId = AirClickHandler.openVirtualEnderChestMenu(serverPlayer);
			openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
		});
	}

	public static void openWorkstationFromScreen(UUID playerUuid, int expectedContainerId, int menuSlotIndex) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId || !activeMenu.getCarried().isEmpty()) {
				return;
			}
			if (menuSlotIndex < 0 || menuSlotIndex >= activeMenu.slots.size()) {
				return;
			}
			ItemStack workstationStack = activeMenu.getSlot(menuSlotIndex).getItem();
			if (!WorkstationMenus.isWorkstation(workstationStack)) {
				return;
			}

			SessionContext session = SessionContext.getOrCreate(serverPlayer.getUUID());
			BooleanSupplier parentValid = captureAndPushCurrentParent(serverPlayer, activeMenu, session);

			OptionalInt openedId = WorkstationMenus.openWorkstation(serverPlayer, workstationStack, parentValid);
			openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
		});
	}

	public static void returnToParent(UUID playerUuid, int expectedContainerId) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			AbstractContainerMenu activeMenu = serverPlayer.containerMenu;
			if (activeMenu.containerId != expectedContainerId
				|| (!(activeMenu instanceof VirtualShulkerBoxMenu)
					&& !(activeMenu instanceof VirtualWorkstationMenu)
					&& !(activeMenu instanceof VirtualEnderChestMenu))) {
				return;
			}

			SessionContext session = SessionContext.get(serverPlayer.getUUID());
			if (session == null) {
				return;
			}
			ParentFrame frame = session.popParent();
			if (frame == null) {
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

			SessionContext.clearClientTracking();
			reopenFrame(serverPlayer, session, frame);
		});
	}

	private static BooleanSupplier captureAndPushCurrentParent(
		ServerPlayer serverPlayer,
		AbstractContainerMenu activeMenu,
		SessionContext session
	) {
		if (activeMenu == serverPlayer.inventoryMenu) {
			session.clearParentStack();
			session.pushParent(new PlayerInventoryFrame());
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof ChestMenu chestMenu
			&& chestMenu.getContainer() instanceof PlayerEnderChestContainer) {
			if (activeMenu instanceof VirtualEnderChestMenu virtualEc) {
				virtualEc.setSuppressCloseSound(true);
				session.pushParent(new EnderChestHandFrame());
				return serverPlayer::isAlive;
			}
			BlockPos ecPos = session.getEnderChestPos();
			ResourceKey<Level> ecDim = session.getEnderChestDimension();
			if (ecPos != null && ecDim != null) {
				session.pushParent(new EnderChestBlockFrame(ecPos, ecDim));
				return () -> isEnderChestOriginValid(serverPlayer, ParentOrigin.ENDER_CHEST_BLOCK, ecPos, ecDim);
			}
			session.pushParent(new EnderChestHandFrame());
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof VirtualShulkerBoxMenu virtualShulker) {
			int lockedInv = virtualShulker.getLockedInvIndex();
			int nestedEnderSlot = session.getNestedEnderSlot();
			Component title = resolveShulkerTitle(serverPlayer, lockedInv, nestedEnderSlot);
			virtualShulker.setSuppressCloseSound(true);
			session.pushParent(new VirtualShulkerFrame(lockedInv, nestedEnderSlot, title));
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof ShulkerBoxMenu shulkerMenu
			&& !shulkerMenu.slots.isEmpty()
			&& shulkerMenu.getSlot(0).container instanceof ShulkerBoxBlockEntity blockEntity) {
			BlockPos pos = blockEntity.getBlockPos();
			ResourceKey<Level> dim = blockEntity.getLevel() != null
				? blockEntity.getLevel().dimension()
				: serverPlayer.level().dimension();
			session.pushParent(new BlockShulkerFrame(pos, dim));
			return () -> isShulkerBlockOriginValid(serverPlayer, pos, dim);
		}
		if (activeMenu instanceof CraftingMenu) {
			session.pushParent(new WorkstationFrame(new ItemStack(Items.CRAFTING_TABLE)));
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof StonecutterMenu) {
			session.pushParent(new WorkstationFrame(new ItemStack(Items.STONECUTTER)));
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof SmithingMenu) {
			session.pushParent(new WorkstationFrame(new ItemStack(Items.SMITHING_TABLE)));
			return serverPlayer::isAlive;
		}
		if (activeMenu instanceof LoomMenu) {
			session.pushParent(new WorkstationFrame(new ItemStack(Items.LOOM)));
			return serverPlayer::isAlive;
		}
		session.clearParentStack();
		return serverPlayer::isAlive;
	}

	private static void reopenFrame(ServerPlayer serverPlayer, SessionContext session, ParentFrame frame) {
		switch (frame) {
			case PlayerInventoryFrame ignored -> {
				session.reset();
				serverPlayer.closeContainer();
			}
			case EnderChestHandFrame ignored -> {
				session.setLockedInvIndex(-1);
				session.setNestedEnderSlot(-1);
				OptionalInt openedId = AirClickHandler.openVirtualEnderChestMenu(serverPlayer);
				openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
			}
			case EnderChestBlockFrame ecBlock -> {
				if (isEnderChestOriginValid(serverPlayer, ParentOrigin.ENDER_CHEST_BLOCK, ecBlock.pos(), ecBlock.dimension())) {
					ServerLevel targetLevel = serverPlayer.level().getServer().getLevel(ecBlock.dimension());
					if (targetLevel != null && targetLevel.getBlockEntity(ecBlock.pos()) instanceof EnderChestBlockEntity blockEntity) {
						PlayerEnderChestContainer enderChest = serverPlayer.getEnderChestInventory();
						enderChest.setActiveChest(blockEntity);
						session.setEnderChestBlockOrigin(ecBlock.pos(), ecBlock.dimension());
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
			case VirtualShulkerFrame shulkerFrame -> reopenVirtualShulker(serverPlayer, session, shulkerFrame);
			case BlockShulkerFrame blockShulker -> {
				if (isShulkerBlockOriginValid(serverPlayer, blockShulker.pos(), blockShulker.dimension())) {
					ServerLevel targetLevel = serverPlayer.level().getServer().getLevel(blockShulker.dimension());
					if (targetLevel != null
						&& targetLevel.getBlockEntity(blockShulker.pos()) instanceof ShulkerBoxBlockEntity blockEntity) {
						session.reset();
						serverPlayer.openMenu(blockEntity);
						return;
					}
				}
				session.reset();
				serverPlayer.closeContainer();
			}
			case WorkstationFrame workstationFrame -> {
				OptionalInt openedId = WorkstationMenus.openWorkstation(
					serverPlayer,
					workstationFrame.workstationStack(),
					serverPlayer::isAlive
				);
				openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
			}
		}
	}

	private static void reopenVirtualShulker(
		ServerPlayer serverPlayer,
		SessionContext session,
		VirtualShulkerFrame frame
	) {
		int lockedInv = frame.lockedInvIndex();
		int nestedEnderSlot = frame.nestedEnderSlot();
		Component title = frame.title();

		if (lockedInv >= 0) {
			Inventory playerInventory = serverPlayer.getInventory();
			ItemStack shulkerStack = playerInventory.getItem(lockedInv);
			if (BackingShulkerContainer.isShulkerBox(shulkerStack)) {
				session.setLockedInvIndex(lockedInv);
				session.setNestedEnderSlot(-1);
				BackingShulkerContainer backing = new BackingShulkerContainer(
					() -> serverPlayer.getInventory().getItem(lockedInv),
					playerInventory
				);
				Component resolvedTitle = title != null ? title : shulkerStack.getHoverName();
				OptionalInt openedId = serverPlayer.openMenu(new SimpleMenuProvider(
					(containerId, inv, player) -> new VirtualShulkerBoxMenu(
						containerId,
						inv,
						backing,
						lockedInv,
						serverPlayer::isAlive
					),
					resolvedTitle
				));
				openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
				return;
			}
		} else if (nestedEnderSlot >= 0) {
			PlayerEnderChestContainer enderChest = serverPlayer.getEnderChestInventory();
			ItemStack shulkerStack = enderChest.getItem(nestedEnderSlot);
			if (BackingShulkerContainer.isShulkerBox(shulkerStack)) {
				session.setLockedInvIndex(-1);
				session.setNestedEnderSlot(nestedEnderSlot);
				BackingShulkerContainer backing = new BackingShulkerContainer(
					() -> serverPlayer.getEnderChestInventory().getItem(nestedEnderSlot),
					enderChest
				);
				Component resolvedTitle = title != null ? title : shulkerStack.getHoverName();
				OptionalInt openedId = serverPlayer.openMenu(new SimpleMenuProvider(
					(containerId, inv, player) -> new VirtualShulkerBoxMenu(
						containerId,
						inv,
						backing,
						-1,
						serverPlayer::isAlive
					),
					resolvedTitle
				));
				openedId.ifPresent(id -> SessionContext.setClientNestedInfo(id, session.getTopParentOrigin()));
				return;
			}
		}

		session.reset();
		serverPlayer.closeContainer();
	}

	private static Component resolveShulkerTitle(ServerPlayer serverPlayer, int lockedInv, int nestedEnderSlot) {
		if (lockedInv >= 0) {
			ItemStack stack = serverPlayer.getInventory().getItem(lockedInv);
			if (!stack.isEmpty()) {
				return stack.getHoverName();
			}
		} else if (nestedEnderSlot >= 0) {
			ItemStack stack = serverPlayer.getEnderChestInventory().getItem(nestedEnderSlot);
			if (!stack.isEmpty()) {
				return stack.getHoverName();
			}
		}
		return Component.translatable("container.shulkerBox");
	}

	private static boolean isShulkerBlockOriginValid(ServerPlayer serverPlayer, BlockPos pos, ResourceKey<Level> dimension) {
		if (!serverPlayer.isAlive() || pos == null || dimension == null) {
			return false;
		}
		if (!serverPlayer.level().dimension().equals(dimension)) {
			return false;
		}
		if (!serverPlayer.isWithinBlockInteractionRange(pos, 4.0)) {
			return false;
		}
		return serverPlayer.level().getBlockState(pos).getBlock() instanceof ShulkerBoxBlock;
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
		if (!ModQolOptions.isContainerSoundsEnabled()) {
			return;
		}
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
