package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.client.ModQolOptions;
import com.easyenderchestmenu.common.client.ShulkerScrollState;
import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.interaction.NestedShulkerHandler;
import com.easyenderchestmenu.common.interaction.QuickExtractHandler;
import com.easyenderchestmenu.common.interaction.QuickInsertHandler;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.SessionContext.ParentOrigin;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import com.easyenderchestmenu.common.menu.WorkstationMenus;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.UUID;

/**
 * Intercepts clicks, key presses, and scroll events on Shulker Boxes, Ender Chests,
 * and portable workstations inside supported screens, and handles Esc return to
 * the parent screen.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> {
	@Shadow
	@Final
	protected T menu;

	@Shadow
	protected Slot hoveredSlot;

	@Shadow
	protected abstract List<Component> getTooltipFromContainerItem(ItemStack stack);

	private boolean easyenderchest$suppressNextRelease;

	@Inject(method = "extractTooltip", at = @At("HEAD"))
	private void easyenderchest$syncHoveredShulkerForTooltip(
		GuiGraphicsExtractor graphics,
		int mouseX,
		int mouseY,
		CallbackInfo ci
	) {
		boolean singlePlayer = SinglePlayerGuard.isSinglePlayerClient();
		boolean eligible = singlePlayer
			&& this.hoveredSlot != null
			&& this.easyenderchest$isScrollEligibleSlot(this.hoveredSlot);
		ShulkerScrollState.updateHoveredSlot(this.menu.containerId, this.hoveredSlot, eligible);

		if (singlePlayer
			&& this.hoveredSlot != null
			&& this.hoveredSlot.getItem().is(Items.ENDER_CHEST)
			&& ModQolOptions.isHoverViewEnderChestEnabled()) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				SessionContext.requestEnderChestSnapshotIfStale(mc.player.getUUID());
			}
		}

		if (singlePlayer
			&& !this.menu.getCarried().isEmpty()
			&& this.hoveredSlot != null
			&& this.hoveredSlot.hasItem()) {
			ItemStack hoveredStack = this.hoveredSlot.getItem();
			boolean showShulker = BackingShulkerContainer.isShulkerBox(hoveredStack)
				&& ModKeyMappings.isPreviewKeyDown();
			boolean showEnderChest = hoveredStack.is(Items.ENDER_CHEST)
				&& ModQolOptions.isHoverViewEnderChestEnabled();
			if (showShulker || showEnderChest) {
				graphics.setTooltipForNextFrame(
					Minecraft.getInstance().font,
					this.getTooltipFromContainerItem(hoveredStack),
					hoveredStack.getTooltipImage(),
					mouseX,
					mouseY
				);
			}
		}
	}

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onMouseScrolled(
		double mouseX,
		double mouseY,
		double scrollX,
		double scrollY,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (!SinglePlayerGuard.isSinglePlayerClient()
			|| scrollY == 0.0
			|| this.hoveredSlot == null) {
			return;
		}
		if (!this.easyenderchest$isScrollEligibleSlot(this.hoveredSlot)) {
			return;
		}
		ItemStack hoveredStack = this.hoveredSlot.getItem();
		boolean isShulker = BackingShulkerContainer.isShulkerBox(hoveredStack)
			&& ModKeyMappings.SHULKER_QUICK_EXTRACT.isEnabled();
		boolean isEnderChest = hoveredStack.is(Items.ENDER_CHEST)
			&& ModQolOptions.isHoverViewEnderChestEnabled();
		if (!isShulker && !isEnderChest) {
			return;
		}
		boolean shiftDown = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
			|| InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
		if (ShulkerScrollState.scroll(this.menu.containerId, this.hoveredSlot, scrollY, !shiftDown)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onMouseClicked(
		MouseButtonEvent event,
		boolean isDoubleClick,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		if (this.easyenderchest$handleSlotAction(
			ModKeyMappings.INV_CRAFTING_TABLE_MODIFIER.matchesMouseClick(event),
			ModKeyMappings.INV_ENDER_CHEST_MODIFIER.matchesMouseClick(event),
			ModKeyMappings.INV_SHULKER_OPEN.matchesMouseClick(event),
			ModKeyMappings.isShulkerQuickInsertMatch(event),
			ModKeyMappings.isShulkerQuickExtractMatch(event)
		)) {
			this.easyenderchest$suppressNextRelease = true;
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onMouseReleased(
		MouseButtonEvent event,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (this.easyenderchest$suppressNextRelease) {
			this.easyenderchest$suppressNextRelease = false;
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		if (event.isEscape()) {
			if (!((Object) this instanceof ShulkerBoxScreen)
				&& !((Object) this instanceof ContainerScreen)
				&& !this.easyenderchest$isWorkstationScreen()) {
				return;
			}
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null) {
				return;
			}

			int containerId = this.menu.containerId;
			ParentOrigin nestedOrigin = SessionContext.getClientNestedOrigin(containerId);
			if (nestedOrigin == ParentOrigin.NONE) {
				return;
			}
			if (!ModQolOptions.isEscReturnsToParentEnabled()) {
				SessionContext.clearClientTracking();
				return;
			}

			UUID playerUuid = mc.player.getUUID();
			SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
			if (nestedOrigin == ParentOrigin.PLAYER_INVENTORY) {
				SessionContext.setPendingInventoryReturn(containerId);
			}
			NestedShulkerHandler.returnToParent(playerUuid, containerId);
			cir.setReturnValue(true);
			return;
		}

		if (this.easyenderchest$handleSlotAction(
			ModKeyMappings.INV_CRAFTING_TABLE_MODIFIER.matchesKeyPress(event),
			ModKeyMappings.INV_ENDER_CHEST_MODIFIER.matchesKeyPress(event),
			ModKeyMappings.INV_SHULKER_OPEN.matchesKeyPress(event),
			ModKeyMappings.isShulkerQuickInsertMatch(event),
			ModKeyMappings.isShulkerQuickExtractMatch(event)
		)) {
			cir.setReturnValue(true);
		}
	}

	private boolean easyenderchest$isWorkstationScreen() {
		Object self = this;
		return self instanceof CraftingScreen
			|| self instanceof StonecutterScreen
			|| self instanceof SmithingScreen
			|| self instanceof LoomScreen;
	}

	private boolean easyenderchest$isScrollEligibleSlot(Slot slot) {
		if ((Object) this instanceof CreativeModeInventoryScreen) {
			return false;
		}
		if (slot.container instanceof Inventory) {
			return true;
		}
		return ((Object) this instanceof ContainerScreen)
			&& SessionContext.isClientEnderChestContainer(this.menu.containerId);
	}

	private boolean easyenderchest$handleSlotAction(
		boolean matchWorkstation,
		boolean matchEnderChest,
		boolean matchShulkerOpen,
		boolean matchQuickInsert,
		boolean matchQuickExtract
	) {
		if ((Object) this instanceof CreativeModeInventoryScreen) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || this.hoveredSlot == null) {
			return false;
		}

		boolean isEnderChest = ((Object) this instanceof ContainerScreen)
			&& SessionContext.isClientEnderChestContainer(this.menu.containerId);

		ItemStack hoveredStack = this.hoveredSlot.getItem();
		ItemStack carried = this.menu.getCarried();

		if (carried.isEmpty() && WorkstationMenus.isWorkstation(hoveredStack) && matchWorkstation) {
			UUID playerUuid = mc.player.getUUID();
			int containerId = this.menu.containerId;
			int menuSlotIndex = this.hoveredSlot.index;
			SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
			NestedShulkerHandler.openWorkstationFromScreen(playerUuid, containerId, menuSlotIndex);
			return true;
		}

		if (hoveredStack.is(Items.ENDER_CHEST)) {
			UUID playerUuid = mc.player.getUUID();
			int containerId = this.menu.containerId;
			int menuSlotIndex = this.hoveredSlot.index;
			if (carried.isEmpty() && matchEnderChest) {
				SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
				NestedShulkerHandler.openEnderChestFromScreen(playerUuid, containerId, menuSlotIndex);
				return true;
			}
			if (ModQolOptions.isHoverViewEnderChestEnabled()) {
				if (carried.isEmpty()) {
					if (matchQuickExtract && ShulkerScrollState.hasScrolledOnEnderChest()) {
						int selectedSlot = ShulkerScrollState.getSelectedEnderChestSlot();
						if (selectedSlot >= 0) {
							QuickExtractHandler.quickExtractFromEnderChest(
								playerUuid,
								containerId,
								menuSlotIndex,
								selectedSlot
							);
							ShulkerScrollState.resetSelection();
							return true;
						}
					}
					return false;
				}
				if (matchQuickInsert) {
					QuickInsertHandler.quickInsertIntoEnderChest(playerUuid, containerId, menuSlotIndex);
					return true;
				}
			}
			return false;
		}

		if (!BackingShulkerContainer.isShulkerBox(hoveredStack)) {
			return false;
		}

		boolean isPlayerInvSlot = this.hoveredSlot.container instanceof Inventory;
		boolean isEnderChestSlot = isEnderChest && !isPlayerInvSlot;
		if (!isPlayerInvSlot && !isEnderChestSlot) {
			return false;
		}

		int slotIndex = this.hoveredSlot.getContainerSlot();
		if (isPlayerInvSlot
			&& this.menu instanceof VirtualShulkerBoxMenu virtualShulker
			&& virtualShulker.getLockedInvIndex() == slotIndex) {
			return false;
		}

		UUID playerUuid = mc.player.getUUID();
		int containerId = this.menu.containerId;

		if (carried.isEmpty()) {
			if (matchShulkerOpen) {
				if (isEnderChestSlot) {
					SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
					NestedShulkerHandler.openFromEnderChest(playerUuid, containerId, slotIndex);
					return true;
				}
				SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
				NestedShulkerHandler.openFromPlayerInventory(playerUuid, containerId, slotIndex);
				return true;
			}
			if (matchQuickExtract) {
				int extractSlot = ShulkerScrollState.resolveShulkerExtractSlot(hoveredStack);
				if (extractSlot >= 0) {
					QuickExtractHandler.quickExtract(playerUuid, containerId, isEnderChestSlot, slotIndex, extractSlot);
					ShulkerScrollState.resetSelection();
					return true;
				}
			}
		} else if (!BackingShulkerContainer.isAnyShulkerBoxItem(carried) && matchQuickInsert) {
			QuickInsertHandler.quickInsert(playerUuid, containerId, isEnderChestSlot, slotIndex);
			return true;
		}
		return false;
	}
}
