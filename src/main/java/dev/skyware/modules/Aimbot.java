package dev.skyware.modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
public final class Aimbot {
    public static boolean enabled = false;
    public static float smoothness = 50.0f;
    public static float fov = 90.0f;
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;
    private Aimbot(){}
    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.world == null) return;
            Entity bestTarget = null;
            double bestDist = Double.MAX_VALUE;
            for (Entity entity : client.world.getEntities()) {
                if (entity == client.player || !entity.isAlive() || !(entity instanceof LivingEntity)) continue;
                boolean isPlayer = entity instanceof PlayerEntity;
                boolean isMob = entity instanceof Monster;
                boolean isOther = !isPlayer && !isMob;
                if ((isPlayer && !targetPlayers) || (isMob && !targetMobs) || (isOther && !targetEntities)) continue;
                double dist = client.player.squaredDistanceTo(entity);
                if (dist > 36.0) continue;
                float angle = getAngleToEntity(client.player, entity);
                if (angle > fov / 2.0f) continue;
                if (dist < bestDist) {
                    bestDist = dist;
                    bestTarget = entity;
                }
            }
            if (bestTarget != null) {
                float[] rotations = getRotations(client.player, bestTarget);
                float smoothFactor = MathHelper.clamp(1.0f - (smoothness / 100.0f), 0.01f, 1.0f);
                float yawDiff = MathHelper.wrapDegrees(rotations[0] - client.player.getYaw());
                float pitchDiff = rotations[1] - client.player.getPitch();
                client.player.setYaw(client.player.getYaw() + yawDiff * smoothFactor);
                client.player.setPitch(client.player.getPitch() + pitchDiff * smoothFactor);
            }
        });
    }
    private static float getAngleToEntity(PlayerEntity player, Entity target) {
        double dx = target.getX() - player.getX();
        double dz = target.getZ() - player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        return Math.abs(MathHelper.wrapDegrees(targetYaw - player.getYaw()));
    }
    private static float[] getRotations(PlayerEntity player, Entity target) {
        double dx = target.getX() - player.getX();
        double dy = target.getEyeY() - player.getEyeY();
        double dz = target.getZ() - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
        return new float[]{yaw, pitch};
    }
}
