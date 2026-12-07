package com.easyenderchestmenu.common.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Defines Pocket Shulker's configurable keybinds decoupled from vanilla's
 * {@code KeyMapping} registry, supporting key/mouse combos, individual enable
 * toggles, and both in-game and GUI screen contexts.
 */
public final class ModKeyMappings {
	private static final InputConstants.Key KEY_LSHIFT =
		InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LSHIFT);
	private static final InputConstants.Key MOUSE_RIGHT =
		InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT);

	public static final KeyBind PREVIEW = new KeyBind(
		"preview",
		"key.pocket_shulker.preview",
		List.of(KEY_LSHIFT)
	);

	public static final KeyBind AIR_OPEN_MODIFIER = new KeyBind(
		"air_open_modifier",
		"key.pocket_shulker.air_open_modifier",
		List.of(KEY_LSHIFT, MOUSE_RIGHT)
	);

	public static final KeyBind OPEN_HELD = new KeyBind(
		"open_held",
		"key.pocket_shulker.open_held",
		List.of(KEY_LSHIFT, MOUSE_RIGHT)
	);

	public static final KeyBind INV_ENDER_CHEST_MODIFIER = new KeyBind(
		"inv_ender_chest_modifier",
		"key.pocket_shulker.inv_ender_chest_modifier",
		List.of(KEY_LSHIFT, MOUSE_RIGHT)
	);

	public static final KeyBind INV_CRAFTING_TABLE_MODIFIER = new KeyBind(
		"inv_crafting_table_modifier",
		"key.pocket_shulker.inv_crafting_table_modifier",
		List.of(KEY_LSHIFT, MOUSE_RIGHT)
	);

	public static final KeyBind INV_SHULKER_OPEN = new KeyBind(
		"inv_shulker_open",
		"key.pocket_shulker.inv_shulker_open",
		List.of(KEY_LSHIFT, MOUSE_RIGHT)
	);

	public static final KeyBind SHULKER_QUICK_INSERT = new KeyBind(
		"shulker_quick_insert",
		"key.pocket_shulker.shulker_quick_insert",
		List.of(MOUSE_RIGHT)
	);

	public static final KeyBind SHULKER_QUICK_EXTRACT = new KeyBind(
		"shulker_quick_extract",
		"key.pocket_shulker.shulker_quick_extract",
		List.of(MOUSE_RIGHT)
	);

	public static final List<KeyBind> ALL = List.of(
		PREVIEW,
		AIR_OPEN_MODIFIER,
		OPEN_HELD,
		INV_ENDER_CHEST_MODIFIER,
		INV_CRAFTING_TABLE_MODIFIER,
		INV_SHULKER_OPEN,
		SHULKER_QUICK_INSERT,
		SHULKER_QUICK_EXTRACT
	);

	private static final Set<Integer> PRESSED_MOUSE_BUTTONS = ConcurrentHashMap.newKeySet();

	private ModKeyMappings() {
	}

	public static void setMouseButtonState(int button, boolean pressed) {
		if (pressed) {
			PRESSED_MOUSE_BUTTONS.add(button);
		} else {
			PRESSED_MOUSE_BUTTONS.remove(button);
		}
	}

	public static boolean isPreviewKeyDown() {
		return ModQolOptions.isHoverViewShulkerEnabled() || PREVIEW.isDown();
	}

	public static boolean isAirOpenModifierDown() {
		return AIR_OPEN_MODIFIER.isDown();
	}

	public static boolean isOpenHeldKeyDown() {
		return OPEN_HELD.isDown();
	}

	public static boolean isInvEnderChestModifierDown() {
		return INV_ENDER_CHEST_MODIFIER.isDown();
	}

	public static boolean isInvCraftingTableModifierDown() {
		return INV_CRAFTING_TABLE_MODIFIER.isDown();
	}

	public static boolean isShulkerQuickInsertDown() {
		return SHULKER_QUICK_INSERT.isDown();
	}

	public static boolean isShulkerQuickInsertMatch(MouseButtonEvent event) {
		return SHULKER_QUICK_INSERT.matchesMouseClick(event);
	}

	public static boolean isShulkerQuickInsertMatch(KeyEvent event) {
		return SHULKER_QUICK_INSERT.matchesKeyPress(event);
	}

	public static boolean isShulkerQuickExtractDown() {
		return SHULKER_QUICK_EXTRACT.isDown();
	}

	public static boolean isShulkerQuickExtractMatch(MouseButtonEvent event) {
		return SHULKER_QUICK_EXTRACT.matchesMouseClick(event);
	}

	public static boolean isShulkerQuickExtractMatch(KeyEvent event) {
		return SHULKER_QUICK_EXTRACT.matchesKeyPress(event);
	}

	public static void resetAll() {
		for (KeyBind keyBind : ALL) {
			keyBind.reset();
		}
	}

	public static Component formatKeys(List<InputConstants.Key> keys) {
		if (keys == null || keys.isEmpty()) {
			return InputConstants.UNKNOWN.getDisplayName();
		}
		MutableComponent result = Component.empty();
		for (int i = 0; i < keys.size(); i++) {
			if (i > 0) {
				result.append(Component.literal(" + "));
			}
			result.append(keys.get(i).getDisplayName());
		}
		return result;
	}

	private static List<InputConstants.Key> sanitizeKeys(List<InputConstants.Key> rawKeys) {
		if (rawKeys == null || rawKeys.isEmpty()) {
			return List.of();
		}
		Set<InputConstants.Key> deduped = new LinkedHashSet<>();
		for (InputConstants.Key key : rawKeys) {
			if (key != null && !key.equals(InputConstants.UNKNOWN)) {
				deduped.add(key);
			}
		}
		return deduped.isEmpty() ? List.of() : List.copyOf(new ArrayList<>(deduped));
	}

	private static boolean isRawKeyDown(InputConstants.Key bound) {
		if (bound == null || bound.equals(InputConstants.UNKNOWN)) {
			return false;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null) {
			return false;
		}
		int value = bound.getValue();
		if (value == InputConstants.UNKNOWN.getValue()) {
			return false;
		}
		if (bound.getType() == InputConstants.Type.KEYBOARD) {
			return InputConstants.isKeyDown(value);
		}
		if (bound.getType() == InputConstants.Type.MOUSE) {
			if (value == InputConstants.MOUSE_BUTTON_LEFT) {
				return mc.mouseHandler.isLeftPressed();
			}
			if (value == InputConstants.MOUSE_BUTTON_MIDDLE) {
				return mc.mouseHandler.isMiddlePressed();
			}
			if (value == InputConstants.MOUSE_BUTTON_RIGHT) {
				return mc.mouseHandler.isRightPressed();
			}
			return PRESSED_MOUSE_BUTTONS.contains(value);
		}
		return false;
	}

	public static final class KeyBind {
		private final String id;
		private final String translationKey;
		private final List<InputConstants.Key> defaultKeys;
		private List<InputConstants.Key> keys;
		private boolean enabled = true;

		private KeyBind(String id, String translationKey, List<InputConstants.Key> defaultKeys) {
			this.id = id;
			this.translationKey = translationKey;
			this.defaultKeys = sanitizeKeys(defaultKeys);
			this.keys = this.defaultKeys;
		}

		public String getId() {
			return this.id;
		}

		public String getTranslationKey() {
			return this.translationKey;
		}

		public List<InputConstants.Key> getDefaultKeys() {
			return this.defaultKeys;
		}

		public List<InputConstants.Key> getKeys() {
			return this.keys;
		}

		public void setKeys(List<InputConstants.Key> keys) {
			this.keys = sanitizeKeys(keys);
		}

		public void setKey(InputConstants.Key key) {
			this.keys = key == null || key.equals(InputConstants.UNKNOWN)
				? List.of()
				: List.of(key);
		}

		public boolean isUnbound() {
			return this.keys.isEmpty();
		}

		public boolean isEnabled() {
			return this.enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public boolean isDefault() {
			return this.enabled && this.keys.equals(this.defaultKeys);
		}

		public void reset() {
			this.keys = this.defaultKeys;
			this.enabled = true;
		}

		public boolean isDown() {
			if (!this.enabled || this.keys.isEmpty()) {
				return false;
			}
			for (InputConstants.Key key : this.keys) {
				if (!isRawKeyDown(key)) {
					return false;
				}
			}
			return true;
		}

		public boolean matchesMouseClick(MouseButtonEvent event) {
			if (!this.enabled || this.keys.isEmpty() || event == null) {
				return false;
			}
			int lastIndex = this.keys.size() - 1;
			InputConstants.Key trigger = this.keys.get(lastIndex);
			if (trigger.getType() != InputConstants.Type.MOUSE || trigger.getValue() != event.button()) {
				return false;
			}
			for (int i = 0; i < lastIndex; i++) {
				if (!isRawKeyDown(this.keys.get(i))) {
					return false;
				}
			}
			return true;
		}

		public boolean matchesKeyPress(KeyEvent event) {
			if (!this.enabled || this.keys.isEmpty() || event == null) {
				return false;
			}
			int lastIndex = this.keys.size() - 1;
			InputConstants.Key trigger = this.keys.get(lastIndex);
			InputConstants.Key pressed = InputConstants.getKey(event);
			if (!trigger.equals(pressed)) {
				return false;
			}
			for (int i = 0; i < lastIndex; i++) {
				if (!isRawKeyDown(this.keys.get(i))) {
					return false;
				}
			}
			return true;
		}

		public boolean usesRightMouseButton() {
			for (InputConstants.Key key : this.keys) {
				if (key.getType() == InputConstants.Type.MOUSE && key.getValue() == InputConstants.MOUSE_BUTTON_RIGHT) {
					return true;
				}
			}
			return false;
		}

		public boolean matchesUseItem() {
			if (!this.enabled || this.keys.isEmpty() || !usesRightMouseButton()) {
				return false;
			}
			for (InputConstants.Key key : this.keys) {
				if (key.getType() == InputConstants.Type.MOUSE && key.getValue() == InputConstants.MOUSE_BUTTON_RIGHT) {
					continue;
				}
				if (!isRawKeyDown(key)) {
					return false;
				}
			}
			return true;
		}

		public boolean isSameCombo(KeyBind other) {
			return other != null && this.keys.equals(other.keys);
		}

		public Component getDisplayName() {
			return formatKeys(this.keys);
		}
	}
}
