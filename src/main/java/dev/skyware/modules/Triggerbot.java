package dev.skyware.modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
public final class Triggerbot {
    public static boolean enabled = false;
    public static float cps = 10.0f;
    public static float delay = 50.0f;
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;
    private static long lastAttack = 0;
    private Triggerbot(){}
    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.world == null || client.crosshairTarget == null) return;
            if (!(client.crosshairTarget instanceof EntityHitResult eht)) return;
            Entity target = eht.getEntity();
            if (!(target instanceof LivingEntity) || !target.isAlive()) return;
            if (client.player.squaredDistanceTo(target) > 36.0) return;
            boolean isPlayer = target instanceof PlayerEntity;
            boolean isMob = target instanceof Monster;
            boolean isOther = !isPlayer && !isMob;
            if ((isPlayer && !targetPlayers) || (isMob && !targetMobs) || (isOther && !targetEntities)) return;
            long now = System.currentTimeMillis();
            long interval = (long)(1000.0 / Math.max(1.0, cps)) + (long)delay;
            if (now - lastAttack >= interval) {
                client.interactionManager.attackEntity(client.player, target);
                client.player.swingHand(Hand.MAIN_HAND);
                lastAttack = now;
            }
        });
    }
}
