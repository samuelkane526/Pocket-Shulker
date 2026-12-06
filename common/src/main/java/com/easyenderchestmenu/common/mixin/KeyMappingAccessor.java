package com.easyenderchestmenu.common.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the currently bound {@link InputConstants.Key} on {@link KeyMapping}
 * so {@code common/} can check raw key state inside GUI screens without any
 * loader-specific helper.
 */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
	@Accessor("key")
	InputConstants.Key easyenderchest$getBoundKey();
}
