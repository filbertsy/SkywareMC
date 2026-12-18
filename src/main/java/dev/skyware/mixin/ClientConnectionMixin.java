package dev.skyware.mixin;

import dev.skyware.modules.combat.Backtrack;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {

    /**
     * Backtrack: delay outgoing PlayerMoveC2SPacket packets for a configured
     * window. All other packets pass through untouched.
     */
    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void skyware$send(Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof PlayerMoveC2SPacket && Backtrack.isActive()) {
            if (Backtrack.shouldDelay()) {
                Backtrack.enqueue(packet);
                ci.cancel();
            }
        }
    }
}
