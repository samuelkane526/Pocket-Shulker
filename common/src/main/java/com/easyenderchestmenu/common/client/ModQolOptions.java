package com.easyenderchestmenu.common.client;

import java.util.List;

/**
 * Defines toggleable Quality of Life (QOL) settings for Pocket Shulker,
 * persisted alongside keybinds in {@code config/pocket-shulker.json}.
 */
public final class ModQolOptions {
	public static final QolOption CONTAINER_SOUNDS = new QolOption(
		"container_sounds",
		"pocket_shulker.qol.container_sounds",
		true
	);

	public static final QolOption ESC_RETURNS_TO_PARENT = new QolOption(
		"esc_returns_to_parent",
		"pocket_shulker.qol.esc_returns_to_parent",
		true
	);

	public static final QolOption HOVER_VIEW_SHULKER = new QolOption(
		"hover_view_shulker",
		"pocket_shulker.qol.hover_view_shulker",
		true
	);

	public static final QolOption HOVER_VIEW_ENDER_CHEST = new QolOption(
		"hover_view_ender_chest",
		"pocket_shulker.qol.hover_view_ender_chest",
		false
	);

	public static final List<QolOption> ALL = List.of(
		CONTAINER_SOUNDS,
		ESC_RETURNS_TO_PARENT,
		HOVER_VIEW_SHULKER,
		HOVER_VIEW_ENDER_CHEST
	);

	private ModQolOptions() {
	}

	public static boolean isContainerSoundsEnabled() {
		return CONTAINER_SOUNDS.isEnabled();
	}

	public static boolean isEscReturnsToParentEnabled() {
		return ESC_RETURNS_TO_PARENT.isEnabled();
	}

	public static boolean isHoverViewShulkerEnabled() {
		return HOVER_VIEW_SHULKER.isEnabled();
	}

	public static boolean isHoverViewEnderChestEnabled() {
		return HOVER_VIEW_ENDER_CHEST.isEnabled();
	}

	public static void resetAll() {
		for (QolOption option : ALL) {
			option.reset();
		}
	}

	public static final class QolOption {
		private final String id;
		private final String translationKey;
		private final boolean defaultValue;
		private volatile boolean enabled;

		private QolOption(String id, String translationKey, boolean defaultValue) {
			this.id = id;
			this.translationKey = translationKey;
			this.defaultValue = defaultValue;
			this.enabled = defaultValue;
		}

		public String getId() {
			return this.id;
		}

		public String getTranslationKey() {
			return this.translationKey;
		}

		public boolean getDefaultValue() {
			return this.defaultValue;
		}

		public boolean isEnabled() {
			return this.enabled;
		}

		public void setEnabled(boolean enabled) {
			this.enabled = enabled;
		}

		public boolean isDefault() {
			return this.enabled == this.defaultValue;
		}

		public void reset() {
			this.enabled = this.defaultValue;
		}
	}
}
