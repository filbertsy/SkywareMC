#!/usr/bin/env bash
# Skyware project generator — Fabric client UI prototype
# Target: Minecraft 1.21.4 / Fabric Loader 0.16.10 / Fabric API 0.119.2 / Java 21 / Gradle 8.10.2 / Loom 1.9-SNAPSHOT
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
# Do NOT delete: .git, .github, .gitignore, LICENSE, skyware.sh, gradlew, gradlew.bat, gradle/
PRESERVE=( .git .github .gitignore LICENSE skyware.sh gradlew gradlew.bat gradle )
EXCLUDE_ARGS=()
for p in "${PRESERVE[@]}"; do
  EXCLUDE_ARGS+=( ! -name "$p" )
done

echo "[skyware] cleaning workspace (preserving: ${PRESERVE[*]})"
find . -mindepth 1 -maxdepth 1 -xdev \
  ! -name '.git' ! -name '.github' ! -name '.gitignore' ! -name 'LICENSE' \
  ! -name 'skyware.sh' ! -name 'gradlew' ! -name 'gradlew.bat' ! -name 'gradle' \
  -exec rm -rf -- {} +

# --- directory skeleton ---
mkdir -p \
  src/main/java/dev/skyware/gui \
  src/main/java/dev/skyware/modules \
  src/main/resources/assets/skyware/lang \
  gradle/wrapper

# --- gradle wrapper properties (not the jar; user must have gradle or run the wrapper) ---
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
loader_version=0.16.10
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

base {
    archivesName = project.archives_base_name
}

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

// Capture plain strings outside task closures for configuration-cache compatibility.
def modVersion = project.version.toString()
def modName = project.archives_base_name.toString()

