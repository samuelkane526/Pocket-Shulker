package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.SessionContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Re-opens survival InventoryScreen only after the integrated server's
 * ClientboundContainerClosePacket has been processed, preventing the close
 * packet from immediately shutting the newly opened InventoryScreen.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "handleContainerClose", at = @At("TAIL"))
	private void easyenderchest$onHandleContainerClose(ClientboundContainerClosePacket packet, CallbackInfo ci) {
		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		int closedId = packet.getContainerId();
		if (SessionContext.consumePendingInventoryReturn(closedId)) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				mc.setScreenAndShow(new InventoryScreen(mc.player));
			}
		}
	}
}
