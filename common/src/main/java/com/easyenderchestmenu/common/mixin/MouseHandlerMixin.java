package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.client.ModKeyMappings;
import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.SessionContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Preserves the mouse cursor position when transitioning between an inventory/Ender Chest
 * screen and a nested Shulker Box screen instead of snapping back to screen center.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private double xpos;

	@Shadow
	private double ypos;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void easyenderchest$trackMouseButtons(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
		if (this.minecraft.getWindow() != null && window == this.minecraft.getWindow().handle()) {
			ModKeyMappings.setMouseButtonState(buttonInfo.button(), action != 0);
		}
	}

	@Inject(method = "releaseMouse", at = @At("TAIL"))
	private void easyenderchest$preserveCursorOnTransition(CallbackInfo ci) {
		if (!SinglePlayerGuard.isSinglePlayerClient()) {
			return;
		}
		double[] saved = new double[2];
		if (SessionContext.consumeSavedCursorPosition(saved)) {
			this.xpos = saved[0];
			this.ypos = saved[1];
			InputConstants.releaseMouse(this.minecraft.getWindow(), this.xpos, this.ypos);
		}
	}
}