processResources {
    inputs.property "version", modVersion
    filesMatching("fabric.mod.json") {
        expand "version": modVersion
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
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
    from("LICENSE") {
        rename { "${it}_${modName}" }
    }
}

tasks.named("remapJar") {
    archiveBaseName = modName
    archiveVersion = modVersion
    archiveClassifier = ""
    archiveFileName = "Skyware.jar"
}
FILE

cat > .gitignore <<'FILE'
# Gradle
.gradle/
build/
!gradle/wrapper/gradle-wrapper.jar

# Loom / Minecraft
run/
remappedSrc/

# IDE
*.iml
.idea/
.vscode/
*.ipr
*.iws
out/

# OS
.DS_Store
Thumbs.db

# Skyware runtime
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
  "entrypoints": {
    "client": ["dev.skyware.SkywareClient"]
  },
  "depends": {
    "fabricloader": ">=0.16.10",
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

cat > src/main/java/dev/skyware/SkywareClient.java <<'FILE'
package dev.skyware;

import dev.skyware.gui.SkywareClickGui;
import dev.skyware.gui.SkywareNotifications;
import dev.skyware.modules.Aimbot;
import dev.skyware.modules.Triggerbot;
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
        SkywareNotifications.initialize();
        Triggerbot.initialize();
        Aimbot.initialize();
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

cat > src/main/java/dev/skyware/modules/Aimbot.java <<'FILE'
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
FILE

cat > src/main/java/dev/skyware/modules/Triggerbot.java <<'FILE'
package dev.skyware.modules;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class Triggerbot {

    public static boolean enabled = false;
    public static float cps = 10.0f;       // ceiling attacks per second
    public static float delay = 50.0f;     // minimum ms between attacks
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetEntities = false;

    private static final double RANGE_BLOCKS = 4.5;
    private static final double RANGE_SQ = RANGE_BLOCKS * RANGE_BLOCKS;
    private static final double MIN_LOOK_DOT = 0.95; // approximately an 18-degree cone

    private static long lastAttackMs = 0L;

    private Triggerbot() {}

    public static void initialize() {
        lastAttackMs = 0L;
        ClientTickEvents.END_CLIENT_TICK.register(Triggerbot::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client == null || client.player == null || client.world == null) return;
        if (client.interactionManager == null) return;

        Entity target = findTarget(client);
        if (target == null) return;

        // Do not attack before the vanilla attack cooldown is fully charged.
        if (client.player.getAttackCooldownProgress(0.5f) < 1.0f) return;

        long now = System.currentTimeMillis();
        long cpsInterval = (long) (1000.0 / Math.max(1.0, cps));
        long minInterval = Math.max(cpsInterval, (long) delay);
        if (now - lastAttackMs < minInterval) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackMs = now;
    }

    /** Finds the nearest valid living target within the player's look cone and reach. */
    private static Entity findTarget(MinecraftClient client) {
        var player = client.player;
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0f);

        Entity closest = null;
        double closestDistSq = RANGE_SQ;

        for (Entity entity : client.world.getEntities()) {
            if (entity == player || !entity.isAlive() || !(entity instanceof LivingEntity)) continue;

            boolean isPlayer = entity instanceof PlayerEntity;
            boolean isMob = entity instanceof Monster;
            boolean isOther = !isPlayer && !isMob;

            if (isPlayer && !targetPlayers) continue;
            if (isMob && !targetMobs) continue;
            if (isOther && !targetEntities) continue;

            Vec3d targetPos = entity.getPos().add(0.0, entity.getHeight() * 0.5, 0.0);
            Vec3d toTarget = targetPos.subtract(eyePos);
            double distSq = toTarget.lengthSquared();
            if (distSq < 1.0E-8 || distSq > closestDistSq) continue;

            if (toTarget.normalize().dotProduct(lookVec) < MIN_LOOK_DOT) continue;

            closestDistSq = distSq;
            closest = entity;
        }

        return closest;
    }
}
FILE

cat > src/main/java/dev/skyware/gui/SkywareClickGui.java <<'FILE'
package dev.skyware.gui;

import dev.skyware.modules.Aimbot;
import dev.skyware.modules.Triggerbot;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class SkywareClickGui extends Screen {

    // ---- palette ----
    private static final int BACKDROP      = 0xFF050A12;
    private static final int WINDOW        = 0xFF0B111D;
    private static final int SIDEBAR       = 0xFF090F19;
    private static final int SURFACE       = 0xFF111B2A;
    private static final int SURFACE_HOVER = 0xFF17263A;
    private static final int BORDER        = 0xFF202E40;
    private static final int CYAN          = 0xFF56D9F5;
    private static final int WHITE         = 0xFFE8F0FA;
    private static final int MUTED         = 0xFF7F91A8;

    // ---- animation ----
    private static final long OPEN_MS  = 240L;
    private static final long CLOSE_MS = 190L;

    private static final int WINDOW_MAX_W = 472;
    private static final int WINDOW_MAX_H = 292;
    private static final int SIDEBAR_W    = 116;
    private static final int PAD          = 19;

    private final List<String> categories = List.of("Combat", "Movement", "Player", "Visuals", "World");
    private final Map<String, List<String>> modules = new LinkedHashMap<>();
    private final Map<String, Boolean> enabled = new LinkedHashMap<>();

    private String selectedCategory = "Combat";

    // first-render timestamp — fixes the "animation already finished" bug
    private long openedAt = -1L;
    private long closingAt = -1L;

    // scroll offset in logical pixels (only used if the module list overflows)
    private int scrollOffset = 0;

    // per-frame layout cache so click hit-testing matches exactly what was drawn
    private int cachedLeft, cachedTop, cachedWindowW, cachedWindowH;
    private int cachedListTop, cachedListBottom, cachedContentHeight;

    public SkywareClickGui() {
        super(Text.literal("Skyware"));
        modules.put("Combat",    List.of("Aimbot", "Triggerbot"));
        modules.put("Movement",  List.of("Movement HUD", "Sprint Status"));
        modules.put("Player",    List.of("Coordinates", "Session Info"));
        modules.put("Visuals",   List.of("Crosshair", "Keystrokes", "FPS Display"));
        modules.put("World",     List.of("World Information", "Time Display"));

        modules.values().forEach(items -> items.forEach(name -> enabled.put(name, false)));
        loadStates();
    }

    // ---- public API ----

    public boolean isClosing() {
        return closingAt >= 0L;
    }

    public void requestClose() {
        if (closingAt < 0L) closingAt = System.currentTimeMillis();
    }

    // ---- animation helpers ----

    private static float easeOut(float v) {
        float t = MathHelperClamp.clamp01(v);
        return 1.0f - (float) Math.pow(1.0f - t, 3.0);
    }

    private float currentScale(long now) {
        if (openedAt < 0L) return 0.965f;
        float open = easeOut((now - openedAt) / (float) OPEN_MS);
        float visibility = closingAt < 0L
                ? open
                : 1.0f - easeOut((now - closingAt) / (float) CLOSE_MS);
        return 0.965f + 0.035f * visibility;
    }

    private double[] logicalMouse(double mx, double my, long now) {
        float scale = currentScale(now);
        double cx = width / 2.0, cy = height / 2.0;
        return new double[]{(mx - cx) / scale + cx, (my - cy) / scale + cy};
    }

    // ---- config ----

    private static Path statePath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("skyware.properties");
    }

    private static boolean parseBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        if (v == null) return def;
        v = v.trim().toLowerCase();
        return v.equals("true") || v.equals("1") || v.equals("yes");
    }

    private static float parseFloat(Properties p, String key, float def) {
        String v = p.getProperty(key);
        if (v == null) return def;
        try {
            return Float.parseFloat(v.trim());
        } catch (NumberFormatException e) {
            System.err.println("[Skyware] bad float for " + key + ": " + v);
            return def;
        }
    }

    private void loadStates() {
        Path path = statePath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("[Skyware] could not load settings: " + e.getMessage());
            return;
        }

        // per-key safe: one bad value does not nuke the rest
        for (String name : enabled.keySet()) {
            enabled.put(name, parseBool(p, name, false));
        }

        Triggerbot.enabled        = enabled.getOrDefault("Triggerbot", false);
        Triggerbot.cps            = parseFloat(p, "Triggerbot.cps", 10.0f);
        Triggerbot.delay          = parseFloat(p, "Triggerbot.delay", 50.0f);
        Triggerbot.targetPlayers  = parseBool(p, "Triggerbot.targetPlayers", true);
        Triggerbot.targetMobs     = parseBool(p, "Triggerbot.targetMobs", true);
        Triggerbot.targetEntities = parseBool(p, "Triggerbot.targetEntities", false);

        Aimbot.enabled        = enabled.getOrDefault("Aimbot", false);
        Aimbot.smoothness     = parseFloat(p, "Aimbot.smoothness", 50.0f);
        Aimbot.fov            = parseFloat(p, "Aimbot.fov", 90.0f);
        Aimbot.targetPlayers  = parseBool(p, "Aimbot.targetPlayers", true);
        Aimbot.targetMobs     = parseBool(p, "Aimbot.targetMobs", true);
        Aimbot.targetEntities = parseBool(p, "Aimbot.targetEntities", false);
    }

    private void saveStates() {
        Path path = statePath();
        Properties p = new Properties();
        enabled.forEach((name, value) -> p.setProperty(name, Boolean.toString(value)));

        p.setProperty("Triggerbot.cps",            Float.toString(Triggerbot.cps));
        p.setProperty("Triggerbot.delay",          Float.toString(Triggerbot.delay));
        p.setProperty("Triggerbot.targetPlayers",  Boolean.toString(Triggerbot.targetPlayers));
        p.setProperty("Triggerbot.targetMobs",     Boolean.toString(Triggerbot.targetMobs));
        p.setProperty("Triggerbot.targetEntities", Boolean.toString(Triggerbot.targetEntities));

        p.setProperty("Aimbot.smoothness",     Float.toString(Aimbot.smoothness));
        p.setProperty("Aimbot.fov",            Float.toString(Aimbot.fov));
        p.setProperty("Aimbot.targetPlayers",  Boolean.toString(Aimbot.targetPlayers));
        p.setProperty("Aimbot.targetMobs",     Boolean.toString(Aimbot.targetMobs));
        p.setProperty("Aimbot.targetEntities", Boolean.toString(Aimbot.targetEntities));

        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                p.store(out, "Skyware module states");
            }
        } catch (IOException e) {
            System.err.println("[Skyware] could not save settings: " + e.getMessage());
        }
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

    private void drawToggle(DrawContext c, int x, int y, int w, int h, String text, boolean active, int mx, int my) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int bg = active ? 0xFF16485A : (hover ? SURFACE_HOVER : BORDER);
        int fg = active ? CYAN : WHITE;
        c.fill(x, y, x + w, y + h, bg);
        c.drawText(textRenderer, text, x + w / 2 - textRenderer.getWidth(text) / 2, y + h / 2 - 4, fg, false);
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
        int left = cx - pw / 2, top = cy - ph / 2;
        int right = left + pw, bottom = top + ph;

        cachedLeft = left; cachedTop = top;
        cachedWindowW = pw; cachedWindowH = ph;

        c.getMatrices().push();
        try {
            c.getMatrices().translate(cx, cy, 0);
            c.getMatrices().scale(scale, scale, 1.0f);
            c.getMatrices().translate(-cx, -cy, 0);

            // window chrome
            c.fill(left, top, right, bottom, WINDOW);
            c.fill(left, top, right, top + 1, BORDER);
            c.fill(left, top, left + 1, bottom, BORDER);
            c.fill(right - 1, top, right, bottom, BORDER);
            c.fill(left, bottom - 1, right, bottom, BORDER);

            // sidebar
            int sw = SIDEBAR_W;
            c.fill(left + 1, top + 1, left + sw, bottom - 1, SIDEBAR);
            c.fill(left + sw, top + 1, left + sw + 1, bottom - 1, BORDER);

            c.fill(left + 13, top + 15, left + 16, top + 34, CYAN);
            c.drawText(textRenderer, "skyware", left + 23, top + 14, WHITE, false);
            c.drawText(textRenderer, mono("CLIENT  /  0.1.0"), left + 23, top + 28, MUTED, false);
            c.fill(left + 12, top + 48, left + sw - 12, top + 49, BORDER);

            int ny = top + 62;
            for (String cat : categories) {
                boolean sel = cat.equals(selectedCategory);
                boolean hover = ux >= left + 10 && ux <= left + sw - 10
                        && uy >= ny - 4 && uy <= ny + 20;
                if (sel) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE_HOVER);
                    c.fill(left + 10, ny - 4, left + 12, ny + 20, CYAN);
                } else if (hover) {
                    c.fill(left + 10, ny - 4, left + sw - 10, ny + 20, SURFACE);
                }
                c.drawText(textRenderer, cat, left + 20, ny + 3,
                        sel ? CYAN : (hover ? WHITE : MUTED), false);
                ny += 29;
            }

            c.fill(left + 12, bottom - 34, left + sw - 12, bottom - 33, BORDER);
            c.drawText(textRenderer, mono("RIGHT SHIFT"), left + 15, bottom - 24, MUTED, false);
            c.drawText(textRenderer, mono("TOGGLE UI"), left + 15, bottom - 13, MUTED, false);

            // main pane
            int x = left + sw + PAD;
            int rr = right - 15;
            c.drawText(textRenderer, selectedCategory.toUpperCase(), x, top + 16, CYAN, false);
            c.drawText(textRenderer, mono("MODULES  /  " + modules.get(selectedCategory).size()),
                    x, top + 30, MUTED, false);
            c.fill(x, top + 44, rr, top + 45, BORDER);

            int listTop = top + 57;
            int listBottom = bottom - 30;
            cachedListTop = listTop; cachedListBottom = listBottom;

            int y = listTop - scrollOffset;

            // clip module list to the visible pane
            c.enableScissor(x, listTop, rr, listBottom);

            int contentHeight = 0;
            for (String module : modules.get(selectedCategory)) {
                boolean active = enabled.getOrDefault(module, false);
                int h = (module.equals("Triggerbot") || module.equals("Aimbot")) ? 90 : 39;
                boolean hover = ux >= x && ux <= rr && uy >= y && uy <= y + h
                        && uy >= listTop && uy <= listBottom;

                c.fill(x, y, rr, y + h, hover ? SURFACE_HOVER : SURFACE);
                c.fill(x, y, x + 1, y + h, active ? CYAN : BORDER);
                c.drawText(textRenderer, module, x + 10, y + 7, WHITE, false);

                if (module.equals("Triggerbot")) {
                    c.drawText(textRenderer, mono("CPS: " + (int) Triggerbot.cps), x + 10, y + 25, MUTED, false);
                    drawButton(c, x + 80,  y + 22, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 22, 20, 12, "+", ux, uy);
                    c.drawText(textRenderer, mono("DLY: " + (int) Triggerbot.delay + "ms"), x + 10, y + 45, MUTED, false);
                    drawButton(c, x + 80,  y + 42, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 42, 20, 12, "+", ux, uy);
                    drawToggle(c, x + 10,  y + 65, 45, 12, "Players",  Triggerbot.targetPlayers,  ux, uy);
                    drawToggle(c, x + 60,  y + 65, 40, 12, "Mobs",     Triggerbot.targetMobs,     ux, uy);
                    drawToggle(c, x + 105, y + 65, 55, 12, "Entities", Triggerbot.targetEntities, ux, uy);
                } else if (module.equals("Aimbot")) {
                    c.drawText(textRenderer, mono("SMTH: " + (int) Aimbot.smoothness + "%"), x + 10, y + 25, MUTED, false);
                    drawButton(c, x + 80,  y + 22, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 22, 20, 12, "+", ux, uy);
                    c.drawText(textRenderer, mono("FOV: " + (int) Aimbot.fov), x + 10, y + 45, MUTED, false);
                    drawButton(c, x + 80,  y + 42, 20, 12, "-", ux, uy);
                    drawButton(c, x + 105, y + 42, 20, 12, "+", ux, uy);
                    drawToggle(c, x + 10,  y + 65, 45, 12, "Players",  Aimbot.targetPlayers,  ux, uy);
                    drawToggle(c, x + 60,  y + 65, 40, 12, "Mobs",     Aimbot.targetMobs,     ux, uy);
                    drawToggle(c, x + 105, y + 65, 55, 12, "Entities", Aimbot.targetEntities, ux, uy);
                } else {
                    c.drawText(textRenderer, mono("CLIENT DISPLAY"), x + 10, y + 22, MUTED, false);
                }

                int tx = rr - 37, ty = y + 12;
                c.fill(tx, ty, tx + 25, ty + 13, active ? 0xFF16485A : 0xFF263345);
                int kx = active ? tx + 14 : tx + 2;
                c.fill(kx, ty + 2, kx + 9, ty + 11, active ? CYAN : 0xFF8796A8);

                y += h + 8;
                contentHeight = y - listTop;
            }

            c.disableScissor();
            cachedContentHeight = contentHeight;

            // footer
            c.drawText(textRenderer, mono("SKYWARE  /  MODULE SETTINGS"), x, bottom - 17, MUTED, false);
        } finally {
            c.getMatrices().pop();
        }

        if (closingAt >= 0L && now - closingAt >= CLOSE_MS) {
            MinecraftClient.getInstance().setScreen(null);
        }
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, BACKDROP);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // Escape is handled by keyPressed to run the close animation
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (cachedContentHeight <= 0) return false;
        int visible = Math.max(1, cachedListBottom - cachedListTop);
        int maxScroll = Math.max(0, cachedContentHeight - visible + 8);
        if (maxScroll <= 0) return false;
        scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - vertical * 16.0));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closingAt >= 0L) return super.mouseClicked(mouseX, mouseY, button);

        long now = System.currentTimeMillis();
        double[] m = logicalMouse(mouseX, mouseY, now);
        double ux = m[0], uy = m[1];

        int pw = cachedWindowW, ph = cachedWindowH;
        int l = cachedLeft, t = cachedTop;
        int sw = SIDEBAR_W;

        // click outside the window closes it
        if (ux < l || ux > l + pw || uy < t || uy > t + ph) {
            requestClose();
            return true;
        }

        // sidebar categories
        int ny = t + 62;
        for (String cat : categories) {
            if (ux >= l + 10 && ux <= l + sw - 10 && uy >= ny - 4 && uy <= ny + 20) {
                selectedCategory = cat;
                scrollOffset = 0;
                return true;
            }
            ny += 29;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = l + sw + PAD;
        int rr = l + pw - 15;
        int y = cachedListTop - scrollOffset;

        for (String module : modules.get(selectedCategory)) {
            int h = (module.equals("Triggerbot") || module.equals("Aimbot")) ? 90 : 39;

            if (ux >= x && ux <= rr && uy >= y && uy <= y + h
                    && uy >= cachedListTop && uy <= cachedListBottom) {

                boolean handledSetting = false;

                if (module.equals("Triggerbot")) {
                    if (hit(ux, uy, x + 80,  y + 22, 20, 12))  { Triggerbot.cps = clamp(Triggerbot.cps - 1.0f, 1.0f, 20.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 22, 20, 12)) { Triggerbot.cps = clamp(Triggerbot.cps + 1.0f, 1.0f, 20.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 80,  y + 42, 20, 12))  { Triggerbot.delay = clamp(Triggerbot.delay - 10.0f, 0.0f, 2000.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 42, 20, 12)) { Triggerbot.delay = clamp(Triggerbot.delay + 10.0f, 0.0f, 2000.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 10,  y + 65, 45, 12))  { Triggerbot.targetPlayers = !Triggerbot.targetPlayers; handledSetting = true; }
                    else if (hit(ux, uy, x + 60,  y + 65, 40, 12))  { Triggerbot.targetMobs = !Triggerbot.targetMobs; handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 65, 55, 12)) { Triggerbot.targetEntities = !Triggerbot.targetEntities; handledSetting = true; }
                } else if (module.equals("Aimbot")) {
                    if (hit(ux, uy, x + 80,  y + 22, 20, 12))  { Aimbot.smoothness = clamp(Aimbot.smoothness - 5.0f, 1.0f, 100.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 22, 20, 12)) { Aimbot.smoothness = clamp(Aimbot.smoothness + 5.0f, 1.0f, 100.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 80,  y + 42, 20, 12))  { Aimbot.fov = clamp(Aimbot.fov - 5.0f, 10.0f, 180.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 42, 20, 12)) { Aimbot.fov = clamp(Aimbot.fov + 5.0f, 10.0f, 180.0f); handledSetting = true; }
                    else if (hit(ux, uy, x + 10,  y + 65, 45, 12))  { Aimbot.targetPlayers = !Aimbot.targetPlayers; handledSetting = true; }
                    else if (hit(ux, uy, x + 60,  y + 65, 40, 12))  { Aimbot.targetMobs = !Aimbot.targetMobs; handledSetting = true; }
                    else if (hit(ux, uy, x + 105, y + 65, 55, 12)) { Aimbot.targetEntities = !Aimbot.targetEntities; handledSetting = true; }
                }

                if (handledSetting) {
                    saveStates();
                    return true;
                }

                // otherwise, toggle the module itself
                boolean was = enabled.getOrDefault(module, false);
                enabled.put(module, !was);
                if (module.equals("Triggerbot")) Triggerbot.enabled = !was;
                if (module.equals("Aimbot"))     Aimbot.enabled = !was;
                saveStates();
                SkywareNotifications.show(module + (!was ? " enabled" : " disabled"));
                return true;
            }

            y += h + 8;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean hit(double ux, double uy, int x, int y, int w, int h) {
        return ux >= x && ux <= x + w && uy >= y && uy <= y + h;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            requestClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void applyBlur() {
        // no blur — keeps the UI crisp over the game world
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // tiny local clamp util so we don't depend on MathHelper here
    private static final class MathHelperClamp {
        private MathHelperClamp() {}
        static float clamp01(float v) {
            return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
        }
    }
}
FILE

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
    private static final long ENTER_MS    = 230L;
    private static final long EXIT_MS     = 260L;

    private static final int BACKGROUND = 0xF20B111D;
    private static final int BORDER     = 0xFF56D9F5;
    private static final int TEXT       = 0xFFE8F0FA;
    private static final int MUTED      = 0xFF71849B;

    private static final int MAX_VISIBLE = 4;
    private static final Identifier LAYER_ID = Identifier.of("skyware", "notifications");

    private static final List<Notification> ACTIVE = new ArrayList<>();

    private SkywareNotifications() {}

    public static void initialize() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerAfter(
                        IdentifiedLayer.CHAT,
                        LAYER_ID,
                        (context, tickCounter) -> render(context)
                )
        );
    }

    public static void show(String message) {
        if (message == null || message.isEmpty()) return;
        ACTIVE.add(new Notification(message));
        while (ACTIVE.size() > MAX_VISIBLE) {
            ACTIVE.remove(0);
        }
    }

    private static float easeOut(float v) {
        float t = clamp01(v);
        return 1.0f - (float) Math.pow(1.0f - t, 3.0);
    }

    private static float easeIn(float v) {
        float t = clamp01(v);
        return t * t * t;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }

    private static Text mono(String s) {
        return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft", "uniform")));
    }

    private static void render(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        TextRenderer renderer = client.textRenderer;
        long now = System.currentTimeMillis();

        // expire
        Iterator<Notification> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Notification n = it.next();
            if (n.firstRenderedAt >= 0L && now - n.firstRenderedAt >= DURATION_MS + EXIT_MS) {
                it.remove();
            }
        }

        int sw = c.getScaledWindowWidth();
        int sh = c.getScaledWindowHeight();
        int y = sh - 12;

        for (Notification n : ACTIVE) {
            if (n.firstRenderedAt < 0L) n.firstRenderedAt = now;
            long elapsed = now - n.firstRenderedAt;

            int w = Math.max(132, Math.min(218, renderer.getWidth(n.message) + 38));
            int h = 31;
            y -= h;

            int target = sw - w - 12;
            float enter = easeOut(elapsed / (float) ENTER_MS);
            float exit = elapsed <= DURATION_MS
                    ? 0.0f
                    : easeIn((elapsed - DURATION_MS) / (float) EXIT_MS);

            int x = target + (int) (24.0f * (1.0f - enter) + (w + 30.0f) * exit);

            c.fill(x, y, x + w, y + h, BACKGROUND);
            c.fill(x, y, x + 2, y + h, BORDER);
            c.fill(x + 2, y, x + w, y + 1, 0xFF26374A);

            c.drawText(renderer, mono("SKYWARE"), x + 8, y + 5, BORDER, false);

            String visibleMessage = renderer.trimToWidth(n.message, w - 16);
            c.drawText(renderer, visibleMessage, x + 8, y + 17, TEXT, false);

            int progressW = Math.max(0, (int) ((w - 4) * (1.0 - Math.min(1.0, elapsed / (double) DURATION_MS))));
            c.fill(x + 2, y + h - 2, x + 2 + progressW, y + h - 1, MUTED);

            y -= 7;
        }
    }

    private static final class Notification {
        private final String message;
        private long firstRenderedAt = -1L;

        private Notification(String message) {
            this.message = message;
        }
    }
}
FILE

cat > README.md <<'FILE'
# Skyware

A dark navy + cyan Minecraft Java client interface prototype built on Fabric.

## Target

- Minecraft 1.21.4
- Fabric Loader 0.16.10
- Fabric API 0.119.2+1.21.4
- Yarn mappings 1.21.4+build.8
- Java 21
- Gradle 8.10.2
- Fabric Loom 1.9-SNAPSHOT

## Build

```bash
./gradlew build
