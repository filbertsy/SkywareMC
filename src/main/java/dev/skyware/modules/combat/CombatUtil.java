package dev.skyware.modules.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Shared combat helpers. */
public final class CombatUtil {

    public static final double REACH = 4.5;
    public static final double REACH_SQ = REACH * REACH;

    private CombatUtil() {}

    public static boolean isAttackable(Entity e, ClientPlayerEntity player) {
        if (e == null || e == player) return false;
        if (!e.isAlive() || !(e instanceof LivingEntity)) return false;
        return !e.isSpectator();
    }

    public static boolean isValidTarget(Entity e, ClientPlayerEntity player,
                                        boolean players, boolean mobs, boolean others) {
        if (!isAttackable(e, player)) return false;
        boolean isPlayer = e instanceof PlayerEntity;
        boolean isMob = e instanceof Monster;
        boolean isOther = !isPlayer && !isMob;
        if (isPlayer && !players) return false;
        if (isMob && !mobs) return false;
        if (isOther && !others) return false;
        return true;
    }

    /** Full 3D angular distance from the player's look vector to an entity's center. */
    public static float angleTo(ClientPlayerEntity player, Entity target) {
        Vec3d eye = player.getEyePos();
        Vec3d targetCenter = target.getPos().add(0, target.getHeight() * 0.5, 0);
        Vec3d diff = targetCenter.subtract(eye);
        if (diff.lengthSquared() < 1e-6) return 0f;
        Vec3d look = player.getRotationVec(1.0f);
        double dot = MathHelper.clamp(diff.normalize().dotProduct(look), -1.0, 1.0);
        return (float) Math.toDegrees(Math.acos(dot));
    }

    /** Yaw/pitch needed to look at the entity's eye. */
    public static float[] rotationsTo(ClientPlayerEntity player, Entity target) {
        Vec3d eye = player.getEyePos();
        Vec3d targetEye = new Vec3d(target.getX(), target.getEyeY(), target.getZ());
        Vec3d diff = targetEye.subtract(eye);
        double horizontal = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(diff.y, horizontal));
        return new float[]{yaw, pitch};
    }

    /** Smoothly rotate the player toward a target. Returns true if target acquired. */
    public static boolean aimAt(MinecraftClient client, Entity target, float speed) {
        ClientPlayerEntity player = client.player;
        if (player == null || target == null) return false;
        float[] rot = rotationsTo(player, target);
        float yawDiff = MathHelper.wrapDegrees(rot[0] - player.getYaw());
        float pitchDiff = rot[1] - player.getPitch();
        float factor = MathHelper.clamp(speed, 0.01f, 1.0f);
        player.setYaw(player.getYaw() + yawDiff * factor);
        player.setPitch(MathHelper.clamp(player.getPitch() + pitchDiff * factor, -90f, 90f));
        return true;
    }

    /** Nearest valid target within a cone. */
    public static Entity findTarget(MinecraftClient client, float fov, double range,
                                    boolean players, boolean mobs, boolean others) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return null;
        Entity best = null;
        double bestDistSq = range * range;
        for (Entity e : client.world.getEntities()) {
            if (!isValidTarget(e, player, players, mobs, others)) continue;
            double distSq = player.squaredDistanceTo(e);
            if (distSq > bestDistSq) continue;
            if (angleTo(player, e) > fov * 0.5f) continue;
            bestDistSq = distSq;
            best = e;
        }
        return best;
    }

    /** Attack a target on the next tick if the cooldown is ready. */
    public static boolean attackIfReady(MinecraftClient client, Entity target) {
        ClientPlayerEntity player = client.player;
        if (player == null || target == null) return false;
        if (client.interactionManager == null) return false;
        if (player.getAttackCooldownProgress(0.5f) < 1.0f) return false;
        client.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        return true;
    }

    /** Whether the player currently has a fully-charged attack. */
    public static boolean cooldownReady(ClientPlayerEntity player) {
        return player.getAttackCooldownProgress(0.5f) >= 1.0f;
    }
}
