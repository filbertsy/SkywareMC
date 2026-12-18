#!/usr/bin/env bash
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$ROOT"
if [[ ! -d .git || ! -d .github/workflows || ! -f skyware.sh ]]; then
  echo "Run skyware.sh from the SkywareMC repository root."
  exit 1
fi
find . -mindepth 1 -maxdepth 1 ! -name .git ! -name .github ! -name skyware.sh -exec rm -rf -- {} +
mkdir -p src/main/java/dev/skyware/gui src/main/resources
cat > settings.gradle <<'FILE'
pluginManagement {
    repositories {
        maven { name = "Fabric"; url = "https://maven.fabricmc.net/" }
        gradlePluginPortal()
        mavenCentral()
    }
}
rootProject.name = "Skyware"
FILE
cat > gradle.properties <<'FILE'
org.gradle.jvmargs=-Xmx2G
org.gradle.parallel=true
minecraft_version=1.21.4
yarn_mappings=1.21.4+build.8
loader_version=0.16.10
fabric_version=0.119.2+1.21.4
mod_version=0.1.0
maven_group=dev.skyware
archives_base_name=skyware
FILE
cat > build.gradle <<'FILE'
plugins { id 'fabric-loom' version '1.9-SNAPSHOT' }
version = project.mod_version
group = project.maven_group
base { archivesName = project.archives_base_name }
repositories { mavenCentral() }
dependencies {
    minecraft("com.mojang:minecraft:" + project.minecraft_version)
    mappings("net.fabricmc:yarn:" + project.yarn_mappings + ":v2")
    modImplementation("net.fabricmc:fabric-loader:" + project.loader_version)
    modImplementation("net.fabricmc.fabric-api:fabric-api:" + project.fabric_version)
}
processResources {
    inputs.property "version", project.version
    filesMatching("fabric.mod.json") { expand "version": project.version }
}
tasks.withType(JavaCompile).configureEach {
    options.release = 21
    options.encoding = "UTF-8"
}
java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    withSourcesJar()
}
tasks.named("remapJar") { archiveFileName = "Skyware.jar" }
FILE
cat > src/main/resources/fabric.mod.json <<'FILE'
{
  "schemaVersion": 1,
  "id": "skyware",
  "version": "\${version}",
  "name": "Skyware",
  "description": "A modular Minecraft client interface prototype built with Fabric.",
  "authors": ["filbertsy"],
  "environment": "client",
  "entrypoints": { "client": ["dev.skyware.SkywareClient"] },
  "depends": {
    "fabricloader": ">=0.16.10",
    "minecraft": "1.21.4",
    "java": ">=21",
    "fabric-api": "*"
  }
}
FILE
cat > src/main/java/dev/skyware/SkywareClient.java <<'FILE'
package dev.skyware;
import dev.skyware.gui.SkywareClickGui;
import dev.skyware.gui.SkywareNotifications;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
public final class SkywareClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    @Override public void onInitializeClient() {
        SkywareNotifications.initialize();
        SkywareNotifications.show("Skyware loaded.");
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.skyware.open_gui", InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, "category.skyware.general"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) client.setScreen(new SkywareClickGui());
        });
    }
}
FILE
FILE
cat > src/main/java/dev/skyware/gui/SkywareNotifications.java <<'FILE'
package dev.skyware.gui;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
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
    private static final long DURATION_MS=2000L,ENTER_MS=230L,EXIT_MS=260L;
    private static final int BACKGROUND=0xF20B111D,BORDER=0xFF56D9F5,TEXT=0xFFE8F0FA,MUTED=0xFF71849B;
    private static final List<Notification> ACTIVE=new ArrayList<>();
    private SkywareNotifications(){}
    public static void initialize(){HudRenderCallback.EVENT.register((context,tickCounter)->render(context));}
    public static void show(String message){ACTIVE.add(new Notification(message));while(ACTIVE.size()>4)ACTIVE.remove(0);}
    private static float easeOut(float v){float t=Math.max(0F,Math.min(1F,v));return 1F-(float)Math.pow(1F-t,3);}
    private static float easeIn(float v){float t=Math.max(0F,Math.min(1F,v));return t*t*t;}
    private static Text mono(String s){return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft","uniform")));}
    private static void render(DrawContext c){
        MinecraftClient client=MinecraftClient.getInstance();TextRenderer renderer=client.textRenderer;long now=System.currentTimeMillis();
        Iterator<Notification> it=ACTIVE.iterator();
        while(it.hasNext()){Notification n=it.next();if(n.firstRenderedAt>=0&&now-n.firstRenderedAt>=DURATION_MS+EXIT_MS)it.remove();}
        int sw=c.getScaledWindowWidth(),sh=c.getScaledWindowHeight(),y=sh-12;
        for(Notification n:ACTIVE){
            if(n.firstRenderedAt<0)n.firstRenderedAt=now;long elapsed=now-n.firstRenderedAt;
            int w=Math.max(132,Math.min(218,renderer.getWidth(n.message)+38)),h=31;y-=h;int target=sw-w-12;
            float enter=easeOut(elapsed/(float)ENTER_MS),exit=elapsed<=DURATION_MS?0F:easeIn((elapsed-DURATION_MS)/(float)EXIT_MS);
            int x=target+(int)(24F*(1F-enter)+(w+30F)*exit);
            c.fill(x,y,x+w,y+h,BACKGROUND);c.fill(x,y,x+2,y+h,BORDER);c.fill(x+2,y,x+w,y+1,0xFF26374A);
            c.drawText(renderer,mono("SKYWARE"),x+8,y+5,BORDER,false);
            String visibleMessage=renderer.trimToWidth(n.message,w-16);
            c.drawText(renderer,visibleMessage,x+8,y+17,TEXT,false);
            int pw=Math.max(0,(int)((w-4)*(1.0-Math.min(1.0,elapsed/(double)DURATION_MS))));
            c.fill(x+2,y+h-2,x+2+pw,y+h-1,MUTED);y-=7;
        }
    }
    private static final class Notification{
        private final String message;private long firstRenderedAt=-1L;
        private Notification(String message){this.message=message;}
    }
}
FILE
cat > README.md <<'FILE'
# Skyware
A dark navy and cyan Minecraft Java client interface prototype built with Fabric.
Target: Minecraft 1.21.4, Fabric Loader 0.16.10, Java 21.
GitHub Actions builds the remapped client JAR as Skyware.jar. Put it in the mods folder alongside Fabric API.
Right Shift opens the ClickGUI; Escape closes it. Module switches save their state in config/skyware.properties; entries are client-display placeholders.
The root skyware.sh script recreates the Gradle project, Fabric metadata, entry point, ClickGUI, notifications, and README.
It preserves .github/workflows, .git, and itself. Run from the repository root with bash skyware.sh.
FILE
echo "Skyware project files generated."
