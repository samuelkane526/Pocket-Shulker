package com.easyenderchestmenu.fabric;

import com.easyenderchestmenu.common.EasyEnderchestMenuCommon;
import com.easyenderchestmenu.common.client.PocketShulkerConfigScreen;
import com.easyenderchestmenu.common.interaction.AirClickHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

/**
 * Thin Fabric client entrypoint. Registers Fabric-specific event hooks and
 * client commands, delegating all behavior to the loader-independent common module.
 */
public final class EasyEnderchestMenuFabric implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EasyEnderchestMenuCommon.init();
		UseItemCallback.EVENT.register(AirClickHandler::onUseItem);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommands.literal("pocketshulker").executes(context -> {
				AirClickHandler.requestOpenConfigScreen();
				return 1;
			}))
		);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (AirClickHandler.consumePendingConfigScreen()) {
				client.setScreenAndShow(new PocketShulkerConfigScreen(null));
			}
			AirClickHandler.handleOpenHeldKeyTick();
		});
	}
}
