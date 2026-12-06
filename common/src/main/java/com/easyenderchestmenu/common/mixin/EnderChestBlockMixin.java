package com.easyenderchestmenu.common.mixin;

import com.easyenderchestmenu.common.guard.SinglePlayerGuard;
import com.easyenderchestmenu.common.menu.SessionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records the BlockPos and dimension when a single-player user opens a
 * world-placed EnderChestBlock so nested Shulker Box editing can validate
 * reach and reopen the block's Ender Chest menu on Esc.
 */
@Mixin(EnderChestBlock.class)
public abstract class EnderChestBlockMixin {
	@Inject(method = "useWithoutItem", at = @At("HEAD"))
	private void easyenderchest$onUseWithoutItem(
		BlockState state,
		Level level,
		BlockPos pos,
		Player player,
		BlockHitResult hitResult,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (!level.isClientSide()
			&& SinglePlayerGuard.isIntegratedServerPlayer(player)
			&& level.getBlockEntity(pos) instanceof EnderChestBlockEntity) {
			SessionContext.getOrCreate(player.getUUID()).setEnderChestBlockOrigin(pos.immutable(), level.dimension());
		}
	}
}
