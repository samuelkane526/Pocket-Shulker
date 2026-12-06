package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.interaction.NestedShulkerHandler;
import com.easyenderchestmenu.common.interaction.QuickInsertHandler;
import com.easyenderchestmenu.common.menu.BackingShulkerContainer;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.SessionContext.ParentOrigin;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Intercepts right-clicks on Shulker Boxes inside InventoryScreen and verified
 * Ender Chest ContainerScreens (for nested opening or bundle-style quick insertion),
 * and intercepts Esc inside nested ShulkerBoxScreens to return to the parent screen.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin<T extends AbstractContainerMenu> {
	@Shadow
	@Final
	protected T menu;

	@Shadow
	protected Slot hoveredSlot;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onMouseClicked(
		MouseButtonEvent event,
		boolean isDoubleClick,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (!SinglePlayerGuard.isSinglePlayerClient() || event.button() != InputConstants.MOUSE_BUTTON_RIGHT) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || this.hoveredSlot == null) {
			return;
		}

		// Strictly restrict player-inventory hooks to survival InventoryScreen (exclude CreativeModeInventoryScreen).
		boolean isSurvivalInv = (Object) this instanceof InventoryScreen;
		boolean isEnderChest = ((Object) this instanceof ContainerScreen)
			&& SessionContext.isClientEnderChestContainer(this.menu.containerId);
		if (!isSurvivalInv && !isEnderChest) {
			return;
		}

		ItemStack hoveredStack = this.hoveredSlot.getItem();
		ItemStack carried = this.menu.getCarried();

		// Shift + Right-Click an Ender Chest (single or stack) in survival InventoryScreen opens Ender Chest GUI.
		if (isSurvivalInv && carried.isEmpty() && hoveredStack.is(Items.ENDER_CHEST) && mc.hasShiftDown()) {
			UUID playerUuid = mc.player.getUUID();
			int containerId = this.menu.containerId;
			int slotIndex = this.hoveredSlot.getContainerSlot();
			SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
			NestedShulkerHandler.openEnderChestFromInventory(playerUuid, containerId, slotIndex);
			cir.setReturnValue(true);
			return;
		}

		if (!BackingShulkerContainer.isShulkerBox(hoveredStack)) {
			return;
		}

		boolean isEnderChestSlot = isEnderChest && !(this.hoveredSlot.container instanceof Inventory);
		if (!isEnderChestSlot && !isSurvivalInv) {
			return;
		}

		UUID playerUuid = mc.player.getUUID();
		int containerId = this.menu.containerId;
		int slotIndex = this.hoveredSlot.getContainerSlot();

		if (carried.isEmpty()) {
			if (isEnderChestSlot) {
				SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
				NestedShulkerHandler.openFromEnderChest(playerUuid, containerId, slotIndex);
				cir.setReturnValue(true);
			} else if (isSurvivalInv) {
				SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
				NestedShulkerHandler.openFromPlayerInventory(playerUuid, containerId, slotIndex);
				cir.setReturnValue(true);
			}
		} else if (!BackingShulkerContainer.isAnyShulkerBoxItem(carried)) {
			QuickInsertHandler.quickInsert(playerUuid, containerId, isEnderChestSlot, slotIndex);
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (!SinglePlayerGuard.isSinglePlayerClient() || !event.isEscape()) {
			return;
		}
		if (!((Object) this instanceof ShulkerBoxScreen)) {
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

		UUID playerUuid = mc.player.getUUID();
		SessionContext.saveClientCursorPosition(mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
		if (nestedOrigin == ParentOrigin.PLAYER_INVENTORY) {
			SessionContext.setPendingInventoryReturn(containerId);
		}
		NestedShulkerHandler.returnToParent(playerUuid, containerId);
		cir.setReturnValue(true);
	}
}
