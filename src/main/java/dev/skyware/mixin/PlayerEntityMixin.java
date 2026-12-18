package dev.skyware.mixin;

import dev.skyware.state.ReachState;

import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    /**
     * Reach: widen the client's own entity-interaction range. The server
     * still validates the hit; this only lets the client's raycast reach
     * further. Anything past ~6 blocks will be rejected server-side.
     */
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void skyware$reach(CallbackInfoReturnable<Double> cir) {
        double base = cir.getReturnValue();
        double extra = ReachState.extraRange;
        if (extra > 0) cir.setReturnValue(base + extra);
    }

    /**
     * Reach: widen the block-interaction range too.
     */
    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void skyware$blockReach(CallbackInfoReturnable<Double> cir) {
        double base = cir.getReturnValue();
        double extra = ReachState.extraRange;
        if (extra > 0) cir.setReturnValue(base + extra);
    }
}
