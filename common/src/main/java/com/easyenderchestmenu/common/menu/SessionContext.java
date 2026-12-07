package com.easyenderchestmenu.common.menu;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks per-player container session state on the integrated server (including
 * a parent-screen history stack for arbitrary nested Esc-return ordering) as well
 * as lightweight volatile client-side containerId markers for single-player UI hooks.
 */
public final class SessionContext {
	public enum ParentOrigin {
		NONE,
		ENDER_CHEST_HAND,
		ENDER_CHEST_BLOCK,
		PLAYER_INVENTORY,
		SHULKER_BOX,
		WORKSTATION
	}

	public sealed interface ParentFrame permits
		PlayerInventoryFrame,
		EnderChestHandFrame,
		EnderChestBlockFrame,
		VirtualShulkerFrame,
		BlockShulkerFrame,
		WorkstationFrame {
		ParentOrigin origin();
	}

	public record PlayerInventoryFrame() implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.PLAYER_INVENTORY;
		}
	}

	public record EnderChestHandFrame() implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.ENDER_CHEST_HAND;
		}
	}

	public record EnderChestBlockFrame(BlockPos pos, ResourceKey<Level> dimension) implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.ENDER_CHEST_BLOCK;
		}
	}

	public record VirtualShulkerFrame(int lockedInvIndex, int nestedEnderSlot, Component title) implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.SHULKER_BOX;
		}
	}

	public record BlockShulkerFrame(BlockPos pos, ResourceKey<Level> dimension) implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.SHULKER_BOX;
		}
	}

	public record WorkstationFrame(ItemStack workstationStack) implements ParentFrame {
		@Override
		public ParentOrigin origin() {
			return ParentOrigin.WORKSTATION;
		}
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
	private static volatile List<ItemStack> clientEnderChestSnapshot = List.of();
	private static volatile long lastEnderChestSnapshotRefreshMs = 0L;

	private final Deque<ParentFrame> parentStack = new ArrayDeque<>();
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
		clientEnderChestSnapshot = List.of();
		lastEnderChestSnapshotRefreshMs = 0L;
	}

	public static void updateClientEnderChestSnapshot(Container enderChest) {
		if (enderChest == null) {
			clientEnderChestSnapshot = List.of();
			return;
		}
		int size = Math.min(27, enderChest.getContainerSize());
		List<ItemStack> copy = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			copy.add(enderChest.getItem(i).copy());
		}
		clientEnderChestSnapshot = List.copyOf(copy);
	}

	public static NonNullList<ItemStack> getClientEnderChestSnapshot() {
		NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
		List<ItemStack> snapshot = clientEnderChestSnapshot;
		for (int i = 0; i < Math.min(27, snapshot.size()); i++) {
			items.set(i, snapshot.get(i));
		}
		return items;
	}

	public static void requestEnderChestSnapshotIfStale(UUID playerUuid) {
		long now = System.currentTimeMillis();
		if (now - lastEnderChestSnapshotRefreshMs < 200L) {
			return;
		}
		lastEnderChestSnapshotRefreshMs = now;
		SinglePlayerGuard.runOnIntegratedServer(
			playerUuid,
			serverPlayer -> updateClientEnderChestSnapshot(serverPlayer.getEnderChestInventory())
		);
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
		if (clientNestedContainerId != containerId) {
			clientNestedContainerId = -1;
			clientNestedOrigin = ParentOrigin.NONE;
		}
	}

	public static boolean isClientEnderChestContainer(int containerId) {
		return containerId >= 0 && clientEnderChestContainerId == containerId;
	}

	public static void setClientNestedInfo(int containerId, ParentOrigin origin) {
		clientNestedContainerId = containerId;
		clientNestedOrigin = origin == null ? ParentOrigin.NONE : origin;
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
		this.parentStack.clear();
		this.enderChestPos = null;
		this.enderChestDimension = null;
		this.lockedInvIndex = -1;
		this.nestedEnderSlot = -1;
	}

	public void clearParentStack() {
		this.parentStack.clear();
	}

	public void pushParent(ParentFrame frame) {
		if (frame != null) {
			this.parentStack.push(frame);
		}
	}

	public ParentFrame popParent() {
		return this.parentStack.isEmpty() ? null : this.parentStack.pop();
	}

	public ParentFrame peekParent() {
		return this.parentStack.peek();
	}

	public ParentOrigin getTopParentOrigin() {
		ParentFrame top = this.parentStack.peek();
		return top == null ? ParentOrigin.NONE : top.origin();
	}

	public void setEnderChestBlockOrigin(BlockPos pos, ResourceKey<Level> dimension) {
		this.parentStack.clear();
		this.enderChestPos = pos;
		this.enderChestDimension = dimension;
		this.lockedInvIndex = -1;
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
