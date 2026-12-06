package com.easyenderchestmenu.common.guard;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Enforces single-player-only execution and provides safe dispatch to the
 * local integrated server. All hooks must consult these guards so remote
 * multiplayer sessions fall back to untouched vanilla behavior.
 */
public final class SinglePlayerGuard {
	private SinglePlayerGuard() {
	}

	/**
	 * Returns true only when the client is actively in a local single-player world
	 * backed by an integrated server.
	 */
	public static boolean isSinglePlayerClient() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return false;
		}
		MinecraftServer server = mc.getSingleplayerServer();
		return server != null && !server.isDedicatedServer();
	}

	/**
	 * Returns true only when the given logical player is a ServerPlayer running on
	 * a local integrated (non-dedicated) server.
	 */
	public static boolean isIntegratedServerPlayer(Player player) {
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		MinecraftServer server = serverPlayer.level().getServer();
		return server != null && !server.isDedicatedServer();
	}

	/**
	 * Schedules an authoritative server action on the local integrated server thread.
	 * Callers MUST extract all primitive values (UUID, containerId, slotIndex, BlockPos, etc.)
	 * on the client thread before invoking this method, and never capture client Screen,
	 * AbstractContainerMenu, Player, or Level instances inside {@code action}.
	 */
	public static void runOnIntegratedServer(UUID playerUuid, Consumer<ServerPlayer> action) {
		if (!isSinglePlayerClient() || playerUuid == null) {
			return;
		}
		MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
		if (server == null || server.isDedicatedServer()) {
			return;
		}
		server.execute(() -> {
			ServerPlayer serverPlayer = server.getPlayerList().getPlayer(playerUuid);
			if (serverPlayer != null && !server.isDedicatedServer()) {
				action.accept(serverPlayer);
			}
		});
	}
}
