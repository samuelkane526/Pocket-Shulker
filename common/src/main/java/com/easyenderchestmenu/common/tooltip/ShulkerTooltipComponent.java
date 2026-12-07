package com.easyenderchestmenu.common.tooltip;

import com.easyenderchestmenu.common.client.ShulkerScrollState;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Pure Mojang-mapped TooltipComponent carrying the 27-slot contents,
 * optional DyeColor, and highlighted extract slot of a Shulker Box.
 */
public final class ShulkerTooltipComponent implements TooltipComponent {
	public static final int SLOT_COUNT = 27;

	private final NonNullList<ItemStack> items;
	private final DyeColor color;
	private final int highlightedSlot;

	public ShulkerTooltipComponent(ItemStack shulkerStack, DyeColor color) {
		this.items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
		ItemContainerContents contents = shulkerStack.getOrDefault(
			DataComponents.CONTAINER,
			ItemContainerContents.EMPTY
		);
		contents.copyInto(this.items);
		this.color = color;
		this.highlightedSlot = ShulkerScrollState.getHighlightedSlotForTooltip(shulkerStack, this.items);
	}

	public ShulkerTooltipComponent(NonNullList<ItemStack> items) {
		this.items = items;
		this.color = null;
		this.highlightedSlot = ShulkerScrollState.getHighlightedSlotForEnderChestTooltip(items);
	}

	public NonNullList<ItemStack> getItems() {
		return items;
	}

	public DyeColor getColor() {
		return color;
	}

	public int getHighlightedSlot() {
		return highlightedSlot;
	}
}
