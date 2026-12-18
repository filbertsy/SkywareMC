package dev.skyware.mixin;

import dev.skyware.modules.combat.KeepSprint;
import dev.skyware.modules.combat.Velocity;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    /**
     * Hook the tick that builds outgoing movement packets.
     * Velocity and KeepSprint mutate the player's velocity/sprint state
     * right before the packet is assembled, so the altered state goes out
     * on the wire the same tick.
     */
    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void skyware$beforeMovement(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;

        if (Velocity.isActive()) {
            Velocity.applyTo(self);
        }
        if (KeepSprint.isActive()) {
            KeepSprint.enforce(self);
        }
    }
}
