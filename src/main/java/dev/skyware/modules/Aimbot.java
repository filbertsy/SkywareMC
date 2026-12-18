package dev.skyware.modules;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class Aimbot {

    public static boolean enabled = false;
    public static float smoothness = 50.0f;   // 0..100 — higher = slower tracking
    public static float fov = 90.0f;          // degrees
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;

    private static final double RANGE_BLOCKS = 6.0;
    private static final double RANGE_SQ = RANGE_BLOCKS * RANGE_BLOCKS;

    // scratch buffer — no per-tick allocation
    private static final float[] ROT = new float[2];

    private Aimbot() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(Aimbot::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled) return;
        if (client == null || client.player == null || client.world == null) return;

        ClientPlayerEntity player = client.player;
        Entity best = null;
        double bestDistSq = RANGE_SQ;

        for (Entity entity : client.world.getEntities()) {
            if (entity == null || entity == player) continue;
            if (!entity.isAlive() || !(entity instanceof LivingEntity)) continue;

            boolean isPlayer = entity instanceof PlayerEntity;
            boolean isMob = entity instanceof Monster;
            boolean isOther = !isPlayer && !isMob;

            if (isPlayer && !targetPlayers) continue;
            if (isMob && !targetMobs) continue;
            if (isOther && !targetEntities) continue;

            double distSq = player.squaredDistanceTo(entity);
            if (distSq > RANGE_SQ) continue;

            float angle = getAngleToEntity(player, entity);
            if (angle > fov * 0.5f) continue;

            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = entity;
            }
        }

        if (best == null) return;

        getRotations(player, best, ROT);
        float smoothFactor = MathHelper.clamp(1.0f - (smoothness / 100.0f), 0.01f, 1.0f);
        float yawDiff = MathHelper.wrapDegrees(ROT[0] - player.getYaw());
        float pitchDiff = ROT[1] - player.getPitch();
        player.setYaw(player.getYaw() + yawDiff * smoothFactor);
        player.setPitch(MathHelper.clamp(player.getPitch() + pitchDiff * smoothFactor, -90.0f, 90.0f));
    }

    /** Absolute yaw delta between the player's current yaw and the entity. */
    private static float getAngleToEntity(ClientPlayerEntity player, Entity target) {
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        return Math.abs(MathHelper.wrapDegrees(targetYaw - player.getYaw()));
    }

    /** Writes {yaw, pitch} into out. */
    private static void getRotations(ClientPlayerEntity player, Entity target, float[] out) {
        double dx = target.getX() - player.getX();
        double dy = target.getEyeY() - player.getEyeY();
        double dz = target.getZ() - player.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        out[0] = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        out[1] = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
    }
}
