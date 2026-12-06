package com.easyenderchestmenu.neoforge;

import com.easyenderchestmenu.common.EasyEnderchestMenuCommon;
import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.interaction.AirClickHandler;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Thin NeoForge client entrypoint. Registers NeoForge keybinds and events,
 * delegating all behavior to the loader-independent common module.
 */
@Mod(value = "pocket_shulker", dist = Dist.CLIENT)
public final class EasyEnderchestMenuNeoForge {
	public EasyEnderchestMenuNeoForge(IEventBus modBus) {
		EasyEnderchestMenuCommon.init();
		modBus.addListener(EasyEnderchestMenuNeoForge::onRegisterKeyMappings);
		NeoForge.EVENT_BUS.addListener(EasyEnderchestMenuNeoForge::onRightClickItem);
		NeoForge.EVENT_BUS.addListener(EasyEnderchestMenuNeoForge::onClientTickPost);
	}

	private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
		event.registerCategory(ModKeyMappings.CATEGORY);
		ModKeyMappings.registerAll(event::register);
	}

	private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
		InteractionResult result = AirClickHandler.onUseItem(
			event.getEntity(),
			event.getLevel(),
			event.getHand()
		);
		if (result.consumesAction()) {
			event.setCanceled(true);
			event.setCancellationResult(result);
		}
	}

	private static void onClientTickPost(ClientTickEvent.Post event) {
		AirClickHandler.handleOpenHeldKeyTick();
	}
}
