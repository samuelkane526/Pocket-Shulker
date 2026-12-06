package com.easyenderchestmenu.common.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Renders a 9x3 vanilla-style slot grid inside a Shulker Box tooltip when Shift is held.
 */
public final class ClientShulkerTooltipComponent implements ClientTooltipComponent {
	private static final Identifier SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot");
	private static final int COLS = 9;
	private static final int ROWS = 3;
	private static final int SLOT_SIZE = 18;
	private static final int PADDING_TOP = 2;
	private static final int PADDING_BOTTOM = 2;
	private static final int GRID_WIDTH = COLS * SLOT_SIZE;
	private static final int GRID_HEIGHT = ROWS * SLOT_SIZE;

	private final NonNullList<ItemStack> items;

	public ClientShulkerTooltipComponent(ShulkerTooltipComponent component) {
		this.items = component.getItems();
	}

	@Override
	public int getWidth(Font font) {
		return GRID_WIDTH;
	}

	@Override
	public int getHeight(Font font) {
		return GRID_HEIGHT + PADDING_TOP + PADDING_BOTTOM;
	}

	@Override
	public void extractImage(
		Font font,
		int x,
		int y,
		int width,
		int height,
		GuiGraphicsExtractor graphics
	) {
		int startY = y + PADDING_TOP;
		for (int row = 0; row < ROWS; row++) {
			for (int col = 0; col < COLS; col++) {
				int slotX = x + col * SLOT_SIZE;
				int slotY = startY + row * SLOT_SIZE;
				graphics.blitSprite(
					RenderPipelines.GUI_TEXTURED,
					SLOT_SPRITE,
					slotX,
					slotY,
					SLOT_SIZE,
					SLOT_SIZE
				);
				ItemStack stack = this.items.get(row * COLS + col);
				if (!stack.isEmpty()) {
					graphics.item(stack, slotX + 1, slotY + 1);
					graphics.itemDecorations(font, stack, slotX + 1, slotY + 1);
				}
			}
		}
	}
}
