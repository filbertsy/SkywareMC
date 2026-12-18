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
