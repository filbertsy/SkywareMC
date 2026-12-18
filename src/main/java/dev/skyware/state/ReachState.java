package dev.skyware.state;

/** Shared state read by PlayerEntityMixin. Set by the Reach module. */
public final class ReachState {
    public static volatile float extraRange = 0f;
    private ReachState() {}
}
