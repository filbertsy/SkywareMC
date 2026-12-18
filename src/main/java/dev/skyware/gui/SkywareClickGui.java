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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
public final class SkywareClickGui extends Screen {
    private static final int BACKDROP=0xFF050A12,WINDOW=0xFF0B111D,SIDEBAR=0xFF090F19;
    private static final int SURFACE=0xFF111B2A,SURFACE_HOVER=0xFF17263A,BORDER=0xFF202E40;
    private static final int CYAN=0xFF56D9F5,WHITE=0xFFE8F0FA,MUTED=0xFF7F91A8;
    private static final long OPEN_MS=240L,CLOSE_MS=190L;
    private final List<String> categories=List.of("Combat","Movement","Player","Visuals","World");
    private final Map<String,List<String>> modules=new LinkedHashMap<>();
    private final Map<String,Boolean> enabled=new LinkedHashMap<>();
    private String selectedCategory="Combat";
    private final long openedAt=System.currentTimeMillis();
    private long closingAt=-1L;
    public SkywareClickGui(){
        super(Text.literal("Skyware"));
        modules.put("Combat",List.of("Aimbot","Triggerbot"));
        modules.put("Movement",List.of("Movement HUD","Sprint Status"));
        modules.put("Player",List.of("Coordinates","Session Info"));
        modules.put("Visuals",List.of("Crosshair","Keystrokes","FPS Display"));
        modules.put("World",List.of("World Information","Time Display"));
        modules.values().forEach(items->items.forEach(name->enabled.put(name,false)));
        loadStates();
    }
    private static float easeOut(float v){float t=Math.max(0F,Math.min(1F,v));return 1F-(float)Math.pow(1F-t,3);}
    private static Text mono(String s){return Text.literal(s).setStyle(Style.EMPTY.withFont(Identifier.of("minecraft","uniform")));}
    private float currentScale(long now){
        float open=easeOut((now-openedAt)/(float)OPEN_MS);
        float visibility=closingAt<0?open:1F-easeOut((now-closingAt)/(float)CLOSE_MS);
        return .965F+.035F*visibility;
    }
    private double[] logicalMouse(double mx,double my){
        float scale=currentScale(System.currentTimeMillis());double cx=width/2.0,cy=height/2.0;
        return new double[]{(mx-cx)/scale+cx,(my-cy)/scale+cy};
    }
    private Path statePath(){return MinecraftClient.getInstance().runDirectory.toPath().resolve("config").resolve("skyware.properties");}
    private void loadStates(){
        Path path=statePath();if(!Files.isRegularFile(path))return;Properties p=new Properties();
        try(var in=Files.newInputStream(path)){p.load(in);for(String name:enabled.keySet())enabled.put(name,Boolean.parseBoolean(p.getProperty(name,"false")));
            Triggerbot.enabled=enabled.getOrDefault("Triggerbot",false);
            Triggerbot.cps=Float.parseFloat(p.getProperty("Triggerbot.cps","10.0"));
            Triggerbot.delay=Float.parseFloat(p.getProperty("Triggerbot.delay","50.0"));
            Triggerbot.targetPlayers=Boolean.parseBoolean(p.getProperty("Triggerbot.targetPlayers","true"));
            Triggerbot.targetMobs=Boolean.parseBoolean(p.getProperty("Triggerbot.targetMobs","true"));
            Triggerbot.targetEntities=Boolean.parseBoolean(p.getProperty("Triggerbot.targetEntities","false"));
            Aimbot.enabled=enabled.getOrDefault("Aimbot",false);
            Aimbot.smoothness=Float.parseFloat(p.getProperty("Aimbot.smoothness","50.0"));
            Aimbot.fov=Float.parseFloat(p.getProperty("Aimbot.fov","90.0"));
            Aimbot.targetPlayers=Boolean.parseBoolean(p.getProperty("Aimbot.targetPlayers","true"));
            Aimbot.targetMobs=Boolean.parseBoolean(p.getProperty("Aimbot.targetMobs","true"));
            Aimbot.targetEntities=Boolean.parseBoolean(p.getProperty("Aimbot.targetEntities","false"));
        }catch(IOException e){System.err.println("[Skyware] Could not load settings: "+e.getMessage());}
    }
    private void saveStates(){
        Path path=statePath();Properties p=new Properties();enabled.forEach((name,value)->p.setProperty(name,Boolean.toString(value)));
        p.setProperty("Triggerbot.cps",Float.toString(Triggerbot.cps));
        p.setProperty("Triggerbot.delay",Float.toString(Triggerbot.delay));
        p.setProperty("Triggerbot.targetPlayers",Boolean.toString(Triggerbot.targetPlayers));
        p.setProperty("Triggerbot.targetMobs",Boolean.toString(Triggerbot.targetMobs));
        p.setProperty("Triggerbot.targetEntities",Boolean.toString(Triggerbot.targetEntities));
        p.setProperty("Aimbot.smoothness",Float.toString(Aimbot.smoothness));
        p.setProperty("Aimbot.fov",Float.toString(Aimbot.fov));
        p.setProperty("Aimbot.targetPlayers",Boolean.toString(Aimbot.targetPlayers));
        p.setProperty("Aimbot.targetMobs",Boolean.toString(Aimbot.targetMobs));
        p.setProperty("Aimbot.targetEntities",Boolean.toString(Aimbot.targetEntities));
        try{Files.createDirectories(path.getParent());try(var out=Files.newOutputStream(path)){p.store(out,"Skyware module states");}}
        catch(IOException e){System.err.println("[Skyware] Could not save settings: "+e.getMessage());}
    }
    private void drawButton(DrawContext c,int x,int y,int w,int h,String text,int mx,int my){
        boolean hover=mx>=x&&mx<=x+w&&my>=y&&my<=y+h;
        c.fill(x,y,x+w,y+h,hover?SURFACE_HOVER:BORDER);
        c.drawText(textRenderer,text,x+w/2-textRenderer.getWidth(text)/2,y+h/2-4,WHITE,false);
    }
    private void drawToggle(DrawContext c,int x,int y,int w,int h,String text,boolean active,int mx,int my){
        boolean hover=mx>=x&&mx<=x+w&&my>=y&&my<=y+h;
        int bg=active?0xFF16485A:(hover?SURFACE_HOVER:BORDER);int fg=active?CYAN:WHITE;
        c.fill(x,y,x+w,y+h,bg);
        c.drawText(textRenderer,text,x+w/2-textRenderer.getWidth(text)/2,y+h/2-4,fg,false);
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        super.render(c,mx,my,delta);long now=System.currentTimeMillis();
        double[] m=logicalMouse(mx,my);int ux=(int)m[0],uy=(int)m[1];float scale=currentScale(now);
        int cx=width/2,cy=height/2,pw=Math.min(472,width-32),ph=Math.min(292,height-32),l=cx-pw/2,t=cy-ph/2,r=l+pw,b=t+ph;
        c.getMatrices().push();c.getMatrices().translate(cx,cy,0);c.getMatrices().scale(scale,scale,1);c.getMatrices().translate(-cx,-cy,0);
        c.fill(l,t,r,b,WINDOW);c.fill(l,t,r,t+1,BORDER);c.fill(l,t,l+1,b,BORDER);c.fill(r-1,t,r,b,BORDER);c.fill(l,b-1,r,b,BORDER);
        int sw=116;c.fill(l+1,t+1,l+sw,b-1,SIDEBAR);c.fill(l+sw,t+1,l+sw+1,b-1,BORDER);
        c.fill(l+13,t+15,l+16,t+34,CYAN);c.drawText(textRenderer,"skyware",l+23,t+14,WHITE,false);
        c.drawText(textRenderer,mono("CLIENT  /  0.1.0"),l+23,t+28,MUTED,false);c.fill(l+12,t+48,l+sw-12,t+49,BORDER);
        int ny=t+62;
        for(String cat:categories){boolean sel=cat.equals(selectedCategory),hover=ux>=l+10&&ux<=l+sw-10&&uy>=ny-4&&uy<=ny+20;
            if(sel){c.fill(l+10,ny-4,l+sw-10,ny+20,SURFACE_HOVER);c.fill(l+10,ny-4,l+12,ny+20,CYAN);}
            else if(hover)c.fill(l+10,ny-4,l+sw-10,ny+20,SURFACE);
            c.drawText(textRenderer,cat,l+20,ny+3,sel?CYAN:(hover?WHITE:MUTED),false);ny+=29;}
        c.fill(l+12,b-34,l+sw-12,b-33,BORDER);c.drawText(textRenderer,mono("RIGHT SHIFT"),l+15,b-24,MUTED,false);c.drawText(textRenderer,mono("TOGGLE UI"),l+15,b-13,MUTED,false);
        int x=l+sw+19;c.drawText(textRenderer,selectedCategory.toUpperCase(),x,t+16,CYAN,false);
        c.drawText(textRenderer,mono("MODULES  /  "+modules.get(selectedCategory).size()),x,t+30,MUTED,false);c.fill(x,t+44,r-15,t+45,BORDER);
        int y=t+57;
        for(String module:modules.get(selectedCategory)){boolean active=enabled.getOrDefault(module,false);int rr=r-15,h=(module.equals("Triggerbot")||module.equals("Aimbot"))?90:39;
            boolean hover=ux>=x&&ux<=rr&&uy>=y&&uy<=y+h;c.fill(x,y,rr,y+h,hover?SURFACE_HOVER:SURFACE);c.fill(x,y,x+1,y+h,active?CYAN:BORDER);
            c.drawText(textRenderer,module,x+10,y+7,WHITE,false);
            if(module.equals("Triggerbot")){
                c.drawText(textRenderer,mono("CPS: "+(int)Triggerbot.cps),x+10,y+25,MUTED,false);
                drawButton(c,x+80,y+22,20,12,"-",ux,uy);drawButton(c,x+105,y+22,20,12,"+",ux,uy);
                c.drawText(textRenderer,mono("DLY: "+(int)Triggerbot.delay+"ms"),x+10,y+45,MUTED,false);
                drawButton(c,x+80,y+42,20,12,"-",ux,uy);drawButton(c,x+105,y+42,20,12,"+",ux,uy);
                drawToggle(c,x+10,y+65,45,12,"Players",Triggerbot.targetPlayers,ux,uy);
                drawToggle(c,x+60,y+65,40,12,"Mobs",Triggerbot.targetMobs,ux,uy);
                drawToggle(c,x+105,y+65,55,12,"Entities",Triggerbot.targetEntities,ux,uy);
            } else if(module.equals("Aimbot")){
                c.drawText(textRenderer,mono("SMTH: "+(int)Aimbot.smoothness+"%"),x+10,y+25,MUTED,false);
                drawButton(c,x+80,y+22,20,12,"-",ux,uy);drawButton(c,x+105,y+22,20,12,"+",ux,uy);
                c.drawText(textRenderer,mono("FOV: "+(int)Aimbot.fov),x+10,y+45,MUTED,false);
                drawButton(c,x+80,y+42,20,12,"-",ux,uy);drawButton(c,x+105,y+42,20,12,"+",ux,uy);
                drawToggle(c,x+10,y+65,45,12,"Players",Aimbot.targetPlayers,ux,uy);
                drawToggle(c,x+60,y+65,40,12,"Mobs",Aimbot.targetMobs,ux,uy);
                drawToggle(c,x+105,y+65,55,12,"Entities",Aimbot.targetEntities,ux,uy);
            } else {
                c.drawText(textRenderer,mono("CLIENT DISPLAY"),x+10,y+22,MUTED,false);
            }
            int tx=rr-37,ty=y+12;c.fill(tx,ty,tx+25,ty+13,active?0xFF16485A:0xFF263345);int kx=active?tx+14:tx+2;
            c.fill(kx,ty+2,kx+9,ty+11,active?CYAN:0xFF8796A8);y+=h+8;}
        c.drawText(textRenderer,mono("SKYWARE  /  MODULE SETTINGS"),x,b-17,MUTED,false);c.getMatrices().pop();
        if(closingAt>=0&&now-closingAt>=CLOSE_MS){MinecraftClient.getInstance().setScreen(null);return;}
    }
    @Override public void renderBackground(DrawContext c,int mx,int my,float delta){c.fill(0,0,width,height,BACKDROP);}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0||closingAt>=0)return super.mouseClicked(mx,my,button);double[] m=logicalMouse(mx,my);double ux=m[0],uy=m[1];
        int pw=Math.min(472,width-32),l=width/2-pw/2,t=height/2-Math.min(292,height-32)/2,sw=116,ny=t+62;
        for(String cat:categories){if(ux>=l+10&&ux<=l+sw-10&&uy>=ny-4&&uy<=ny+20){selectedCategory=cat;return true;}ny+=29;}
        int x=l+sw+19,y=t+57,rr=l+pw-15;
        for(String module:modules.get(selectedCategory)){int h=(module.equals("Triggerbot")||module.equals("Aimbot"))?90:39;
            if(ux>=x&&ux<=rr&&uy>=y&&uy<=y+h){
                boolean handledSetting=false;
                if(module.equals("Triggerbot")){
                    if(ux>=x+80&&ux<=x+100&&uy>=y+22&&uy<=y+34){Triggerbot.cps=Math.max(1.0f,Triggerbot.cps-1.0f);handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+125&&uy>=y+22&&uy<=y+34){Triggerbot.cps=Math.min(20.0f,Triggerbot.cps+1.0f);handledSetting=true;}
                    else if(ux>=x+80&&ux<=x+100&&uy>=y+42&&uy<=y+54){Triggerbot.delay=Math.max(0.0f,Triggerbot.delay-10.0f);handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+125&&uy>=y+42&&uy<=y+54){Triggerbot.delay=Math.min(2000.0f,Triggerbot.delay+10.0f);handledSetting=true;}
                    else if(ux>=x+10&&ux<=x+55&&uy>=y+65&&uy<=y+77){Triggerbot.targetPlayers=!Triggerbot.targetPlayers;handledSetting=true;}
                    else if(ux>=x+60&&ux<=x+100&&uy>=y+65&&uy<=y+77){Triggerbot.targetMobs=!Triggerbot.targetMobs;handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+160&&uy>=y+65&&uy<=y+77){Triggerbot.targetEntities=!Triggerbot.targetEntities;handledSetting=true;}
                } else if(module.equals("Aimbot")){
                    if(ux>=x+80&&ux<=x+100&&uy>=y+22&&uy<=y+34){Aimbot.smoothness=Math.max(1.0f,Aimbot.smoothness-5.0f);handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+125&&uy>=y+22&&uy<=y+34){Aimbot.smoothness=Math.min(100.0f,Aimbot.smoothness+5.0f);handledSetting=true;}
                    else if(ux>=x+80&&ux<=x+100&&uy>=y+42&&uy<=y+54){Aimbot.fov=Math.max(10.0f,Aimbot.fov-5.0f);handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+125&&uy>=y+42&&uy<=y+54){Aimbot.fov=Math.min(180.0f,Aimbot.fov+5.0f);handledSetting=true;}
                    else if(ux>=x+10&&ux<=x+55&&uy>=y+65&&uy<=y+77){Aimbot.targetPlayers=!Aimbot.targetPlayers;handledSetting=true;}
                    else if(ux>=x+60&&ux<=x+100&&uy>=y+65&&uy<=y+77){Aimbot.targetMobs=!Aimbot.targetMobs;handledSetting=true;}
                    else if(ux>=x+105&&ux<=x+160&&uy>=y+65&&uy<=y+77){Aimbot.targetEntities=!Aimbot.targetEntities;handledSetting=true;}
                }
                if(handledSetting){saveStates();return true;}
                boolean was=enabled.getOrDefault(module,false);enabled.put(module,!was);
                if(module.equals("Triggerbot"))Triggerbot.enabled=!was;
                if(module.equals("Aimbot"))Aimbot.enabled=!was;
                saveStates();SkywareNotifications.show(module+(!was?" enabled":" disabled"));return true;
            }y+=h+8;}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ESCAPE||key==GLFW.GLFW_KEY_RIGHT_SHIFT){if(closingAt<0)closingAt=System.currentTimeMillis();return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override protected void applyBlur(){}
    @Override public boolean shouldPause(){return false;}
}
