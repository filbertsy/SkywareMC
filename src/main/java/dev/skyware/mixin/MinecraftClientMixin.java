package dev.skyware.mixin;

import dev.skyware.state.CriticalsState;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    /**
     * Criticals: right before doAttack fires, if the module has armed a
     * forced-crit, nudge the player up by 0.2 blocks so the next attack
     * tick registers as a critical (player is falling during the hit).
     *
     * doAttack returns boolean, so this callback uses CallbackInfoReturnable<Boolean>.
     */
    @Inject(method = "doAttack", at = @At("HEAD"))
    private void skyware$beforeAttack(CallbackInfoReturnable<Boolean> cir) {
        if (!CriticalsState.forceCriticalNextAttack) return;
        MinecraftClient self = (MinecraftClient) (Object) this;
        if (self.player != null && self.player.isOnGround()) {
            self.player.setVelocity(self.player.getVelocity().x, 0.2, self.player.getVelocity().z);
        }
        CriticalsState.forceCriticalNextAttack = false;
    }
}
