package com.easyenderchestmenu.common.client;

import com.easyenderchestmenu.common.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;

/**
 * Defines Pocket Shulker's configurable keybinds using pure Mojang mappings.
 * Loader modules register these via {@link #registerAll(Consumer)}.
 */
public final class ModKeyMappings {
	public static final Category CATEGORY = Category.register(
		Identifier.fromNamespaceAndPath("pocket_shulker", "main")
	);

	public static final KeyMapping PREVIEW = new KeyMapping(
		"key.pocket_shulker.preview",
		InputConstants.Type.KEYBOARD,
		InputConstants.KEY_LSHIFT,
		CATEGORY
	);

	public static final KeyMapping AIR_OPEN_MODIFIER = new KeyMapping(
		"key.pocket_shulker.air_open_modifier",
		InputConstants.Type.KEYBOARD,
		InputConstants.KEY_LSHIFT,
		CATEGORY
	);

	public static final KeyMapping OPEN_HELD = new KeyMapping(
		"key.pocket_shulker.open_held",
		InputConstants.Type.KEYBOARD,
		InputConstants.UNKNOWN.getValue(),
		CATEGORY
	);

	private ModKeyMappings() {
	}

	public static void registerAll(Consumer<KeyMapping> registrar) {
		registrar.accept(PREVIEW);
		registrar.accept(AIR_OPEN_MODIFIER);
		registrar.accept(OPEN_HELD);
	}

	public static boolean isPreviewKeyDown() {
		return isRawKeyDown(PREVIEW);
	}

	public static boolean isAirOpenModifierDown() {
		return isRawKeyDown(AIR_OPEN_MODIFIER);
	}

	/**
	 * Checks the raw OS key state for the bound key, which works even when
	 * a GUI screen is open and Minecraft suppresses {@link KeyMapping#isDown()}.
	 */
	private static boolean isRawKeyDown(KeyMapping mapping) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.getWindow() == null || mapping == null || mapping.isUnbound()) {
			return false;
		}
		InputConstants.Key bound = ((KeyMappingAccessor) mapping).easyenderchest$getBoundKey();
		if (bound == null || bound.getType() != InputConstants.Type.KEYBOARD) {
			return false;
		}
		int value = bound.getValue();
		if (value == InputConstants.UNKNOWN.getValue()) {
			return false;
		}
		return InputConstants.isKeyDown(value);
	}
}
