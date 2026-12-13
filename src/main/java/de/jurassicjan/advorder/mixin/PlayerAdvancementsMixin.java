package de.jurassicjan.advorder.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.jurassicjan.advorder.Progress;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
	@Shadow
	private ServerPlayer player;

	/** Verhindert, dass ein Advancement abgeschlossen wird, das noch nicht an der Reihe ist. */
	@Inject(method = "award", at = @At("HEAD"), cancellable = true)
	private void advancementOrder$onlyCurrent(AdvancementHolder holder, String criterion, CallbackInfoReturnable<Boolean> cir) {
		if (Progress.isLocked(player, (PlayerAdvancements) (Object) this, holder, criterion)) {
			cir.setReturnValue(false);
		}
	}
}
