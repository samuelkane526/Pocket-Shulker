package com.easyenderchestmenu.common.interaction;

import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.client.ModQolOptions;
import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.VirtualEnderChestMenu;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import com.easyenderchestmenu.common.menu.WorkstationMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalInt;
import java.util.UUID;

/**
 * Handles mid-air container opening (configured Air-Open Modifier + Right-Click
 * in empty air) as well as the direct Open Held Container keybind.
 */
public final class AirClickHandler {
	private static final Component ENDER_CHEST_TITLE = Component.translatable("container.enderchest");
	private static boolean wasOpenHeldDown;
	private static boolean wasAirOpenNonRightClickDown;
	private static boolean openedViaUseItemThisTick;
	private static boolean pendingConfigScreen;

	private AirClickHandler() {
	}

	public static void requestOpenConfigScreen() {
		pendingConfigScreen = true;
	}

	public static boolean consumePendingConfigScreen() {
		if (!pendingConfigScreen) {
			return false;
		}
		pendingConfigScreen = false;
		return true;
	}

	public static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
		if (!level.isClientSide() || !SinglePlayerGuard.isSinglePlayerClient()) {
			return InteractionResult.PASS;
		}

		if (player.isSpectator() || !ModKeyMappings.AIR_OPEN_MODIFIER.matchesUseItem()) {
			return InteractionResult.PASS;
		}

		ItemStack stack = player.getItemInHand(hand);
		if (!isTargetContainer(stack)) {
			return InteractionResult.PASS;
		}

		// Prioritize MAIN_HAND; only allow OFF_HAND if MAIN_HAND does not hold a target container.
		if (hand == InteractionHand.OFF_HAND && isTargetContainer(player.getMainHandItem())) {
			return InteractionResult.PASS;
		}

		// Explicit empty-air raycast check so aiming at any block face falls back to vanilla placement.
		if (!isAimingAtEmptyAir(level, player)) {
			return InteractionResult.PASS;
		}

