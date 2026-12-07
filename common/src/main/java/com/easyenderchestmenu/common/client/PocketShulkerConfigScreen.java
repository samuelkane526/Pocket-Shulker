package com.easyenderchestmenu.common.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Native vanilla-styled configuration screen for Pocket Shulker keybinds.
 */
public final class PocketShulkerConfigScreen extends Screen {
	private final Screen parent;
	private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
	private final Set<InputConstants.Key> pendingModifiers = new LinkedHashSet<>();
	private KeyBindList keyBindList;
	private Button resetAllButton;
	private ModKeyMappings.KeyBind selectedKey;

	public PocketShulkerConfigScreen(Screen parent) {
		super(Component.translatable("pocket_shulker.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.layout.addTitleHeader(this.title, this.font);
		this.keyBindList = this.layout.addToContents(new KeyBindList(this.minecraft));

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		this.resetAllButton = footer.addChild(Button.builder(
			Component.translatable("pocket_shulker.config.reset_all"),
			button -> {
				ModKeyMappings.resetAll();
				ModQolOptions.resetAll();
				PocketShulkerConfig.save();
				this.clearSelection();
				this.refreshEntries();
			}
		).build());
		footer.addChild(Button.builder(
			Component.translatable("pocket_shulker.config.done"),
			button -> this.onClose()
		).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
		this.refreshEntries();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		if (this.keyBindList != null) {
			this.keyBindList.updateSize(this.width, this.layout);
		}
	}

	@Override
	public void onClose() {
		this.clearSelection();
		if (this.minecraft != null) {
			this.minecraft.setScreenAndShow(this.parent);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
		if (this.selectedKey != null) {
			InputConstants.Key mouseKey = InputConstants.Type.MOUSE.getOrCreate(event.button());
			List<InputConstants.Key> combo = new ArrayList<>(this.pendingModifiers);
			combo.add(mouseKey);
			this.selectedKey.setKeys(combo);
			this.finishSelection();
			return true;
		}
		return super.mouseClicked(event, isDoubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.selectedKey != null) {
			if (event.isEscape()) {
				this.selectedKey.setKeys(List.of());
				this.finishSelection();
				return true;
			}
			InputConstants.Key key = InputConstants.getKey(event);
			if (isModifierKey(key)) {
				this.pendingModifiers.add(key);
				this.refreshEntries();
				return true;
			}
			List<InputConstants.Key> combo = new ArrayList<>(this.pendingModifiers);
			combo.add(key);
			this.selectedKey.setKeys(combo);
			this.finishSelection();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (this.selectedKey != null) {
			InputConstants.Key key = InputConstants.getKey(event);
			if (this.pendingModifiers.contains(key)) {
				this.selectedKey.setKeys(List.copyOf(this.pendingModifiers));
				this.finishSelection();
				return true;
			}
		}
		return super.keyReleased(event);
	}

	private void clearSelection() {
		this.selectedKey = null;
		this.pendingModifiers.clear();
	}

	private void finishSelection() {
		if (this.selectedKey == ModKeyMappings.PREVIEW) {
			ModQolOptions.HOVER_VIEW_SHULKER.setEnabled(false);
		}
		this.clearSelection();
		PocketShulkerConfig.save();
		this.refreshEntries();
	}

	private static boolean isModifierKey(InputConstants.Key key) {
		if (key == null || key.getType() != InputConstants.Type.KEYBOARD) {
			return false;
		}
		int value = key.getValue();
		if (value == InputConstants.KEY_LSHIFT
			|| value == InputConstants.KEY_RSHIFT
			|| value == InputConstants.KEY_LCONTROL
			|| value == InputConstants.KEY_RCONTROL
			|| value == InputConstants.KEY_LALT
			|| value == InputConstants.KEY_RALT) {
			return true;
		}
		String name = key.getName();
		return "key.keyboard.left.win".equals(name) || "key.keyboard.right.win".equals(name);
	}

	private void refreshEntries() {
		if (this.keyBindList != null) {
			for (ListEntry entry : this.keyBindList.children()) {
				entry.refresh();
			}
		}
		if (this.resetAllButton != null) {
			this.resetAllButton.active = ModKeyMappings.ALL.stream().anyMatch(key -> !key.isDefault())
				|| ModQolOptions.ALL.stream().anyMatch(option -> !option.isDefault());
		}
	}

	private final class KeyBindList extends ContainerObjectSelectionList<ListEntry> {
		private static final int ROW_WIDTH = 420;
		private static final int ITEM_HEIGHT = 24;

		KeyBindList(Minecraft minecraft) {
			super(
				minecraft,
				PocketShulkerConfigScreen.this.width,
				PocketShulkerConfigScreen.this.layout.getContentHeight(),
				PocketShulkerConfigScreen.this.layout.getHeaderHeight(),
				ITEM_HEIGHT
			);
			this.addEntry(new HeaderEntry(Component.translatable("pocket_shulker.config.section.qol")));
			for (ModQolOptions.QolOption option : ModQolOptions.ALL) {
				this.addEntry(new QolEntry(option));
			}
			this.addEntry(new HeaderEntry(Component.translatable("pocket_shulker.config.section.keybinds")));
			for (ModKeyMappings.KeyBind keyBind : ModKeyMappings.ALL) {
				this.addEntry(new KeyBindEntry(keyBind));
			}
		}

		@Override
		public int getRowWidth() {
			return ROW_WIDTH;
		}
	}

	private abstract static class ListEntry extends ContainerObjectSelectionList.Entry<ListEntry> {
		void refresh() {
		}
	}

	private final class HeaderEntry extends ListEntry {
		private final Component headerText;

		HeaderEntry(Component headerText) {
			this.headerText = headerText;
		}

		@Override
		public void extractContent(
			GuiGraphicsExtractor graphics,
			int mouseX,
			int mouseY,
			boolean isMouseOver,
			float partialTick
		) {
			int contentX = this.getContentX();
			int contentRight = this.getContentRight();
			int centerY = this.getContentYMiddle();
			int textWidth = PocketShulkerConfigScreen.this.font.width(this.headerText);
			graphics.text(
				PocketShulkerConfigScreen.this.font,
				this.headerText,
				contentX + (contentRight - contentX - textWidth) / 2,
				centerY - PocketShulkerConfigScreen.this.font.lineHeight / 2,
				0xFFAAAAAA
			);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	private final class QolEntry extends ListEntry {
		private final ModQolOptions.QolOption option;
		private final Component label;
		private Checkbox checkbox;
		private final Button resetButton;

		QolEntry(ModQolOptions.QolOption option) {
			this.option = option;
			this.label = Component.translatable(option.getTranslationKey());
			this.checkbox = this.createCheckbox();
			this.resetButton = Button.builder(
				Component.translatable("pocket_shulker.config.reset"),
				button -> {
					this.option.reset();
					PocketShulkerConfigScreen.this.clearSelection();
					PocketShulkerConfig.save();
					PocketShulkerConfigScreen.this.refreshEntries();
				}
			).bounds(0, 0, 50, 20).build();
			this.refresh();
		}

		private Checkbox createCheckbox() {
			return Checkbox.builder(Component.empty(), PocketShulkerConfigScreen.this.font)
				.selected(this.option.isEnabled())
				.onValueChange((box, selected) -> {
					this.option.setEnabled(selected);
					PocketShulkerConfigScreen.this.clearSelection();
					PocketShulkerConfig.save();
					PocketShulkerConfigScreen.this.refreshEntries();
				})
				.build();
		}

		@Override
		void refresh() {
			if (this.checkbox.selected() != this.option.isEnabled()) {
				this.checkbox = this.createCheckbox();
			}
			this.resetButton.active = !this.option.isDefault();
		}

		@Override
		public void extractContent(
			GuiGraphicsExtractor graphics,
			int mouseX,
			int mouseY,
			boolean isMouseOver,
			float partialTick
		) {
			int contentX = this.getContentX();
			int contentRight = this.getContentRight();
			int centerY = this.getContentYMiddle();

			this.checkbox.setPosition(
				contentX,
				centerY - this.checkbox.getHeight() / 2
			);
			this.checkbox.extractRenderState(graphics, mouseX, mouseY, partialTick);

			Component renderedLabel = this.option.isEnabled()
				? this.label
				: this.label.copy().withStyle(ChatFormatting.GRAY);
			int labelColor = this.option.isEnabled() ? 0xFFFFFFFF : 0xFFAAAAAA;
			graphics.text(
				PocketShulkerConfigScreen.this.font,
				renderedLabel,
				contentX + this.checkbox.getWidth() + 6,
				centerY - PocketShulkerConfigScreen.this.font.lineHeight / 2,
				labelColor
			);

			this.resetButton.setPosition(
				contentRight - this.resetButton.getWidth(),
				centerY - this.resetButton.getHeight() / 2
			);
			this.resetButton.extractRenderState(graphics, mouseX, mouseY, partialTick);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.checkbox, this.resetButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.checkbox, this.resetButton);
		}
	}

	private final class KeyBindEntry extends ListEntry {
		private final ModKeyMappings.KeyBind keyBind;
		private final Component label;
		private Checkbox checkbox;
		private final Button changeButton;
		private final Button resetButton;

		KeyBindEntry(ModKeyMappings.KeyBind keyBind) {
			this.keyBind = keyBind;
			this.label = Component.translatable(keyBind.getTranslationKey());
			this.checkbox = this.createCheckbox();
			this.changeButton = Button.builder(
				keyBind.getDisplayName(),
				button -> {
					PocketShulkerConfigScreen.this.pendingModifiers.clear();
					PocketShulkerConfigScreen.this.selectedKey = this.keyBind;
					PocketShulkerConfigScreen.this.refreshEntries();
				}
			).bounds(0, 0, 155, 20).build();
			this.resetButton = Button.builder(
				Component.translatable("pocket_shulker.config.reset"),
				button -> {
					this.keyBind.reset();
					PocketShulkerConfigScreen.this.clearSelection();
					PocketShulkerConfig.save();
					PocketShulkerConfigScreen.this.refreshEntries();
				}
			).bounds(0, 0, 50, 20).build();
			this.refresh();
		}

		private Checkbox createCheckbox() {
			return Checkbox.builder(Component.empty(), PocketShulkerConfigScreen.this.font)
				.selected(this.keyBind.isEnabled())
				.onValueChange((box, selected) -> {
					this.keyBind.setEnabled(selected);
					if (PocketShulkerConfigScreen.this.selectedKey == this.keyBind) {
						PocketShulkerConfigScreen.this.clearSelection();
					}
					PocketShulkerConfig.save();
					PocketShulkerConfigScreen.this.refreshEntries();
				})
				.build();
		}

		@Override
		void refresh() {
			if (this.checkbox.selected() != this.keyBind.isEnabled()) {
				this.checkbox = this.createCheckbox();
			}
			this.changeButton.active = this.keyBind.isEnabled();
			this.resetButton.active = !this.keyBind.isDefault();

			if (PocketShulkerConfigScreen.this.selectedKey == this.keyBind) {
				Component preview = PocketShulkerConfigScreen.this.pendingModifiers.isEmpty()
					? this.keyBind.getDisplayName()
					: ModKeyMappings.formatKeys(List.copyOf(PocketShulkerConfigScreen.this.pendingModifiers))
						.copy()
						.append(" + ...");
				this.changeButton.setMessage(
					Component.literal("> ")
						.append(preview.copy().withStyle(ChatFormatting.WHITE, ChatFormatting.UNDERLINE))
						.append(" <")
						.withStyle(ChatFormatting.YELLOW)
				);
			} else if (this.keyBind == ModKeyMappings.PREVIEW && ModQolOptions.isHoverViewShulkerEnabled()) {
				this.changeButton.setMessage(Component.translatable("pocket_shulker.config.always_on"));
			} else {
				this.changeButton.setMessage(this.keyBind.getDisplayName());
			}
		}

		@Override
		public void extractContent(
			GuiGraphicsExtractor graphics,
			int mouseX,
			int mouseY,
			boolean isMouseOver,
			float partialTick
		) {
			int contentX = this.getContentX();
			int contentRight = this.getContentRight();
			int centerY = this.getContentYMiddle();

			this.checkbox.setPosition(
				contentX,
				centerY - this.checkbox.getHeight() / 2
			);
			this.checkbox.extractRenderState(graphics, mouseX, mouseY, partialTick);

			Component renderedLabel = this.keyBind.isEnabled()
				? this.label
				: this.label.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH);
			int labelColor = this.keyBind.isEnabled() ? 0xFFFFFFFF : 0xFF808080;
			graphics.text(
				PocketShulkerConfigScreen.this.font,
				renderedLabel,
				contentX + this.checkbox.getWidth() + 6,
				centerY - PocketShulkerConfigScreen.this.font.lineHeight / 2,
				labelColor
			);

			this.resetButton.setPosition(
				contentRight - this.resetButton.getWidth(),
				centerY - this.resetButton.getHeight() / 2
			);
			this.resetButton.extractRenderState(graphics, mouseX, mouseY, partialTick);

			this.changeButton.setPosition(
				this.resetButton.getX() - 4 - this.changeButton.getWidth(),
				centerY - this.changeButton.getHeight() / 2
			);
			this.changeButton.extractRenderState(graphics, mouseX, mouseY, partialTick);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.checkbox, this.changeButton, this.resetButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.checkbox, this.changeButton, this.resetButton);
		}
	}
}
