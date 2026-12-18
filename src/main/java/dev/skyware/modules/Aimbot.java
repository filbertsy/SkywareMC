package dev.skyware.modules;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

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
        if (!enabled || client == null || client.player == null || client.world == null) return;

        ClientPlayerEntity player = client.player;
        Entity best = null;
        double bestDistSq = RANGE_SQ;

        for (Entity entity : client.world.getEntities()) {
            if (entity == null || entity == player || !entity.isAlive()) continue;
            if (!(entity instanceof LivingEntity)) continue;

            boolean isPlayer = entity instanceof PlayerEntity;
            boolean isMob = entity instanceof Monster;
            boolean isOther = !isPlayer && !isMob;

            if (isPlayer && !targetPlayers) continue;
            if (isMob && !targetMobs) continue;
            if (isOther && !targetEntities) continue;

            double distSq = player.squaredDistanceTo(entity);
            if (distSq > RANGE_SQ) continue;

            if (getAngleToEntity(player, entity) > fov * 0.5f) continue;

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
        player.setPitch(MathHelper.clamp(
                player.getPitch() + pitchDiff * smoothFactor, -90.0f, 90.0f
        ));
        // Vanilla's next movement update includes the changed yaw/pitch.
    }

    /** Full 3D angle between the player's look vector and the target direction. */
    private static float getAngleToEntity(ClientPlayerEntity player, Entity target) {
        Vec3d eyePos = player.getEyePos();
        Vec3d targetPos = target.getPos().add(0.0, target.getHeight() * 0.5, 0.0);
        Vec3d diff = targetPos.subtract(eyePos);

        if (diff.lengthSquared() < 1.0E-8) return 0.0f;

        Vec3d direction = diff.normalize();
        Vec3d look = player.getRotationVec(1.0f);
        double dot = MathHelper.clamp(direction.dotProduct(look), -1.0, 1.0);
        return (float) Math.toDegrees(Math.acos(dot));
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
