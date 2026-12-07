package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.client.ModQolOptions;
import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.tooltip.ShulkerTooltipComponent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Provides the 9x3 visual Shulker Box tooltip image when Shift is held and
 * suppresses vanilla's redundant container text lines while the grid is shown.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void easyenderchest$onGetTooltipImage(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if (Block.byItem(self.getItem()) instanceof ShulkerBoxBlock shulkerBlock && ModKeyMappings.isPreviewKeyDown()) {
			cir.setReturnValue(Optional.of(new ShulkerTooltipComponent(self, shulkerBlock.getColor())));
		} else if (self.is(Items.ENDER_CHEST)
			&& ModQolOptions.isHoverViewEnderChestEnabled()
			&& SinglePlayerGuard.isSinglePlayerClient()) {
			cir.setReturnValue(Optional.of(new ShulkerTooltipComponent(SessionContext.getClientEnderChestSnapshot())));
		}
	}

	@Inject(
		method = "addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private <T> void easyenderchest$suppressContainerTextWhenShift(
		DataComponentType<T> componentType,
		Item.TooltipContext context,
		TooltipDisplay display,
		Consumer<Component> consumer,
		TooltipFlag flag,
		CallbackInfo ci
	) {
		if (componentType == DataComponents.CONTAINER) {
			ItemStack self = (ItemStack) (Object) this;
			if (Block.byItem(self.getItem()) instanceof ShulkerBoxBlock && ModKeyMappings.isPreviewKeyDown()) {
				ci.cancel();
			}
		}
	}
}
