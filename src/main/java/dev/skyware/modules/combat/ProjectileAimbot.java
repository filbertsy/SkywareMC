package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.Vec3d;

/**
 * ProjectileAimbot compensates for gravity and travel time when the
 * player is holding a bow, crossbow, or trident, aiming at a target.
 */
public final class ProjectileAimbot extends SkywareModule {

    private final Setting range    = slider("range", "Range", 30.0f, 5.0f, 80.0f, 1.0f);
    private final Setting fov      = slider("fov", "FOV", 90f, 10f, 180f, 5f);
    private final Setting speed    = slider("speed", "Aim Speed", 0.25f, 0.05f, 1.0f, 0.05f);
    private final Setting gravity  = slider("gravity", "Gravity Comp", 0.05f, 0.0f, 0.1f, 0.005f);
    private final Setting players  = bool("players", "Players", true);
    private final Setting mobs     = bool("mobs", "Mobs", true);

    public ProjectileAimbot() { super("projectileaimbot", "ProjectileAimbot", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        ItemStack main = client.player.getMainHandStack();
        boolean holdingProjectile = main.getItem() instanceof BowItem
                || main.getItem() instanceof CrossbowItem
                || main.getItem() instanceof TridentItem;
        if (!holdingProjectile) return;

        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), false);
        if (target == null) return;

        Vec3d eye = client.player.getEyePos();
        Vec3d targetPos = target.getPos().add(0, target.getHeight() * 0.5, 0);
        Vec3d diff = targetPos.subtract(eye);
        double horizontal = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        double time = horizontal / 3.0; // arrow speed ~3 blocks/tick

        double dy = diff.y + gravity.getFloat() * time * time * 16.0;
        float yaw = (float) (Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));

        float yawDiff = net.minecraft.util.math.MathHelper.wrapDegrees(yaw - client.player.getYaw());
        float pitchDiff = pitch - client.player.getPitch();
        float f = speed.getFloat();
        client.player.setYaw(client.player.getYaw() + yawDiff * f);
        client.player.setPitch(net.minecraft.util.math.MathHelper.clamp(
                client.player.getPitch() + pitchDiff * f, -90f, 90f));
    }
}
