package com.easyenderchestmenu.common.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-player container session state on the integrated server as well as
 * lightweight volatile client-side containerId markers for single-player UI hooks.
 */
public final class SessionContext {
	public enum ParentOrigin {
		NONE,
		ENDER_CHEST_HAND,
		ENDER_CHEST_BLOCK,
		PLAYER_INVENTORY
	}

	private static final Map<UUID, SessionContext> SERVER_SESSIONS = new ConcurrentHashMap<>();

	/**
	 * Volatile primitive markers shared safely between the integrated server and
	 * client thread in single-player.
	 */
	private static volatile int clientEnderChestContainerId = -1;
	private static volatile int clientNestedContainerId = -1;
	private static volatile ParentOrigin clientNestedOrigin = ParentOrigin.NONE;
	private static volatile int pendingInventoryReturnContainerId = -1;
	private static volatile boolean hasSavedCursor = false;
	private static volatile double savedCursorX = 0.0;
	private static volatile double savedCursorY = 0.0;

	private ParentOrigin parentOrigin = ParentOrigin.NONE;
	private BlockPos enderChestPos;
	private ResourceKey<Level> enderChestDimension;
	private int lockedInvIndex = -1;
	private int nestedEnderSlot = -1;

	private SessionContext() {
	}

	public static SessionContext getOrCreate(UUID playerUuid) {
		return SERVER_SESSIONS.computeIfAbsent(playerUuid, ignored -> new SessionContext());
	}

	public static SessionContext get(UUID playerUuid) {
		return SERVER_SESSIONS.get(playerUuid);
	}

	public static void clear(UUID playerUuid) {
		SERVER_SESSIONS.remove(playerUuid);
	}

	public static void clearAll() {
		SERVER_SESSIONS.clear();
		clearClientTracking();
		pendingInventoryReturnContainerId = -1;
		hasSavedCursor = false;
	}

	public static void saveClientCursorPosition(double x, double y) {
		savedCursorX = x;
		savedCursorY = y;
		hasSavedCursor = true;
	}

	public static boolean consumeSavedCursorPosition(double[] outXY) {
		if (!hasSavedCursor) {
			return false;
		}
		hasSavedCursor = false;
		outXY[0] = savedCursorX;
		outXY[1] = savedCursorY;
		return true;
	}

	public static void setClientEnderChestContainerId(int containerId) {
		clientEnderChestContainerId = containerId;
		clientNestedContainerId = -1;
		clientNestedOrigin = ParentOrigin.NONE;
	}

	public static boolean isClientEnderChestContainer(int containerId) {
		return containerId >= 0 && clientEnderChestContainerId == containerId;
	}

	public static void setClientNestedInfo(int containerId, ParentOrigin origin) {
		clientNestedContainerId = containerId;
		clientNestedOrigin = origin;
	}

	public static ParentOrigin getClientNestedOrigin(int containerId) {
		if (containerId >= 0 && clientNestedContainerId == containerId) {
			return clientNestedOrigin;
		}
		return ParentOrigin.NONE;
	}

	public static void clearClientTracking() {
		clientEnderChestContainerId = -1;
		clientNestedContainerId = -1;
		clientNestedOrigin = ParentOrigin.NONE;
	}

	public static void setPendingInventoryReturn(int containerId) {
		pendingInventoryReturnContainerId = containerId;
	}

	public static boolean consumePendingInventoryReturn(int containerId) {
		if (pendingInventoryReturnContainerId != -1 && pendingInventoryReturnContainerId == containerId) {
			pendingInventoryReturnContainerId = -1;
			return true;
		}
		return false;
	}

	public void reset() {
		this.parentOrigin = ParentOrigin.NONE;
		this.enderChestPos = null;
		this.enderChestDimension = null;
		this.lockedInvIndex = -1;
		this.nestedEnderSlot = -1;
	}

	public ParentOrigin getParentOrigin() {
		return parentOrigin;
	}

	public void setEnderChestHandOrigin() {
		this.parentOrigin = ParentOrigin.ENDER_CHEST_HAND;
		this.enderChestPos = null;
		this.enderChestDimension = null;
		this.lockedInvIndex = -1;
		this.nestedEnderSlot = -1;
	}

	public void setEnderChestBlockOrigin(BlockPos pos, ResourceKey<Level> dimension) {
		this.parentOrigin = ParentOrigin.ENDER_CHEST_BLOCK;
		this.enderChestPos = pos;
		this.enderChestDimension = dimension;
		this.lockedInvIndex = -1;
		this.nestedEnderSlot = -1;
	}

	public void setPlayerInventoryOrigin(int lockedInvIndex) {
		this.parentOrigin = ParentOrigin.PLAYER_INVENTORY;
		this.enderChestPos = null;
		this.enderChestDimension = null;
		this.lockedInvIndex = lockedInvIndex;
		this.nestedEnderSlot = -1;
	}

	public BlockPos getEnderChestPos() {
		return enderChestPos;
	}

	public ResourceKey<Level> getEnderChestDimension() {
		return enderChestDimension;
	}

	public int getLockedInvIndex() {
		return lockedInvIndex;
	}

	public void setLockedInvIndex(int lockedInvIndex) {
		this.lockedInvIndex = lockedInvIndex;
	}

	public int getNestedEnderSlot() {
		return nestedEnderSlot;
	}

	public void setNestedEnderSlot(int nestedEnderSlot) {
		this.nestedEnderSlot = nestedEnderSlot;
	}
}
