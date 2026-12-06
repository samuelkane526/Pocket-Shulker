package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.easyenderchestmenu.common.menu.VirtualShulkerBoxMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

/**
 * Tracks the containerId of genuine Ender Chest menus opened on the integrated
 * server so regular 27-slot wooden chests (even renamed "Ender Chest") are
 * never misidentified on the client.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "openMenu", at = @At("RETURN"))
	private void easyenderchest$onOpenMenu(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (!SinglePlayerGuard.isIntegratedServerPlayer(self) || cir.getReturnValue().isEmpty()) {
			return;
		}
		int openedId = cir.getReturnValue().getAsInt();
		if (self.containerMenu instanceof ChestMenu chestMenu
			&& chestMenu.getContainer() instanceof PlayerEnderChestContainer) {
			SessionContext.setClientEnderChestContainerId(openedId);
		} else if (!(self.containerMenu instanceof VirtualShulkerBoxMenu)) {
			SessionContext.clearClientTracking();
		}
	}
}
