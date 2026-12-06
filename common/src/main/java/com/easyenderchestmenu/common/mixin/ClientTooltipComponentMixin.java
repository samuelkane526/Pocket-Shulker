package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.tooltip.ClientShulkerTooltipComponent;
import com.easyenderchestmenu.common.tooltip.ShulkerTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Maps {@link ShulkerTooltipComponent} to {@link ClientShulkerTooltipComponent}
 * directly inside vanilla's tooltip pipeline without any loader-specific callback.
 */
@Mixin(ClientTooltipComponent.class)
public interface ClientTooltipComponentMixin {
	@Inject(
		method = "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;",
		at = @At("HEAD"),
		cancellable = true
	)
	private static void easyenderchest$createShulkerTooltip(
		TooltipComponent component,
		CallbackInfoReturnable<ClientTooltipComponent> cir
	) {
		if (component instanceof ShulkerTooltipComponent shulkerTooltip) {
			cir.setReturnValue(new ClientShulkerTooltipComponent(shulkerTooltip));
		}
	}
}
