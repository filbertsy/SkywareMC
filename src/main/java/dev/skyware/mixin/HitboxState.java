package dev.skyware.mixin;

/** Shared state read by EntityMixin. Set by the Hitbox module. */
public final class HitboxState {
    public static volatile float scale = 1.0f;
    private HitboxState() {}
}
