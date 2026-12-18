package dev.skyware.mixin;

/** Shared state read by MinecraftClientMixin. Set by the Criticals module. */
public final class CriticalsState {
    public static volatile boolean forceCriticalNextAttack = false;
    private CriticalsState() {}
}
