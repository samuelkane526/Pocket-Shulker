package com.easyenderchestmenu.fabric;

import com.easyenderchestmenu.common.EasyEnderchestMenuCommon;
import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.interaction.AirClickHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.UseItemCallback;

/**
 * Thin Fabric client entrypoint. Registers Fabric-specific event hooks and
 * keybinds, delegating all behavior to the loader-independent common module.
 */
public final class EasyEnderchestMenuFabric implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EasyEnderchestMenuCommon.init();
		ModKeyMappings.registerAll(KeyMappingHelper::registerKeyMapping);
		UseItemCallback.EVENT.register(AirClickHandler::onUseItem);
		ClientTickEvents.END_CLIENT_TICK.register(client -> AirClickHandler.handleOpenHeldKeyTick());
	}
}