		UUID playerUuid = player.getUUID();
		boolean useOffhand = hand == InteractionHand.OFF_HAND;
		openHeldOnIntegratedServer(playerUuid, useOffhand);
		openedViaUseItemThisTick = true;
		return InteractionResult.SUCCESS;
	}

	/**
	 * Polled at the end of each client tick by the active loader module to handle
	 * the Open Held Container keybind (and non-right-click Air-Open combos) during gameplay.
	 */
	public static void handleOpenHeldKeyTick() {
		boolean suppressRightClickOverlap = openedViaUseItemThisTick;
		openedViaUseItemThisTick = false;

		handleAirOpenNonRightClickTick();

		boolean isDown = ModKeyMappings.OPEN_HELD.isDown();
		if (!isDown) {
			wasOpenHeldDown = false;
			return;
		}
		if (wasOpenHeldDown) {
			return;
		}
		wasOpenHeldDown = true;

		if (suppressRightClickOverlap && ModKeyMappings.OPEN_HELD.usesRightMouseButton()) {
			return;
		}
		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null || mc.player.isSpectator()) {
			return;
		}
		if (ModKeyMappings.OPEN_HELD.usesRightMouseButton() && !isAimingAtEmptyAir(mc.level, mc.player)) {
			return;
		}
		openHeldFromClient(mc.player);
	}

	private static void handleAirOpenNonRightClickTick() {
		if (!ModKeyMappings.AIR_OPEN_MODIFIER.isEnabled() || ModKeyMappings.AIR_OPEN_MODIFIER.usesRightMouseButton()) {
			wasAirOpenNonRightClickDown = false;
			return;
		}
		boolean isDown = ModKeyMappings.AIR_OPEN_MODIFIER.isDown();
		if (!isDown) {
			wasAirOpenNonRightClickDown = false;
			return;
		}
		if (wasAirOpenNonRightClickDown) {
			return;
		}
		wasAirOpenNonRightClickDown = true;

		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null || mc.player.isSpectator()) {
			return;
		}
		if (!isAimingAtEmptyAir(mc.level, mc.player)) {
			return;
		}
		openHeldFromClient(mc.player);
	}

	private static void openHeldFromClient(Player player) {
		boolean useOffhand;
		if (isTargetContainer(player.getMainHandItem())) {
			useOffhand = false;
		} else if (isTargetContainer(player.getOffhandItem())) {
			useOffhand = true;
		} else {
			return;
		}
		openHeldOnIntegratedServer(player.getUUID(), useOffhand);
	}

	private static void openHeldOnIntegratedServer(UUID playerUuid, boolean useOffhand) {
		SinglePlayerGuard.runOnIntegratedServer(playerUuid, serverPlayer -> {
			if (serverPlayer.isSpectator()) {
				return;
			}
			int invSlot = useOffhand
				? Inventory.SLOT_OFFHAND
				: serverPlayer.getInventory().getSelectedSlot();
			ItemStack stack = serverPlayer.getInventory().getItem(invSlot);
			if (stack.is(Items.ENDER_CHEST)) {
				openHandheldEnderChest(serverPlayer);
			} else if (WorkstationMenus.isWorkstation(stack)) {
				openHandheldWorkstation(serverPlayer, stack);
			} else if (BackingShulkerContainer.isShulkerBox(stack)) {
				openHandheldShulkerBox(serverPlayer, invSlot, stack);
			}
		});
	}

	private static boolean isTargetContainer(ItemStack stack) {
		return stack.is(Items.ENDER_CHEST)
			|| WorkstationMenus.isWorkstation(stack)
			|| BackingShulkerContainer.isShulkerBox(stack);
	}

	private static boolean isAimingAtEmptyAir(Level level, Player player) {
		Vec3 eyePos = player.getEyePosition();
		Vec3 lookVec = player.getViewVector(1.0F);
		double range = player.blockInteractionRange();
		Vec3 endPos = eyePos.add(lookVec.x * range, lookVec.y * range, lookVec.z * range);
		BlockHitResult hit = level.clip(new ClipContext(
			eyePos,
			endPos,
			ClipContext.Block.OUTLINE,
			ClipContext.Fluid.NONE,
			player
		));
		return hit.getType() == HitResult.Type.MISS;
	}

	public static void openHandheldWorkstation(ServerPlayer serverPlayer, ItemStack workstationStack) {
		SessionContext.getOrCreate(serverPlayer.getUUID()).reset();
		SessionContext.clearClientTracking();
		WorkstationMenus.openWorkstation(serverPlayer, workstationStack, serverPlayer::isAlive);
	}

	public static void openHandheldEnderChest(ServerPlayer serverPlayer) {
		SessionContext.getOrCreate(serverPlayer.getUUID()).reset();
		openVirtualEnderChestMenu(serverPlayer);
	}

	public static OptionalInt openVirtualEnderChestMenu(ServerPlayer serverPlayer) {
		OptionalInt openedId = serverPlayer.openMenu(new SimpleMenuProvider(
			(containerId, playerInventory, player) ->
				new VirtualEnderChestMenu(containerId, playerInventory, player.getEnderChestInventory()),
			ENDER_CHEST_TITLE
		));
		if (openedId.isPresent() && ModQolOptions.isContainerSoundsEnabled()) {
			serverPlayer.level().playSound(
				null,
				serverPlayer.getX(),
				serverPlayer.getY(),
				serverPlayer.getZ(),
				SoundEvents.ENDER_CHEST_OPEN,
				SoundSource.PLAYERS,
				0.5F,
				serverPlayer.level().getRandom().nextFloat() * 0.1F + 0.9F
			);
		}
		return openedId;
	}

	private static void openHandheldShulkerBox(ServerPlayer serverPlayer, int invSlot, ItemStack stack) {
		// Opened from air/keybind: Esc closes normally to gameplay rather than opening InventoryScreen.
		SessionContext session = SessionContext.getOrCreate(serverPlayer.getUUID());
		session.reset();
		session.setLockedInvIndex(invSlot);

		Inventory playerInventory = serverPlayer.getInventory();
		BackingShulkerContainer backing = new BackingShulkerContainer(
			() -> playerInventory.getItem(invSlot),
			playerInventory
		);

		serverPlayer.openMenu(new SimpleMenuProvider(
			(containerId, inv, player) ->
				new VirtualShulkerBoxMenu(containerId, inv, backing, invSlot, () -> true),
			stack.getHoverName()
		));
		if (ModQolOptions.isContainerSoundsEnabled()) {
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
}
