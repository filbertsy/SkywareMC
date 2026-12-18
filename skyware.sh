#!/usr/bin/env bash
# Skyware project generator — Fabric client UI prototype
# Target: Minecraft 1.21.4 / Fabric Loader 0.20.1 / Fabric API 0.119.2+1.21.4
#         Java 21 / Gradle 8.10.2 / Loom 1.9-SNAPSHOT
set -euo pipefail
IFS=$'\n'
shopt -s nullglob

ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$ROOT"

# --- sanity ---
if [[ ! -d .git ]]; then
  echo "error: not a git repo. run from SkywareMC repository root." >&2
  exit 1
fi
if [[ ! -f skyware.sh ]]; then
  echo "error: skyware.sh not found in $ROOT." >&2
  exit 1
fi

# --- preserve everything we own, wipe the rest ---
echo "[skyware] cleaning workspace"
find . -mindepth 1 -maxdepth 1 -xdev \
  ! -name '.git' ! -name '.github' ! -name '.gitignore' ! -name 'LICENSE' \
  ! -name 'skyware.sh' ! -name 'gradlew' ! -name 'gradlew.bat' ! -name 'gradle' \
  -exec rm -rf -- {} +

mkdir -p \
  src/main/java/dev/skyware \
  src/main/java/dev/skyware/gui \
  src/main/java/dev/skyware/modules \
  src/main/java/dev/skyware/modules/combat \
  src/main/java/dev/skyware/packet \
  src/main/java/dev/skyware/mixin \
  src/main/java/dev/skyware/state \
  src/main/resources/assets/skyware/lang \
  gradle/wrapper

# ---------------------------------------------------------------------------
# Gradle
# ---------------------------------------------------------------------------

cat > gradle/wrapper/gradle-wrapper.properties <<'FILE'
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.10.2-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
FILE

cat > settings.gradle <<'FILE'
pluginManagement {
    repositories {
        maven { name = "Fabric"; url = "https://maven.fabricmc.net/" }
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}
rootProject.name = "Skyware"
FILE

cat > gradle.properties <<'FILE'
org.gradle.jvmargs=-Xmx2G -XX:+UseParallelGC
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.configuration-cache.problems=warn

minecraft_version=1.21.4
yarn_mappings=1.21.4+build.8
loader_version=0.20.1
fabric_version=0.119.2+1.21.4
loom_version=1.9-SNAPSHOT
mod_version=0.1.0
maven_group=dev.skyware
archives_base_name=skyware
FILE

cat > build.gradle <<'FILE'
plugins {
    id 'fabric-loom' version "${loom_version}"
    id 'java'
}

version = project.mod_version
group = project.maven_group

base { archivesName = project.archives_base_name }

repositories {
    mavenCentral()
    mavenLocal()
    maven { name = "Fabric"; url = "https://maven.fabricmc.net/" }
}

dependencies {
    minecraft "com.mojang:minecraft:${project.minecraft_version}"
    mappings "net.fabricmc:yarn:${project.yarn_mappings}:v2"
    modImplementation "net.fabricmc:fabric-loader:${project.loader_version}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:${project.fabric_version}"
}

def modVersion = project.version.toString()
def modName    = project.archives_base_name.toString()

processResources {
    inputs.property "version", modVersion
    filesMatching("fabric.mod.json") { expand "version": modVersion }
}

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    withSourcesJar()
}

tasks.withType(JavaCompile).configureEach {
    options.release = 21
    options.encoding = "UTF-8"
    options.compilerArgs += [ "-Xlint:deprecation", "-Xlint:unchecked" ]
}

loom {
    runs {
        client {
            client()
            ideConfigGenerated true
            programArgs "--username", "Dev"
        }
    }
}

jar {
    from("LICENSE") { rename { "${it}_${modName}" } }
}

tasks.named("remapJar") {
    archiveBaseName = modName
    archiveVersion = modVersion
    archiveClassifier = ""
}
FILE

cat > .gitignore <<'FILE'
.gradle/
build/
!gradle/wrapper/gradle-wrapper.jar
run/
remappedSrc/
*.iml
.idea/
.vscode/
out/
.DS_Store
Thumbs.db
config/skyware.properties
FILE

cat > LICENSE <<'FILE'
MIT License
Copyright (c) 2025 SkywareMC contributors
Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:
The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.
THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
FILE

# ---------------------------------------------------------------------------
# Resources
# ---------------------------------------------------------------------------

cat > src/main/resources/fabric.mod.json <<'FILE'
{
  "schemaVersion": 1,
  "id": "skyware",
  "version": "${version}",
  "name": "Skyware",
  "description": "A modular Minecraft client interface prototype built with Fabric.",
  "authors": ["filbertsy"],
  "contact": {},
  "license": "MIT",
  "environment": "client",
  "entrypoints": { "client": ["dev.skyware.SkywareClient"] },
  "mixins": ["skyware.mixins.json"],
  "depends": {
    "fabricloader": ">=0.20.1",
    "minecraft": "~1.21.4",
    "java": ">=21",
    "fabric-api": "*"
  }
}
FILE

cat > src/main/resources/assets/skyware/lang/en_us.json <<'FILE'
{
  "key.skyware.open_gui": "Open Skyware GUI",
  "category.skyware.general": "Skyware"
}
FILE

# ---------------------------------------------------------------------------
# Core — module framework
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/Setting.java <<'FILE'
package dev.skyware.modules;

/** A single configurable value attached to a module. */
public final class Setting {

    public enum Type { BOOL, FLOAT, INT }

    public final String key;       // unique within module
    public final String label;
    public final Type type;

    private boolean boolVal;
    private float floatVal;
    private int intVal;

    private float min, max, step;

    private Setting(String key, String label, Type type) {
        this.key = key;
        this.label = label;
        this.type = type;
    }

    public static Setting bool(String key, String label, boolean def) {
        Setting s = new Setting(key, label, Type.BOOL);
        s.boolVal = def;
        return s;
    }

    public static Setting floatSlider(String key, String label, float def, float min, float max, float step) {
        Setting s = new Setting(key, label, Type.FLOAT);
        s.floatVal = def;
        s.min = min; s.max = max; s.step = step;
        return s;
    }

    public static Setting intSlider(String key, String label, int def, int min, int max) {
        Setting s = new Setting(key, label, Type.INT);
        s.intVal = def;
        s.min = min; s.max = max; s.step = 1;
        return s;
    }

    public boolean getBool() { return boolVal; }
    public float getFloat() { return floatVal; }
    public int getInt() { return intVal; }

    public void setBool(boolean v) { boolVal = v; }

    public void setFloat(float v) {
        if (v < min) v = min;
        if (v > max) v = max;
        floatVal = v;
    }

    public void setInt(int v) {
        if (v < min) v = (int) min;
        if (v > max) v = (int) max;
        intVal = v;
    }

    public void adjust(float delta) {
        switch (type) {
            case BOOL -> boolVal = !boolVal;
            case FLOAT -> setFloat(floatVal + delta * step);
            case INT -> setInt(intVal + (int) Math.signum(delta));
        }
    }

    public void adjustDown() {
        switch (type) {
            case BOOL -> boolVal = !boolVal;
            case FLOAT -> setFloat(floatVal - step);
            case INT -> setInt(intVal - 1);
        }
    }

    public String displayValue() {
        return switch (type) {
            case BOOL -> boolVal ? "ON" : "OFF";
            case FLOAT -> String.format("%.1f", floatVal);
            case INT -> Integer.toString(intVal);
        };
    }
}
FILE

cat > src/main/java/dev/skyware/modules/SkywareModule.java <<'FILE'
package dev.skyware.modules;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

/** Base class for every Skyware module. */
public abstract class SkywareModule {

    public final String id;
    public final String name;
    public final String category;
    public final List<Setting> settings = new ArrayList<>();

