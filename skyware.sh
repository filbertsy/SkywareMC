#!/usr/bin/env bash
set -euo pipefail
ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$ROOT"
if [[ ! -d .git || ! -d .github/workflows || ! -f skyware.sh ]]; then
  echo "Run skyware.sh from the SkywareMC repository root."
  exit 1
fi
find . -mindepth 1 -maxdepth 1 ! -name .git ! -name .github ! -name skyware.sh -exec rm -rf -- {} +
mkdir -p src/main/java/dev/skyware/gui src/main/java/dev/skyware/modules src/main/resources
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
import dev.skyware.modules.Triggerbot;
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
        Triggerbot.initialize();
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
cat > src/main/java/dev/skyware/modules/Triggerbot.java <<'FILE'
package dev.skyware.modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
public final class Triggerbot {
    public static boolean enabled = false;
    public static float cps = 10.0f;
    public static float delay = 50.0f;
    private static long lastAttack = 0;
    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!enabled || client.player == null || client.world == null || client.crosshairTarget == null) return;
            if (!(client.crosshairTarget instanceof EntityHitResult eht)) return;
            Entity target = eht.getEntity();
            if (!(target instanceof LivingEntity) || !target.isAlive()) return;
            if (client.player.squaredDistanceTo(target) > 36.0) return;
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
FILE
cat > src/main/java/dev/skyware/gui/SkywareClickGui.java <<'FILE'
package dev.skyware.gui;
import dev.skyware.modules.Triggerbot;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class SkywareClickGui extends Screen {
    private static final int BACKDROP=0xFF050A12,WINDOW=0xFF0B111D,SIDEBAR=0xFF090F19;
    private static final int SURFACE=0xFF111B2A,SURFACE_HOVER=0xFF17263A,BORDER=0xFF202E40;
    private static final int CYAN=0xFF56D9F5,WHITE=0xFFE8F0FA,MUTED=0xFF7F91A8;
    private static final long OPEN_MS=240L,CLOSE_MS=190L;
    private final List<String> categories=List.of("Combat","Movement","Player","Visuals","World");
    private final Map<String,List<String>> modules=new LinkedHashMap<>();
    private final Map<String,Boolean> enabled=new LinkedHashMap<>();
    private String selectedCategory="Combat";
    private long openedAt=System.currentTimeMillis(),categoryChangedAt=openedAt,closingAt=-1L;
    public SkywareClickGui(){
        super(Text.literal("Skyware"));
        modules.put("Combat",List.of("Triggerbot","Targeting Demo","Aim Lab Overlay","Click Test"));
        modules.put("Movement",List.of("Movement HUD","Sprint Status"));
        modules.put("Player",List.of("Coordinates","Session Info"));
        modules.put("Visuals",List.of("Crosshair","Keystrokes","FPS Display"));
        modules.put("World",List.of("World Information","Time Display"));
        modules.values().forEach(items->items.forEach(name->enabled.put(name,false)));
    }
    private static float easeOut(float v){float t=Math.max(0F,Math.min(1F,v));return 1F-(float)Math.pow(1F-t,3);}
    private static Text mono(String s){return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft","uniform")));}
    private void drawButton(DrawContext c,int x,int y,int w,int h,String text,int mx,int my){
        boolean hover=mx>=x&&mx<=x+w&&my>=y&&my<=y+h;
        c.fill(x,y,x+w,y+h,hover?SURFACE_HOVER:BORDER);
        c.drawText(textRenderer,text,x+w/2-textRenderer.getWidth(text)/2,y+h/2-4,WHITE,false);
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        super.render(c,mx,my,delta);
        long now=System.currentTimeMillis();
        float op=easeOut((now-openedAt)/(float)OPEN_MS),cp=closingAt<0?0F:Math.min(1F,(now-closingAt)/(float)CLOSE_MS);
        float visibility=closingAt<0?op:1F-easeOut(cp);
        int cx=width/2,cy=height/2,pw=Math.min(472,width-32),ph=Math.min(292,height-32);
        int l=cx-pw/2,t=cy-ph/2,r=l+pw,b=t+ph;
        float scale=.965F+.035F*visibility;
        c.getMatrices().push();c.getMatrices().translate(cx,cy,0);c.getMatrices().scale(scale,scale,1);c.getMatrices().translate(-cx,-cy,0);
        c.fill(l,t,r,b,WINDOW);c.fill(l,t,r,t+1,BORDER);c.fill(l,t,l+1,b,BORDER);c.fill(r-1,t,r,b,BORDER);c.fill(l,b-1,r,b,BORDER);
        int sw=116;c.fill(l+1,t+1,l+sw,b-1,SIDEBAR);c.fill(l+sw,t+1,l+sw+1,b-1,BORDER);
        c.fill(l+13,t+15,l+16,t+34,CYAN);c.drawText(textRenderer,"skyware",l+23,t+14,WHITE,false);
        c.drawText(textRenderer,mono("CLIENT  /  0.1.0"),l+23,t+28,MUTED,false);c.fill(l+12,t+48,l+sw-12,t+49,BORDER);
        int ny=t+62;
        for(String cat:categories){
            boolean sel=cat.equals(selectedCategory),hover=mx>=l+10&&mx<=l+sw-10&&my>=ny-4&&my<=ny+20;
            if(sel){c.fill(l+10,ny-4,l+sw-10,ny+20,SURFACE_HOVER);c.fill(l+10,ny-4,l+12,ny+20,CYAN);}
            else if(hover)c.fill(l+10,ny-4,l+sw-10,ny+20,SURFACE);
            c.drawText(textRenderer,cat,l+20,ny+3,sel?CYAN:(hover?WHITE:MUTED),false);ny+=29;
        }
        c.fill(l+12,b-34,l+sw-12,b-33,BORDER);c.drawText(textRenderer,mono("RIGHT SHIFT"),l+15,b-24,MUTED,false);c.drawText(textRenderer,mono("TOGGLE UI"),l+15,b-13,MUTED,false);
        int x=l+sw+19;c.drawText(textRenderer,selectedCategory.toUpperCase(),x,t+16,CYAN,false);
        c.drawText(textRenderer,mono("MODULES  /  "+modules.get(selectedCategory).size()),x,t+30,MUTED,false);c.fill(x,t+44,r-15,t+45,BORDER);
        float progress=easeOut((now-categoryChangedAt)/170F);int slide=(int)((1F-progress)*9F),y=t+57+slide;
        for(String module:modules.get(selectedCategory)){
            boolean active=enabled.getOrDefault(module,false);
            int moduleHeight=module.equals("Triggerbot")?70:39;
            int rr=r-15;
            boolean hover=mx>=x&&mx<=rr&&my>=y&&my<=y+moduleHeight;
            c.fill(x,y,rr,y+moduleHeight,hover?SURFACE_HOVER:SURFACE);c.fill(x,y,x+1,y+moduleHeight,active?CYAN:BORDER);
            c.drawText(textRenderer,module,x+10,y+7,WHITE,false);
            if(module.equals("Triggerbot")){
                c.drawText(textRenderer,mono("CPS: "+(int)Triggerbot.cps),x+10,y+25,MUTED,false);
                int btnW=20,btnH=12,bx1=x+80,bx2=x+105,by1=y+22;
                drawButton(c,bx1,by1,btnW,btnH,"-",mx,my);
                drawButton(c,bx2,by1,btnW,btnH,"+",mx,my);
                c.drawText(textRenderer,mono("DLY: "+(int)Triggerbot.delay+"ms"),x+10,y+45,MUTED,false);
                int by2=y+42;
                drawButton(c,bx1,by2,btnW,btnH,"-",mx,my);
                drawButton(c,bx2,by2,btnW,btnH,"+",mx,my);
            } else {
                c.drawText(textRenderer,mono("VISUAL MODULE"),x+10,y+22,MUTED,false);
            }
            int tx=rr-37,ty=y+12;c.fill(tx,ty,tx+25,ty+13,active?0xFF16485A:0xFF263345);
            int kx=active?tx+14:tx+2;c.fill(kx,ty+2,kx+9,ty+11,active?CYAN:0xFF8796A8);y+=moduleHeight+8;
        }
        c.drawText(textRenderer,mono("SKYWARE  /  LOCAL UI PREVIEW"),x,b-17,MUTED,false);c.getMatrices().pop();
        if(closingAt>=0&&now-closingAt>=CLOSE_MS){MinecraftClient.getInstance().setScreen(null);return;}
    }
    @Override public void renderBackground(DrawContext context,int mouseX,int mouseY,float delta){
        context.fill(0,0,width,height,BACKDROP);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0||closingAt>=0)return super.mouseClicked(mx,my,button);
        int pw=Math.min(472,width-32),ph=Math.min(292,height-32),l=width/2-pw/2,t=height/2-ph/2,sw=116,ny=t+62;
        for(String cat:categories){if(mx>=l+10&&mx<=l+sw-10&&my>=ny-4&&my<=ny+20){selectedCategory=cat;categoryChangedAt=System.currentTimeMillis();return true;}ny+=29;}
        float progress=easeOut((System.currentTimeMillis()-categoryChangedAt)/170F);
        int slide=(int)((1F-progress)*9F);
        int x=l+sw+19,y=t+57+slide;
        for(String module:modules.get(selectedCategory)){
            int moduleHeight=module.equals("Triggerbot")?70:39;
            if(mx>=x&&mx<=l+pw-15&&my>=y&&my<=y+moduleHeight){
                int btnW=20,btnH=12,bx1=x+80,bx2=x+105,by1=y+22,by2=y+42;
                if(module.equals("Triggerbot")){
                    if(mx>=bx1&&mx<=bx1+btnW&&my>=by1&&my<=by1+btnH){Triggerbot.cps=Math.max(1.0f,Triggerbot.cps-1.0f);return true;}
                    if(mx>=bx2&&mx<=bx2+btnW&&my>=by1&&my<=by1+btnH){Triggerbot.cps=Math.min(20.0f,Triggerbot.cps+1.0f);return true;}
                    if(mx>=bx1&&mx<=bx1+btnW&&my>=by2&&my<=by2+btnH){Triggerbot.delay=Triggerbot.delay<=10.0f?0.1f:Triggerbot.delay-10.0f;return true;}
                    if(mx>=bx2&&mx<=bx2+btnW&&my>=by2&&my<=by2+btnH){Triggerbot.delay=Math.min(2000.0f,Triggerbot.delay+10.0f);return true;}
                }
                boolean was=enabled.getOrDefault(module,false);
                enabled.put(module,!was);
                if(module.equals("Triggerbot"))Triggerbot.enabled=!was;
                SkywareNotifications.show(module+(was?" disabled":" enabled"));
                return true;
            }
            y+=moduleHeight+8;
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ESCAPE||key==GLFW.GLFW_KEY_RIGHT_SHIFT){if(closingAt<0)closingAt=System.currentTimeMillis();return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override protected void applyBlur(){}
    @Override public boolean shouldPause(){return false;}
}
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
Right Shift opens the ClickGUI; Escape closes it. Module cards currently demonstrate UI state only.
The root skyware.sh script recreates the Gradle project, Fabric metadata, entry point, ClickGUI, notifications, and README.
It preserves .github/workflows, .git, and itself. Run from the repository root with bash skyware.sh.
FILE
echo "Skyware project files generated."
