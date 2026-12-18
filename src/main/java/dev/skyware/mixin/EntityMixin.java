package dev.skyware.mixin;

import dev.skyware.state.HitboxState;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {

    /**
     * Hitbox: expand the entity's bounding box client-side. This affects
     * rendering and the client's own raycasts; the server keeps its own
     * box and will validate hits against that.
     */
    @Inject(method = "getBoundingBox", at = @At("RETURN"), cancellable = true)
    private void skyware$hitbox(CallbackInfoReturnable<Box> cir) {
        float s = HitboxState.scale;
        if (s == 1.0f) return;
        Box original = cir.getReturnValue();
        if (original == null) return;
        double cx = (original.minX + original.maxX) * 0.5;
        double cy = (original.minY + original.maxY) * 0.5;
        double cz = (original.minZ + original.maxZ) * 0.5;
        double hx = (original.maxX - original.minX) * 0.5 * s;
        double hy = (original.maxY - original.minY) * 0.5 * s;
        double hz = (original.maxZ - original.minZ) * 0.5 * s;
        cir.setReturnValue(new Box(cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz));
    }
}