    private boolean enabled;

    protected SkywareModule(String id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean value) {
        if (this.enabled == value) return;
        this.enabled = value;
        if (value) onEnable();
        else onDisable();
    }

    public void toggle() { setEnabled(!enabled); }

    protected void onEnable() {}
    protected void onDisable() {}

    /** Called every client tick while enabled. */
    public abstract void tick(MinecraftClient client);

    protected Setting bool(String key, String label, boolean def) {
        Setting s = Setting.bool(key, label, def);
        settings.add(s);
        return s;
    }

    protected Setting slider(String key, String label, float def, float min, float max, float step) {
        Setting s = Setting.floatSlider(key, label, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected Setting intSlider(String key, String label, int def, int min, int max) {
        Setting s = Setting.intSlider(key, label, def, min, max);
        settings.add(s);
        return s;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/ModuleRegistry.java <<'FILE'
package dev.skyware.modules;

import dev.skyware.modules.combat.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registers every module in the client. */
public final class ModuleRegistry {

    private static final List<SkywareModule> ALL = new ArrayList<>();
    private static final Map<String, List<SkywareModule>> BY_CATEGORY = new LinkedHashMap<>();

    private ModuleRegistry() {}

    public static void registerAll() {
        if (!ALL.isEmpty()) return;

        // ---- Combat ----
        add(new KillAura());
        add(new AutoClicker());
        add(new Reach());
        add(new Velocity());
        add(new Criticals());
        add(new AutoBlock());
        add(new AutoWeapon());
        add(new AutoTotem());
        add(new AutoArmor());
        add(new CrystalAura());
        add(new AnchorAura());
        add(new BedAura());
        add(new AutoTrap());
        add(new AutoWeb());
        add(new Surround());
        add(new Hitbox());
        add(new Backtrack());
        add(new KeepSprint());
        add(new SuperKnockback());
        add(new AutoRod());
        add(new ProjectileAimbot());
        add(new AutoShield());

        // ---- movement / player / visuals / world (stubs kept from before) ----
        add(new Placeholder("movement_hud", "Movement HUD", "Movement"));
        add(new Placeholder("sprint_status", "Sprint Status", "Movement"));
        add(new Placeholder("coordinates", "Coordinates", "Player"));
        add(new Placeholder("session_info", "Session Info", "Player"));
        add(new Placeholder("crosshair", "Crosshair", "Visuals"));
        add(new Placeholder("keystrokes", "Keystrokes", "Visuals"));
        add(new Placeholder("fps_display", "FPS Display", "Visuals"));
        add(new Placeholder("world_info", "World Information", "World"));
        add(new Placeholder("time_display", "Time Display", "World"));
    }

    private static void add(SkywareModule m) {
        ALL.add(m);
        BY_CATEGORY.computeIfAbsent(m.category, k -> new ArrayList<>()).add(m);
    }

    public static List<SkywareModule> all() { return ALL; }
    public static List<SkywareModule> byCategory(String category) {
        return BY_CATEGORY.getOrDefault(category, List.of());
    }
    public static List<String> categories() { return new ArrayList<>(BY_CATEGORY.keySet()); }

    public static SkywareModule byId(String id) {
        for (SkywareModule m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    /** Stub module for categories not yet implemented. */
    public static final class Placeholder extends SkywareModule {
        public Placeholder(String id, String name, String category) {
            super(id, name, category);
        }
        @Override public void tick(net.minecraft.client.MinecraftClient client) {}
    }
}
FILE

# ---------------------------------------------------------------------------
# Combat helper — shared code
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/combat/CombatUtil.java <<'FILE'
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
FILE

# ---------------------------------------------------------------------------
# Combat modules — 22 implementations
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/combat/KillAura.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class KillAura extends SkywareModule {

    private final Setting range     = slider("range", "Range", 4.5f, 2.0f, 6.0f, 0.1f);
    private final Setting fov       = slider("fov", "FOV", 120f, 10f, 360f, 5f);
    private final Setting cps       = slider("cps", "CPS", 10f, 1f, 20f, 1f);
    private final Setting speed     = slider("speed", "Aim Speed", 0.35f, 0.05f, 1.0f, 0.05f);
    private final Setting players   = bool("players", "Players", true);
    private final Setting mobs      = bool("mobs", "Mobs", true);
    private final Setting others    = bool("others", "Others", false);

    private long lastAttack = 0L;

    public KillAura() { super("killaura", "KillAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), others.getBool());
        if (target == null) return;
        CombatUtil.aimAt(client, target, speed.getFloat());
        long interval = (long) (1000.0 / Math.max(1f, cps.getFloat()));
        long now = System.currentTimeMillis();
        if (now - lastAttack < interval) return;
        if (CombatUtil.attackIfReady(client, target)) lastAttack = now;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoClicker.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import dev.skyware.mixin.MinecraftClientInvoker;

public final class AutoClicker extends SkywareModule {

    private final Setting cpsLeft = slider("cpsLeft", "Left CPS", 10f, 1f, 20f, 1f);
    private final Setting cpsRight = slider("cpsRight", "Right CPS", 10f, 1f, 20f, 1f);
    private final Setting onlyCrit = bool("onlyCrit", "Only Critical", false);

    private long lastLeft = 0L;

    public AutoClicker() { super("autoclicker", "AutoClicker", "Combat"); }

    @Override
    protected void onDisable() {
        lastLeft = 0L;
    }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.currentScreen != null) {
            lastLeft = 0L;
            return;
        }

        if (!client.options.attackKey.isPressed()) {
            lastLeft = 0L;
            return;
        }

        if (onlyCrit.getBool() && client.player.isOnGround()) return;

        long now = System.nanoTime();
        long interval = (long) (1_000_000_000.0 / Math.max(1f, cpsLeft.getFloat()));

        if (lastLeft == 0L || now - lastLeft >= interval) {
            // doAttack() performs the same attack path as a normal left click.
            // Setting the key's pressed flag again does not create another click.
            ((MinecraftClientInvoker) (Object) client).skyware$invokeDoAttack();
            lastLeft = now;
        }
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Reach.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.state.ReachState;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Reach extends SkywareModule {

    private final Setting range = slider("range", "Reach", 3.5f, 3.0f, 6.0f, 0.1f);

    public Reach() { super("reach", "Reach", "Combat"); }

    @Override
    protected void onDisable() { ReachState.extraRange = 0f; }

    @Override
    public void tick(MinecraftClient client) {
        float extra = Math.max(0f, range.getFloat() - 3.0f);
        ReachState.extraRange = extra;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Velocity.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class Velocity extends SkywareModule {

    private static volatile boolean active = false;
    private static volatile float horizontal = 0f;
    private static volatile float vertical = 0f;

    private final Setting horizontalSlider = slider("horizontal", "Horizontal", 0.0f, 0.0f, 100.0f, 5.0f);
    private final Setting verticalSlider   = slider("vertical",   "Vertical",   0.0f, 0.0f, 100.0f, 5.0f);

    public Velocity() { super("velocity", "Velocity", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() { active = false; }

    @Override
    public void tick(MinecraftClient client) {
        horizontal = horizontalSlider.getFloat() / 100.0f;
        vertical   = verticalSlider.getFloat() / 100.0f;
    }

    public static void applyTo(ClientPlayerEntity player) {
        if (player == null) return;
        if (player.hurtTime <= 0 || player.hurtTime > 2) return;
        player.setVelocity(
                player.getVelocity().x * horizontal,
                player.getVelocity().y * vertical,
                player.getVelocity().z * horizontal);
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Criticals.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.state.CriticalsState;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Criticals extends SkywareModule {

    public Criticals() { super("criticals", "Criticals", "Combat"); }

    @Override
    protected void onDisable() { CriticalsState.forceCriticalNextAttack = false; }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        if (client.options.attackKey.isPressed() && client.player.isOnGround()) {
            CriticalsState.forceCriticalNextAttack = true;
        }
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoBlock.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/**
 * AutoBlock holds right-click when a sword or shield is in the offhand,
 * blocking incoming damage. Toggle-able; fires only when an enemy is
 * within melee range.
 */
public final class AutoBlock extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.1f);

    public AutoBlock() { super("autoblock", "AutoBlock", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        boolean holdingShield = client.player.getOffHandStack().isOf(Items.SHIELD)
                || client.player.getMainHandStack().isOf(Items.SHIELD);
        if (!holdingShield) return;
        boolean enemyNear = CombatUtil.findTarget(client, 360f, range.getFloat(), true, true, false) != null;
        client.options.useKey.setPressed(enemyNear);
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoWeapon.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * AutoWeapon swaps to the best sword in the hotbar when a target is near.
 */
public final class AutoWeapon extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.1f);

    public AutoWeapon() { super("autoweapon", "AutoWeapon", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null) return;
        boolean enemyNear = CombatUtil.findTarget(client, 360f, range.getFloat(), true, true, false) != null;
        if (!enemyNear) return;

        int bestSlot = -1;
        float bestScore = 0f;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            float score = weaponScore(stack);
            if (score > bestScore) { bestScore = score; bestSlot = i; }
        }
        if (bestSlot >= 0 && client.player.getInventory().selectedSlot != bestSlot) {
            client.player.getInventory().selectedSlot = bestSlot;
        }
    }

    private static float weaponScore(ItemStack stack) {
        if (stack.isEmpty()) return 0f;
        if (stack.isOf(Items.NETHERITE_SWORD)) return 10f;
        if (stack.isOf(Items.DIAMOND_SWORD))   return 9f;
        if (stack.isOf(Items.IRON_SWORD))      return 7f;
        if (stack.isOf(Items.STONE_SWORD))     return 5f;
        if (stack.isOf(Items.WOODEN_SWORD))    return 3f;
        if (stack.isOf(Items.NETHERITE_AXE))   return 8f;
        if (stack.isOf(Items.DIAMOND_AXE))     return 7f;
        if (stack.isOf(Items.IRON_AXE))        return 5f;
        return 0f;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoTotem.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoTotem extends SkywareModule {

    private final Setting health = slider("health", "Health Threshold", 10f, 1f, 20f, 1f);

    public AutoTotem() { super("autototem", "AutoTotem", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        boolean offhandHasTotem = client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
        if (offhandHasTotem) return;

        int totemSlot = findTotemSlot(client);
        if (totemSlot < 0) return;

        // Swap hotbar slot N with offhand slot 40. Slot numbering:
        // 0-8 = hotbar, 9-35 = main inventory, 36-39 = armor, 40 = offhand.
        client.interactionManager.clickSlot(
                client.player.currentScreenHandler.syncId,
                totemSlot,
                40,            // offhand slot index in the player screen handler
                SlotActionType.SWAP,
                client.player);
    }

    private static int findTotemSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoArmor.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

public final class AutoArmor extends SkywareModule {

    public AutoArmor() { super("autoarmor", "AutoArmor", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!client.player.getEquippedStack(slot).isEmpty()) continue;
            int bestSlot = findBestArmorFor(client, slot);
            if (bestSlot < 0) continue;
            int armorSlotId = 36 + armorSlotIndex(slot);
            client.interactionManager.clickSlot(
                    client.player.currentScreenHandler.syncId,
                    bestSlot,
                    armorSlotId,
                    SlotActionType.SWAP,
                    client.player);
            return;
        }
    }

    private static int armorSlotIndex(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 3;
            case CHEST -> 2;
            case LEGS -> 1;
            case FEET -> 0;
            default -> 0;
        };
    }

    private static int findBestArmorFor(MinecraftClient client, EquipmentSlot slot) {
        int best = -1;
        int bestScore = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
            if (equippable == null || equippable.slot() != slot) continue;

            // Prefer the piece with the most remaining durability.
            int score = stack.getMaxDamage() - stack.getDamage();
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/CrystalAura.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * CrystalAura detects nearby End Crystals and attacks them, then places
 * obsidian + crystal at the target's feet. The placing half is server-
 * validated and complex; this skeleton handles the attack half plus
 * the range/config surface.
 */
public final class CrystalAura extends SkywareModule {

    private final Setting range  = slider("range", "Range", 6.0f, 2.0f, 10.0f, 0.5f);
    private final Setting breakRange = slider("breakRange", "Break Range", 4.5f, 2.0f, 8.0f, 0.5f);
    private final Setting place  = bool("place", "Place Crystals", false);
    private final Setting players = bool("players", "Target Players", true);
    private final Setting mobs    = bool("mobs", "Target Mobs", true);

    public CrystalAura() { super("crystalaura", "CrystalAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        double brSq = breakRange.getFloat() * breakRange.getFloat();
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof EndCrystalEntity crystal)) continue;
            if (client.player.squaredDistanceTo(crystal) > brSq) continue;
            client.interactionManager.attackEntity(client.player, crystal);
            client.player.swingHand(Hand.MAIN_HAND);
            return; // one per tick
        }
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AnchorAura.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AnchorAura extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public AnchorAura() { super("anchoraura", "AnchorAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        BlockPos center = client.player.getBlockPos();
        int r = (int) Math.ceil(range.getFloat());

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!client.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) continue;

                    // Charge or detonate depending on charge level
                    int charge = client.world.getBlockState(pos)
                            .get(net.minecraft.state.property.Properties.CHARGES);

                    if (charge > 0) {
                        // Detonate: interact with an empty hand
                        int emptySlot = findEmptySlot(client);
                        if (emptySlot >= 0) client.player.getInventory().selectedSlot = emptySlot;
                        Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                        client.player.swingHand(Hand.MAIN_HAND);
                        return;
                    } else {
                        // Charge with glowstone
                        int glowSlot = findSlot(client, Items.GLOWSTONE);
                        if (glowSlot < 0) return;
                        if (client.player.getInventory().selectedSlot != glowSlot) {
                            client.player.getInventory().selectedSlot = glowSlot;
                            return;
                        }
                        Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                        PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                        client.player.swingHand(Hand.MAIN_HAND);
                        return;
                    }
                }
            }
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    private static int findEmptySlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isEmpty()) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/BedAura.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.block.BedBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BedAura extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public BedAura() { super("bedaura", "BedAura", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        BlockPos center = client.player.getBlockPos();
        int r = (int) Math.ceil(range.getFloat());

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    if (!(client.world.getBlockState(pos).getBlock() instanceof BedBlock)) continue;

                    Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                    PacketUtil.sendInteractBlock(pos, Direction.UP, hit, false);
                    client.player.swingHand(Hand.MAIN_HAND);
                    return;
                }
            }
        }
    }
}
FILE
cat > src/main/java/dev/skyware/modules/combat/AutoTrap.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AutoTrap extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    private static final Direction[] SIDES = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    public AutoTrap() { super("autotrap", "AutoTrap", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        int obsidianSlot = findSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) return;
        if (client.player.getInventory().selectedSlot != obsidianSlot) {
            client.player.getInventory().selectedSlot = obsidianSlot;
            return;
        }

        BlockPos feet = target.getBlockPos();
        BlockPos below = feet.down();

        for (Direction dir : SIDES) {
            BlockPos pos = below.offset(dir);
            if (!client.world.getBlockState(pos).isAir()) continue;
            if (!client.world.getBlockState(pos.down()).isSolidBlock(client.world, pos.down())) continue;

            Vec3d hit = new Vec3d(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            PacketUtil.sendInteractBlock(pos.down(), Direction.UP, hit, false);
            client.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoWeb.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AutoWeb extends SkywareModule {

    private final Setting range = slider("range", "Range", 5.0f, 2.0f, 8.0f, 0.5f);

    public AutoWeb() { super("autoweb", "AutoWeb", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = CombatUtil.findTarget(client, 360f, range.getFloat(), true, false, false);
        if (target == null) return;

        int webSlot = findSlot(client, Items.COBWEB);
        if (webSlot < 0) return;
        if (client.player.getInventory().selectedSlot != webSlot) {
            client.player.getInventory().selectedSlot = webSlot;
            return;
        }

        BlockPos feet = target.getBlockPos();
        if (!client.world.getBlockState(feet).isAir()) return;
        BlockPos below = feet.down();
        if (!client.world.getBlockState(below).isSolidBlock(client.world, below)) return;

        Vec3d hit = new Vec3d(feet.getX() + 0.5, feet.getY() + 1.0, feet.getZ() + 0.5);
        PacketUtil.sendInteractBlock(below, Direction.UP, hit, false);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(item)) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Surround.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import dev.skyware.packet.PacketUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Surround extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.5f);

    private static final Direction[] SIDES = {
            Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST
    };

    public Surround() { super("surround", "Surround", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        int obsidianSlot = findSlot(client, Items.OBSIDIAN);
        if (obsidianSlot < 0) return;
        if (client.player.getInventory().selectedSlot != obsidianSlot) {
            client.player.getInventory().selectedSlot = obsidianSlot;
            return;
        }

        BlockPos feet = client.player.getBlockPos();
        BlockPos below = feet.down();

        for (Direction dir : SIDES) {
            BlockPos target = below.offset(dir);
            if (!client.world.getBlockState(target).isAir()) continue;
            if (!client.world.getBlockState(target.down()).isSolidBlock(client.world, target.down())) continue;

            Vec3d hit = new Vec3d(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5);
            PacketUtil.sendInteractBlock(target.down(), Direction.UP, hit, false);
            client.player.swingHand(Hand.MAIN_HAND);
            return; // one block per tick
        }
    }

    private static int findSlot(MinecraftClient client, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isOf(item)) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Hitbox.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.state.HitboxState;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

public final class Hitbox extends SkywareModule {

    private final Setting size = slider("size", "Hitbox Size", 1.0f, 0.5f, 2.0f, 0.1f);

    public Hitbox() { super("hitbox", "Hitbox", "Combat"); }

    @Override
    protected void onDisable() { HitboxState.scale = 1.0f; }

    @Override
    public void tick(MinecraftClient client) {
        HitboxState.scale = size.getFloat();
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/Backtrack.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

public final class Backtrack extends SkywareModule {

    private static volatile boolean active = false;
    private static volatile long delayMs = 100L;
    private static final Deque<Queued> QUEUE = new ArrayDeque<>();
    private static final ThreadLocal<Boolean> REPLAYING = ThreadLocal.withInitial(() -> false);

    private final Setting delay = slider("delay", "Delay (ms)", 100f, 50f, 500f, 10f);

    public Backtrack() { super("backtrack", "Backtrack", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() {
        active = false;
        flush();
    }

    @Override
    public void tick(MinecraftClient client) {
        delayMs = (long) delay.getFloat();
        if (client.player == null || client.player.networkHandler == null) return;
        long now = System.currentTimeMillis();
        Iterator<Queued> it = QUEUE.iterator();
        while (it.hasNext()) {
            Queued q = it.next();
            if (now - q.timestamp >= delayMs) {
                it.remove();
                sendQueued(client, q.packet);
            }
        }
    }

    public static boolean shouldDelay() { return active && !REPLAYING.get(); }

    private static void sendQueued(MinecraftClient client, Packet<?> packet) {
        REPLAYING.set(true);
        try {
            client.player.networkHandler.sendPacket(packet);
        } finally {
            REPLAYING.set(false);
        }
    }

    public static void enqueue(Packet<?> packet) {
        QUEUE.addLast(new Queued(packet, System.currentTimeMillis()));
    }

    private static void flush() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) {
            QUEUE.clear();
            return;
        }
        while (!QUEUE.isEmpty()) {
            sendQueued(client, QUEUE.pollFirst().packet);
        }
    }

    private record Queued(Packet<?> packet, long timestamp) {}
}
FILE

cat > src/main/java/dev/skyware/modules/combat/KeepSprint.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public final class KeepSprint extends SkywareModule {

    private static volatile boolean active = false;

    public KeepSprint() { super("keepsprint", "KeepSprint", "Combat"); }

    public static boolean isActive() { return active; }

    @Override
    protected void onEnable() { active = true; }
    @Override
    protected void onDisable() { active = false; }

    @Override
    public void tick(MinecraftClient client) { /* handled by mixin */ }

    public static void enforce(ClientPlayerEntity player) {
        if (player == null) return;
        if (player.isSprinting()) return;
        if (player.input != null && player.input.playerInput.forward()) {
            player.setSprinting(true);
        }
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/SuperKnockback.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;

/**
 * SuperKnockback buffers sprint attacks to maximise knockback.
 * Skeleton exposes the config surface.
 */
public final class SuperKnockback extends SkywareModule {

    private final Setting damage = slider("damage", "Damage Boost", 1.0f, 0.5f, 2.0f, 0.1f);

    public SuperKnockback() { super("superknockback", "SuperKnockback", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        // Knockback is server-side; skeleton only.
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoRod.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/**
 * AutoRod switches to a fishing rod and casts it at a nearby target
 * to pull them.
 */
public final class AutoRod extends SkywareModule {

    private final Setting range = slider("range", "Range", 8.0f, 3.0f, 16.0f, 0.5f);

    public AutoRod() { super("autorod", "AutoRod", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        Entity target = CombatUtil.findTarget(client, 90f, range.getFloat(), true, true, false);
        if (target == null) return;
        int rodSlot = findRodSlot(client);
        if (rodSlot < 0) return;
        if (client.player.getInventory().selectedSlot != rodSlot) {
            client.player.getInventory().selectedSlot = rodSlot;
            return;
        }
        if (client.interactionManager != null) {
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            client.player.swingHand(Hand.MAIN_HAND);
        }
    }

    private static int findRodSlot(MinecraftClient client) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.getItem() instanceof FishingRodItem) return i;
        }
        return -1;
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/ProjectileAimbot.java <<'FILE'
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
FILE

cat > src/main/java/dev/skyware/modules/combat/AutoShield.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/**
 * AutoShield raises a shield when a hostile entity is within range.
 */
public final class AutoShield extends SkywareModule {

    private final Setting range = slider("range", "Range", 4.0f, 2.0f, 6.0f, 0.1f);

    public AutoShield() { super("autoshield", "AutoShield", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        boolean hasShield = client.player.getOffHandStack().isOf(Items.SHIELD)
                || client.player.getMainHandStack().isOf(Items.SHIELD);
        if (!hasShield) return;
        boolean enemyNear = CombatUtil.findTarget(client, 360f, range.getFloat(), true, true, false) != null;
        client.options.useKey.setPressed(enemyNear);
    }
}
FILE

# ---------------------------------------------------------------------------
# Combat handler — runs every enabled module in order
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/combat/CombatHandler.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.SkywareModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

import java.util.Comparator;
import java.util.List;

/**
 * Runs combat modules each client tick, in priority order so survival
 * modules (AutoTotem, AutoArmor) fire before offensive ones.
 */
public final class CombatHandler {

    private static final List<String> PRIORITY = List.of(
            "autototem", "autoarmor", "autoblock", "autoshield", "velocity", "criticals",
            "reach", "keepSprint", "superknockback", "autoweapon",
            "crystalaura", "anchoraura", "bedaura", "surround", "autotrap", "autoweb",
            "autoclicker", "killaura", "aimbot", "triggerbot",
            "autorod", "projectileaimbot", "hitbox", "backtrack"
    );

    private CombatHandler() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(CombatHandler::tick);
    }

    private static void tick(MinecraftClient client) {
        if (client == null || client.player == null) return;
        for (SkywareModule module : ModuleRegistry.all()) {
            if (!module.isEnabled()) continue;
            if (!"Combat".equals(module.category)) continue;
            try {
                module.tick(client);
            } catch (Throwable t) {
                System.err.println("[Skyware] module " + module.id + " threw: " + t);
            }
        }
    }

    public static List<String> priorityOrder() { return PRIORITY; }
}
FILE

# ---------------------------------------------------------------------------
# Aimbot and Triggerbot — rewritten as SkywareModule subclasses
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/combat/AimbotModule.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class AimbotModule extends SkywareModule {

    private final Setting range   = slider("range", "Range", 6.0f, 2.0f, 10.0f, 0.5f);
    private final Setting fov     = slider("fov", "FOV", 90f, 10f, 360f, 5f);
    private final Setting speed   = slider("speed", "Aim Speed", 0.5f, 0.05f, 1.0f, 0.05f);
    private final Setting players = bool("players", "Players", true);
    private final Setting mobs    = bool("mobs", "Mobs", true);
    private final Setting others  = bool("others", "Others", false);

    public AimbotModule() { super("aimbot", "Aimbot", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), others.getBool());
        if (target != null) CombatUtil.aimAt(client, target, speed.getFloat());
    }
}
FILE

cat > src/main/java/dev/skyware/modules/combat/TriggerbotModule.java <<'FILE'
package dev.skyware.modules.combat;

import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

public final class TriggerbotModule extends SkywareModule {

    private final Setting range   = slider("range", "Range", 4.5f, 2.0f, 6.0f, 0.1f);
    private final Setting fov     = slider("fov", "FOV", 15f, 1f, 90f, 1f);
    private final Setting cps     = slider("cps", "CPS", 10f, 1f, 20f, 1f);
    private final Setting players = bool("players", "Players", true);
    private final Setting mobs    = bool("mobs", "Mobs", true);
    private final Setting others  = bool("others", "Others", false);

    private long lastAttack = 0L;

    public TriggerbotModule() { super("triggerbot", "Triggerbot", "Combat"); }

    @Override
    public void tick(MinecraftClient client) {
        Entity target = CombatUtil.findTarget(client, fov.getFloat(), range.getFloat(),
                players.getBool(), mobs.getBool(), others.getBool());
        if (target == null) return;
        long interval = (long) (1000.0 / Math.max(1f, cps.getFloat()));
        long now = System.currentTimeMillis();
        if (now - lastAttack < interval) return;
        if (CombatUtil.attackIfReady(client, target)) lastAttack = now;
    }
}
FILE

# ---------------------------------------------------------------------------
# Wire Aimbot / Triggerbot into the registry
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/modules/ModuleRegistry.java <<'FILE'
package dev.skyware.modules;

import dev.skyware.modules.combat.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registers every module in the client. */
public final class ModuleRegistry {

    private static final List<SkywareModule> ALL = new ArrayList<>();
    private static final Map<String, List<SkywareModule>> BY_CATEGORY = new LinkedHashMap<>();

    private ModuleRegistry() {}

    public static void registerAll() {
        if (!ALL.isEmpty()) return;

        // ---- Combat ----
        add(new KillAura());
        add(new AutoClicker());
        add(new AimbotModule());
        add(new TriggerbotModule());
        add(new Reach());
        add(new Velocity());
        add(new Criticals());
        add(new AutoBlock());
        add(new AutoWeapon());
        add(new AutoTotem());
        add(new AutoArmor());
        add(new CrystalAura());
        add(new AnchorAura());
        add(new BedAura());
        add(new AutoTrap());
        add(new AutoWeb());
        add(new Surround());
        add(new Hitbox());
        add(new Backtrack());
        add(new KeepSprint());
        add(new SuperKnockback());
        add(new AutoRod());
        add(new ProjectileAimbot());
        add(new AutoShield());

        // ---- movement / player / visuals / world ----
        add(new Placeholder("movement_hud", "Movement HUD", "Movement"));
        add(new Placeholder("sprint_status", "Sprint Status", "Movement"));
        add(new Placeholder("coordinates", "Coordinates", "Player"));
        add(new Placeholder("session_info", "Session Info", "Player"));
        add(new Placeholder("crosshair", "Crosshair", "Visuals"));
        add(new Placeholder("keystrokes", "Keystrokes", "Visuals"));
        add(new Placeholder("fps_display", "FPS Display", "Visuals"));
        add(new Placeholder("world_info", "World Information", "World"));
        add(new Placeholder("time_display", "Time Display", "World"));
    }

    private static void add(SkywareModule m) {
        ALL.add(m);
        BY_CATEGORY.computeIfAbsent(m.category, k -> new ArrayList<>()).add(m);
    }

    public static List<SkywareModule> all() { return ALL; }
    public static List<SkywareModule> byCategory(String category) {
        return BY_CATEGORY.getOrDefault(category, List.of());
    }
    public static List<String> categories() { return new ArrayList<>(BY_CATEGORY.keySet()); }
    public static SkywareModule byId(String id) {
        for (SkywareModule m : ALL) if (m.id.equals(id)) return m;
        return null;
    }

    public static final class Placeholder extends SkywareModule {
        public Placeholder(String id, String name, String category) { super(id, name, category); }
        @Override public void tick(net.minecraft.client.MinecraftClient client) {}
    }
}
FILE

# ---------------------------------------------------------------------------
# Client entrypoint
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/SkywareClient.java <<'FILE'
package dev.skyware;

import dev.skyware.gui.SkywareClickGui;
import dev.skyware.gui.SkywareNotifications;
import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.combat.CombatHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class SkywareClient implements ClientModInitializer {

    public static final String MOD_ID = "skyware";

    @Nullable
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        ModuleRegistry.registerAll();
        SkywareNotifications.initialize();
        CombatHandler.initialize();
        SkywareNotifications.show("Skyware loaded.");

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.skyware.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.skyware.general"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || client.player == null) return;
            if (openGuiKey != null) {
                while (openGuiKey.wasPressed()) {
                    if (client.currentScreen instanceof SkywareClickGui gui && !gui.isClosing()) {
                        gui.requestClose();
                    } else if (!(client.currentScreen instanceof SkywareClickGui)) {
                        client.setScreen(new SkywareClickGui());
                    }
                }
            }
        });
    }
}
FILE

# ---------------------------------------------------------------------------
# GUI — driven by ModuleRegistry
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/gui/SkywareClickGui.java <<'FILE'
package dev.skyware.gui;

import dev.skyware.modules.ModuleRegistry;
import dev.skyware.modules.Setting;
import dev.skyware.modules.SkywareModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public final class SkywareClickGui extends Screen {

    private static final int BACKDROP      = 0xFF050A12;
    private static final int WINDOW        = 0xFF0B111D;
    private static final int SIDEBAR       = 0xFF090F19;
    private static final int SURFACE       = 0xFF111B2A;
    private static final int SURFACE_HOVER = 0xFF17263A;
    private static final int BORDER        = 0xFF202E40;
    private static final int CYAN          = 0xFF56D9F5;
    private static final int WHITE         = 0xFFE8F0FA;
    private static final int MUTED         = 0xFF7F91A8;

    private static final long OPEN_MS = 240L, CLOSE_MS = 190L;
    private static final int WINDOW_MAX_W = 472, WINDOW_MAX_H = 420;
    private static final int SIDEBAR_W = 116, PAD = 19;

    private String selectedCategory = "Combat";
    private long openedAt = -1L;
    private long closingAt = -1L;
    private int scrollOffset = 0;

    private int cachedLeft, cachedTop, cachedWindowW, cachedWindowH;
    private int cachedListTop, cachedListBottom, cachedContentHeight;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        List<String> cats = ModuleRegistry.categories();
        if (!cats.isEmpty() && !cats.contains(selectedCategory)) selectedCategory = cats.get(0);
        loadStates();
    }

    public boolean isClosing() { return closingAt >= 0L; }
    public void requestClose() { if (closingAt < 0L) closingAt = System.currentTimeMillis(); }

    // ---- animation ----

    private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static float easeOut(float v) { float t = clamp01(v); return 1f - (float) Math.pow(1 - t, 3); }

    private float currentScale(long now) {
        if (openedAt < 0L) return 0.965f;
        float open = easeOut((now - openedAt) / (float) OPEN_MS);
        float vis = closingAt < 0L ? open : 1f - easeOut((now - closingAt) / (float) CLOSE_MS);
        return 0.965f + 0.035f * vis;
    }

    private double[] logicalMouse(double mx, double my, long now) {
        float s = currentScale(now);
        double cx = width / 2.0, cy = height / 2.0;
        return new double[]{(mx - cx) / s + cx, (my - cy) / s + cy};
    }

    // ---- config ----

    private static Path statePath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("skyware.properties");
    }

    private void loadStates() {
        Path path = statePath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) { p.load(in); }
        catch (IOException e) { System.err.println("[Skyware] load: " + e.getMessage()); return; }

        for (SkywareModule m : ModuleRegistry.all()) {
            String enabledKey = "module." + m.id + ".enabled";
            String v = p.getProperty(enabledKey);
            if (v != null) m.setEnabled(v.equalsIgnoreCase("true"));
            for (Setting s : m.settings) {
                String key = "module." + m.id + "." + s.key;
                String sv = p.getProperty(key);
                if (sv == null) continue;
                try {
                    switch (s.type) {
                        case BOOL -> s.setBool(sv.equalsIgnoreCase("true"));
                        case FLOAT -> s.setFloat(Float.parseFloat(sv));
                        case INT -> s.setInt(Integer.parseInt(sv));
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void saveStates() {
        Path path = statePath();
        Properties p = new Properties();
        for (SkywareModule m : ModuleRegistry.all()) {
            p.setProperty("module." + m.id + ".enabled", Boolean.toString(m.isEnabled()));
            for (Setting s : m.settings) {
                String key = "module." + m.id + "." + s.key;
                switch (s.type) {
                    case BOOL -> p.setProperty(key, Boolean.toString(s.getBool()));
                    case FLOAT -> p.setProperty(key, Float.toString(s.getFloat()));
                    case INT -> p.setProperty(key, Integer.toString(s.getInt()));
                }
            }
        }
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) { p.store(out, "Skyware module states"); }
        } catch (IOException e) { System.err.println("[Skyware] save: " + e.getMessage()); }
    }

    // ---- drawing ----

    private static Text mono(String s) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private void drawButton(DrawContext c, int x, int y, int w, int h, String text, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        c.fill(x, y, x + w, y + h, hover ? SURFACE_HOVER : BORDER);
        c.drawText(textRenderer, text, x + w / 2 - textRenderer.getWidth(text) / 2, y + h / 2 - 4, WHITE, false);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        if (openedAt < 0L) openedAt = now;

        double[] m = logicalMouse(mouseX, mouseY, now);
        int ux = (int) m[0], uy = (int) m[1];
        float scale = currentScale(now);

        int pw = Math.max(240, Math.min(WINDOW_MAX_W, width - 32));
        int ph = Math.max(180, Math.min(WINDOW_MAX_H, height - 32));
        int cx = width / 2, cy = height / 2;
        int left = cx - pw / 2, top = cy - ph / 2, right = left + pw, bottom = top + ph;

        cachedLeft = left; cachedTop = top; cachedWindowW = pw; cachedWindowH = ph;

        c.getMatrices().push();
        try {
            c.getMatrices().translate(cx, cy, 0);
            c.getMatrices().scale(scale, scale, 1f);
            c.getMatrices().translate(-cx, -cy, 0);

            c.fill(left, top, right, bottom, WINDOW);
            c.fill(left, top, right, top + 1, BORDER);
            c.fill(left, top, left + 1, bottom, BORDER);
            c.fill(right - 1, top, right, bottom, BORDER);
            c.fill(left, bottom - 1, right, bottom, BORDER);

            int sw = SIDEBAR_W;
            c.fill(left + 1, top + 1, left + sw, bottom - 1, SIDEBAR);
            c.fill(left + sw, top + 1, left + sw + 1, bottom - 1, BORDER);

            c.fill(left + 13, top + 15, left + 16, top + 34, CYAN);
            c.drawText(textRenderer, "skyware", left + 23, top + 14, WHITE, false);
            c.drawText(textRenderer, mono("CLIENT  /  0.1.0"), left + 23, top + 28, MUTED, false);
            c.fill(left + 12, top + 48, left + sw - 12, top + 49, BORDER);

            int ny = top + 62;
            for (String cat : ModuleRegistry.categories()) {
                boolean sel = cat.equals(selectedCategory);
                boolean hover = ux >= left + 10 && ux <= left + sw - 10 && uy >= ny - 4 && uy <= ny + 20;
                if (sel) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE_HOVER);
                    c.fill(left + 10, ny - 4, left + 12, ny + 20, CYAN);
                } else if (hover) c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE);
                c.drawText(textRenderer, cat, left + 20, ny + 3, sel ? CYAN : (hover ? WHITE : MUTED), false);
                ny += 29;
            }

            c.fill(left + 12, bottom - 34, left + sw - 12, bottom - 33, BORDER);
            c.drawText(textRenderer, mono("RIGHT SHIFT"), left + 15, bottom - 24, MUTED, false);
            c.drawText(textRenderer, mono("TOGGLE UI"), left + 15, bottom - 13, MUTED, false);

            int x = left + sw + PAD;
            int rr = right - 15;
            List<SkywareModule> mods = ModuleRegistry.byCategory(selectedCategory);

            c.drawText(textRenderer, selectedCategory.toUpperCase(), x, top + 16, CYAN, false);
            c.drawText(textRenderer, mono("MODULES  /  " + mods.size()), x, top + 30, MUTED, false);
            c.fill(x, top + 44, rr, top + 45, BORDER);

            int listTop = top + 57;
            int listBottom = bottom - 30;
            cachedListTop = listTop; cachedListBottom = listBottom;

            int y = listTop - scrollOffset;
            c.enableScissor(x, listTop, rr, listBottom);

            int contentHeight = 0;
            for (SkywareModule m2 : mods) {
                int h = 24 + m2.settings.size() * 14;
                if (m2.settings.isEmpty()) h = 24;
                boolean active = m2.isEnabled();
                boolean hover = ux >= x && ux <= rr && uy >= y && uy <= y + h
                        && uy >= listTop && uy <= listBottom;

                c.fill(x, y, rr, y + h, hover ? SURFACE_HOVER : SURFACE);
                c.fill(x, y, x + 1, y + h, active ? CYAN : BORDER);
                c.drawText(textRenderer, m2.name, x + 10, y + 7, WHITE, false);

                // enable/disable toggle on the right
                int tx = rr - 32, ty = y + 6;
                c.fill(tx, ty, tx + 24, ty + 12, active ? 0xFF16485A : 0xFF263345);
                int kx = active ? tx + 13 : tx + 2;
                c.fill(kx, ty + 2, kx + 9, ty + 10, active ? CYAN : 0xFF8796A8);

                // settings rows
                int sy = y + 22;
                for (Setting s : m2.settings) {
                    c.drawText(textRenderer, mono(s.label), x + 10, sy, MUTED, false);
                    String value = s.displayValue();
                    int vw = textRenderer.getWidth(value);
                    c.drawText(textRenderer, mono(value), rr - 10 - vw, sy, WHITE, false);

                    if (s.type != Setting.Type.BOOL) {
                        int bx = rr - 10 - vw - 26;
                        drawButton(c, bx, sy - 2, 11, 10, "-", ux, uy);
                        drawButton(c, bx + 13, sy - 2, 11, 10, "+", ux, uy);
                    }
                    sy += 14;
                }

                y += h + 6;
                contentHeight += h + 6;
            }

            c.disableScissor();
            cachedContentHeight = Math.max(0, contentHeight - (mods.isEmpty() ? 0 : 6));

            // Visible scrollbar so the full module list is discoverable.
            int visibleHeight = Math.max(1, listBottom - listTop);
            int maxScroll = Math.max(0, contentHeight - visibleHeight);
            if (maxScroll > 0) {
                int trackX = rr - 2;
                int thumbHeight = Math.max(18, visibleHeight * visibleHeight / Math.max(visibleHeight, contentHeight));
                int thumbTravel = visibleHeight - thumbHeight;
                int thumbY = listTop + (int) ((scrollOffset / (double) maxScroll) * thumbTravel);
                c.fill(trackX, listTop, trackX + 2, listBottom, BORDER);
                c.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, CYAN);
            }

            c.drawText(textRenderer, mono("SKYWARE  /  MODULE SETTINGS"), x, bottom - 17, MUTED, false);
        } finally {
            c.getMatrices().pop();
        }

        if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
            MinecraftClient.getInstance().setScreen(null);
        }
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) { c.fill(0, 0, width, height, BACKDROP); }
    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (cachedContentHeight <= 0) return false;
        double[] mouse = logicalMouse(mx, my, System.currentTimeMillis());
        int x = cachedLeft + SIDEBAR_W + PAD;
        int right = cachedLeft + cachedWindowW - 15;
        if (mouse[0] < x || mouse[0] > right
                || mouse[1] < cachedListTop || mouse[1] > cachedListBottom) return false;

        int visible = Math.max(1, cachedListBottom - cachedListTop);
        int maxScroll = Math.max(0, cachedContentHeight - visible);
        if (maxScroll <= 0) return false;
        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset + vertical * 16));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closingAt >= 0L) return super.mouseClicked(mouseX, mouseY, button);
        long now = System.currentTimeMillis();
        double[] m = logicalMouse(mouseX, mouseY, now);
        double ux = m[0], uy = m[1];

        if (ux < cachedLeft || ux > cachedLeft + cachedWindowW
                || uy < cachedTop || uy > cachedTop + cachedWindowH) {
            requestClose();
            return true;
        }

        int ny = cachedTop + 62;
        for (String cat : ModuleRegistry.categories()) {
            if (ux >= cachedLeft + 10 && ux <= cachedLeft + SIDEBAR_W - 10
                    && uy >= ny - 4 && uy <= ny + 20) {
                selectedCategory = cat;
                scrollOffset = 0;
                return true;
            }
            ny += 29;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = cachedLeft + SIDEBAR_W + PAD;
        int rr = cachedLeft + cachedWindowW - 15;
        int y = cachedListTop - scrollOffset;

        for (SkywareModule mod : ModuleRegistry.byCategory(selectedCategory)) {
            int h = 24 + mod.settings.size() * 14;
            if (mod.settings.isEmpty()) h = 24;

            if (ux >= x && ux <= rr && uy >= y && uy <= y + h
                    && uy >= cachedListTop && uy <= cachedListBottom) {

                // settings first
                int sy = y + 22;
                for (Setting s : mod.settings) {
                    String value = s.displayValue();
                    int vw = textRenderer.getWidth(value);

                    if (s.type == Setting.Type.BOOL) {
                        if (hit(ux, uy, rr - 10 - vw - 4, sy - 2, vw + 4, 10)) {
                            s.setBool(!s.getBool());
                            saveStates();
                            return true;
                        }
                    } else {
                        int bx = rr - 10 - vw - 26;
                        if (hit(ux, uy, bx, sy - 2, 11, 10)) {
                            s.adjustDown();
                            saveStates();
                            return true;
                        } else if (hit(ux, uy, bx + 13, sy - 2, 11, 10)) {
                            s.adjust(1f);
                            saveStates();
                            return true;
                        }
                    }
                    sy += 14;
                }

                // module enable toggle on the right
                int tx = rr - 32, ty = y + 6;
                if (hit(ux, uy, tx, ty, 24, 12)) {
                    mod.toggle();
                    saveStates();
                    SkywareNotifications.show(mod.name + (mod.isEnabled() ? " enabled" : " disabled"));
                    return true;
                }

                // clicking the module name row also toggles
                if (hit(ux, uy, x, y, rr - x, 20)) {
                    mod.toggle();
                    saveStates();
                    SkywareNotifications.show(mod.name + (mod.isEnabled() ? " enabled" : " disabled"));
                    return true;
                }
            }
            y += h + 6;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean hit(double ux, double uy, int x, int y, int w, int h) {
        return ux >= x && ux <= x + w && uy >= y && uy <= y + h;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            requestClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override protected void applyBlur() {}
    @Override public boolean shouldPause() { return false; }
}
FILE

# ---------------------------------------------------------------------------
# Notifications — unchanged from the version that fixed the API mismatch
# ---------------------------------------------------------------------------

cat > src/main/java/dev/skyware/gui/SkywareNotifications.java <<'FILE'
package dev.skyware.gui;

import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class SkywareNotifications {

    private static final long DURATION_MS = 2000L;
    private static final long ENTER_MS = 230L, EXIT_MS = 260L;
    private static final int BACKGROUND = 0xF20B111D, BORDER = 0xFF56D9F5;
    private static final int TEXT = 0xFFE8F0FA, MUTED = 0xFF71849B;
    private static final int MAX_VISIBLE = 4;
    private static final Identifier LAYER_ID = Identifier.of("skyware", "notifications");
    private static final List<Notification> ACTIVE = new ArrayList<>();

    private SkywareNotifications() {}

    public static void initialize() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(IdentifiedLayer.MISC_OVERLAYS, LAYER_ID,
                        (context, tickCounter) -> render(context)));
    }

    public static void show(String message) {
        if (message == null || message.isEmpty()) return;
        ACTIVE.add(new Notification(message));
        while (ACTIVE.size() > MAX_VISIBLE) ACTIVE.remove(0);
    }

    private static float clamp01(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static float easeOut(float v) { float t = clamp01(v); return 1f - (float) Math.pow(1 - t, 3); }
    private static float easeIn(float v) { float t = clamp01(v); return t * t * t; }

    private static Text mono(String s) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private static void render(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        Iterator<Notification> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Notification n = it.next();
            if (n.firstRenderedAt >= 0L && now - n.firstRenderedAt >= DURATION_MS + EXIT_MS) it.remove();
        }

        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int y = sh - 12;

        for (Notification n : ACTIVE) {
            if (n.firstRenderedAt < 0L) n.firstRenderedAt = now;
            long elapsed = now - n.firstRenderedAt;
            int w = Math.max(132, Math.min(218, renderer.getWidth(n.message) + 38));
            int h = 31;
            y -= h;
            int target = sw - w - 12;
            float enter = easeOut(elapsed / (float) ENTER_MS);
            float exit = elapsed <= DURATION_MS ? 0f : easeIn((elapsed - DURATION_MS) / (float) EXIT_MS);
            int x = target + (int) (24f * (1f - enter) + (w + 30f) * exit);

            c.fill(x, y, x + w, y + h, BACKGROUND);
            c.fill(x, y, x + 2, y + h, BORDER);
            c.fill(x + 2, y, x + w, y + 1, 0xFF26374A);
            c.drawText(renderer, mono("SKYWARE"), x + 8, y + 5, BORDER, false);
            String visible = renderer.trimToWidth(n.message, w - 16);
            c.drawText(renderer, visible, x + 8, y + 17, TEXT, false);
            int pw = Math.max(0, (int) ((w - 4) * (1.0 - Math.min(1.0, elapsed / (double) DURATION_MS))));
            c.fill(x + 2, y + h - 2, x + 2 + pw, y + h - 1, MUTED);
            y -= 7;
        }
    }

    private static final class Notification {
        private final String message;
        private long firstRenderedAt = -1L;
        private Notification(String message) { this.message = message; }
    }
}
FILE

# ---------------------------------------------------------------------------
# README
# ---------------------------------------------------------------------------


# ---------------------------------------------------------------------------
# Mixins and packet helpers
# ---------------------------------------------------------------------------

cat > src/main/resources/skyware.mixins.json <<'FILE'
{
  "required": true,
  "minVersion": "0.8",
  "package": "dev.skyware.mixin",
  "compatibilityLevel": "JAVA_21",
  "client": [
    "ClientPlayerEntityMixin",
    "ClientConnectionMixin",
    "PlayerEntityMixin",
    "MinecraftClientMixin",
    "MinecraftClientInvoker",
    "EntityMixin"
  ],
  "injectors": { "defaultRequire": 1 }
}
FILE

cat > src/main/java/dev/skyware/state/ReachState.java <<'FILE'
package dev.skyware.state;

/** Shared state read by PlayerEntityMixin. Set by the Reach module. */
public final class ReachState {
    public static volatile float extraRange = 0f;
    private ReachState() {}
}
FILE

cat > src/main/java/dev/skyware/state/HitboxState.java <<'FILE'
package dev.skyware.state;

/** Shared state read by EntityMixin. Set by the Hitbox module. */
public final class HitboxState {
    public static volatile float scale = 1.0f;
    private HitboxState() {}
}
FILE

cat > src/main/java/dev/skyware/state/CriticalsState.java <<'FILE'
package dev.skyware.state;

/** Shared state read by MinecraftClientMixin. Set by the Criticals module. */
public final class CriticalsState {
    public static volatile boolean forceCriticalNextAttack = false;
    private CriticalsState() {}
}
FILE

cat > src/main/java/dev/skyware/mixin/ClientPlayerEntityMixin.java <<'FILE'
package dev.skyware.mixin;

import dev.skyware.modules.combat.KeepSprint;
import dev.skyware.modules.combat.Velocity;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    /**
     * Hook the tick that builds outgoing movement packets.
     * Velocity and KeepSprint mutate the player's velocity/sprint state
     * right before the packet is assembled, so the altered state goes out
     * on the wire the same tick.
     */
    @Inject(method = "tickMovement", at = @At("HEAD"))
    private void skyware$beforeMovement(CallbackInfo ci) {
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;

        if (Velocity.isActive()) {
            Velocity.applyTo(self);
        }
        if (KeepSprint.isActive()) {
            KeepSprint.enforce(self);
        }
    }
}
FILE

cat > src/main/java/dev/skyware/mixin/ClientConnectionMixin.java <<'FILE'
package dev.skyware.mixin;

import dev.skyware.modules.combat.Backtrack;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {

    /**
     * Backtrack: delay outgoing PlayerMoveC2SPacket packets for a configured
     * window. All other packets pass through untouched.
     */
    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void skyware$send(Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof PlayerMoveC2SPacket && Backtrack.isActive()) {
            if (Backtrack.shouldDelay()) {
                Backtrack.enqueue(packet);
                ci.cancel();
            }
        }
    }
}
FILE

cat > src/main/java/dev/skyware/mixin/PlayerEntityMixin.java <<'FILE'
package dev.skyware.mixin;

import dev.skyware.state.ReachState;

import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    /**
     * Reach: widen the client's own entity-interaction range. The server
     * still validates the hit; this only lets the client's raycast reach
     * further. Anything past ~6 blocks will be rejected server-side.
     */
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void skyware$reach(CallbackInfoReturnable<Double> cir) {
        double base = cir.getReturnValue();
        double extra = ReachState.extraRange;
        if (extra > 0) cir.setReturnValue(base + extra);
    }

    /**
     * Reach: widen the block-interaction range too.
     */
    @Inject(method = "getBlockInteractionRange", at = @At("RETURN"), cancellable = true)
    private void skyware$blockReach(CallbackInfoReturnable<Double> cir) {
        double base = cir.getReturnValue();
        double extra = ReachState.extraRange;
        if (extra > 0) cir.setReturnValue(base + extra);
    }
}
FILE

cat > src/main/java/dev/skyware/mixin/MinecraftClientInvoker.java <<'FILE'
package dev.skyware.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes MinecraftClient's private attack method to client modules. */
@Mixin(MinecraftClient.class)
public interface MinecraftClientInvoker {
    @Invoker("doAttack")
    boolean skyware$invokeDoAttack();
}
FILE

cat > src/main/java/dev/skyware/mixin/MinecraftClientMixin.java <<'FILE'
package dev.skyware.mixin;

import dev.skyware.state.CriticalsState;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    /**
     * Criticals: right before doAttack fires, if the module has armed a
     * forced-crit, nudge the player up by 0.2 blocks so the next attack
     * tick registers as a critical (player is falling during the hit).
     *
     * doAttack returns boolean, so this callback uses CallbackInfoReturnable<Boolean>.
     */
    @Inject(method = "doAttack", at = @At("HEAD"))
    private void skyware$beforeAttack(CallbackInfoReturnable<Boolean> cir) {
        if (!CriticalsState.forceCriticalNextAttack) return;
        MinecraftClient self = (MinecraftClient) (Object) this;
        if (self.player != null && self.player.isOnGround()) {
            self.player.setVelocity(self.player.getVelocity().x, 0.2, self.player.getVelocity().z);
        }
        CriticalsState.forceCriticalNextAttack = false;
    }
}
FILE

cat > src/main/java/dev/skyware/mixin/EntityMixin.java <<'FILE'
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
FILE

cat > src/main/java/dev/skyware/packet/PacketUtil.java <<'FILE'
package dev.skyware.packet;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Convenience wrappers for the C2S packets the combat modules need. */
public final class PacketUtil {

    private PacketUtil() {}

    public static void sendLook(float yaw, float pitch, boolean onGround) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        client.player.networkHandler.sendPacket(
                new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, onGround, false));
    }

    public static void sendPosition(double x, double y, double z, boolean onGround) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        client.player.networkHandler.sendPacket(
                new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, onGround, false));
    }

    public static void sendInteractBlock(BlockPos pos, Direction side, Vec3d hitPos, boolean insideBlock) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || player.networkHandler == null || client.interactionManager == null) return;
        int sequence = client.interactionManager.getBlockBreakingProgress() == -1
                ? 0
                : 1;
        BlockHitResult hit = new BlockHitResult(hitPos, side, pos, insideBlock);
        player.networkHandler.sendPacket(
                new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, hit, sequence));
    }

    public static void sendInteractItem(Hand hand) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        client.player.networkHandler.sendPacket(
                new PlayerInteractItemC2SPacket(hand, 0, client.player.getYaw(), client.player.getPitch()));
    }

    public static void sendStartBreak(BlockPos pos, Direction direction) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        client.player.networkHandler.sendPacket(
                new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, pos, direction));
    }

    public static void sendStopBreak(BlockPos pos, Direction direction) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.player.networkHandler == null) return;
        client.player.networkHandler.sendPacket(
                new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, pos, direction));
    }
}
FILE

cat > README.md <<'FILE'
# Skyware

A dark navy + cyan Minecraft Java client interface prototype built on Fabric.

## Target
Minecraft 1.21.4 · Fabric Loader 0.20.1 · Fabric API 0.119.2+1.21.4 · Java 21 · Gradle 8.10.2 · Loom 1.9-SNAPSHOT

## Build
