package com.easyenderchestmenu.neoforge;

import com.easyenderchestmenu.common.EasyEnderchestMenuCommon;
import com.easyenderchestmenu.common.client.PocketShulkerConfigScreen;
import com.easyenderchestmenu.common.interaction.AirClickHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Thin NeoForge client entrypoint. Registers NeoForge config screen, commands,
 * and events, delegating all behavior to the loader-independent common module.
 */
@Mod(value = "pocket_shulker", dist = Dist.CLIENT)
public final class EasyEnderchestMenuNeoForge {
	public EasyEnderchestMenuNeoForge(IEventBus modBus, ModContainer modContainer) {
		EasyEnderchestMenuCommon.init();
		modContainer.registerExtensionPoint(
			IConfigScreenFactory.class,
			(container, parent) -> new PocketShulkerConfigScreen(parent)
		);
		NeoForge.EVENT_BUS.addListener(EasyEnderchestMenuNeoForge::onRightClickItem);
		NeoForge.EVENT_BUS.addListener(EasyEnderchestMenuNeoForge::onRegisterClientCommands);
		NeoForge.EVENT_BUS.addListener(EasyEnderchestMenuNeoForge::onClientTickPost);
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

	private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
		event.getDispatcher().register(
			Commands.literal("pocketshulker").executes(context -> {
				AirClickHandler.requestOpenConfigScreen();
				return 1;
			})
		);
	}

	private static void onClientTickPost(ClientTickEvent.Post event) {
		if (AirClickHandler.consumePendingConfigScreen()) {
			Minecraft.getInstance().setScreenAndShow(new PocketShulkerConfigScreen(null));
		}
		AirClickHandler.handleOpenHeldKeyTick();
	}
}
