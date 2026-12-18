package net.nonefree;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.DrawContext;


import net.nonefree.visual.SkyRenderer;
import net.nonefree.gui.SmoothRenderer;
import net.minecraft.particle.ParticleTypes;
import static net.nonefree.NoneFree.F.*;
import static org.lwjgl.glfw.GLFW.*;

public final class NoneFree implements ClientModInitializer {
    public enum F {
        SKY_SHADERS("Sky shaders"), NO_STARS("Hide shader stars"), HIDE_CLOUDS("Hide clouds"),
        HIDE_SUN("Hide sun and moon"), AMBIENCE("Sunset"), CLEAR_WEATHER("Clear weather"),
        FULLBRIGHT("Fullbright"), GLINT("Hide enchant glint"), BLOCK_DUST("Hide block dust"),
        SPLASH("Hide rain splashes"), EXPLOSIONS("Hide explosion FX"), DAMAGE_PARTICLES("Hide damage particles"),
        NO_FOV("Steady FOV"), ZOOM("Zoom   /   hold C"), ASPECT("Ultrawide"), NO_BOB("No bob"),
        NO_HURT_CAM("Stable hurt camera"), HIDE_HAND("Hide hands"),
        POSITION("Coordinates"), FPS("Framerate"), HEALTH("Health"),
        TRAIL("Stardust trail"), LAND("Landing ring"), JUMP("Jump sparks"), DRIFT("Cherry drift"),
        RETICLE("Reticle ring"), VIGNETTE("Film edges"), LOW("Low health pulse");
        final String label;
        boolean active,held,hold;
        int bind,mode;
        public int value(){return Settings.value(this);}
        
        F(String name){label=name;}
        public boolean on(){return active||(hold&&held);}
    }
    static final Path file=FabricLoader.getInstance().getConfigDir().resolve("nonefree.properties");
    public static int sky;
    public static boolean zoom;
    private boolean down,ground;
    private int lastId=-1;
    private double fall;


    static void save(){
        Properties p=new Properties();
        for(F f:F.values())p.setProperty(f.name(),String.valueOf(f.active));
        Settings.store(p);
        ClickDeck.store(p);
        p.setProperty("sky",String.valueOf(sky));
        try(var stream=Files.newOutputStream(file)){p.store(stream,"NoneClient Free");}
        catch(IOException e){System.err.println("Cannot save NoneFree settings: "+e);}
    }

    public void onInitializeClient(){

        net.nonefree.gui.SmoothRenderer.initialize();
        SkyRenderer.initialize();
        Properties p=new Properties();
        if(Files.exists(file))try(var in=Files.newInputStream(file)){p.load(in);}
        catch(IOException|IllegalArgumentException ignored){}
        Settings.load(p);
        ClickDeck.load(p);
        for(F f:F.values())f.active=Boolean.parseBoolean(p.getProperty(f.name(),String.valueOf(f==SKY_SHADERS)));
        try{sky=Math.clamp(Integer.parseInt(p.getProperty("sky","0")),0,Skies.names.length-1);}
        catch(NumberFormatException ignored){}
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((ctx,t)->hud(ctx));
    }

    private void tick(MinecraftClient c){
        boolean key=InputUtil.isKeyPressed(c.getWindow(),GLFW_KEY_RIGHT_SHIFT);
        if(key&&!down&&c.currentScreen==null&&c.player!=null)c.setScreen(new ClickGUI());
        down=key;
        zoom=c.currentScreen==null&&InputUtil.isKeyPressed(c.getWindow(),GLFW_KEY_C);
        var p=c.player;
        if(p==null||c.world==null){lastId=-1;return;}
        if(c.isPaused())return;
        for(F f:F.values())if(f.bind>0){
            boolean pressed=InputUtil.isKeyPressed(c.getWindow(),f.bind);
            if(!f.hold&&pressed&&!f.held&&c.currentScreen==null){f.active=!f.active;save();}
            f.held=pressed&&(!f.hold||c.currentScreen==null);
        }
        if(lastId!=p.getId()){lastId=p.getId();ground=p.isOnGround();fall=0;}
        var v=p.getVelocity();
        double x=p.getX(), y=p.getY(), z=p.getZ();
        if(TRAIL.on()&&v.horizontalLength()>.07&&p.age%TRAIL.value()==0)
            c.world.addParticleClient(ParticleTypes.END_ROD,x-v.x*2,y+.09,z-v.z*2,0,.012,0);
        if(DRIFT.on()&&p.age%DRIFT.value()==0)
            c.world.addParticleClient(ParticleTypes.CHERRY_LEAVES,x+Math.random()*10-5,y+4,z+Math.random()*10-5,0,0,0);
        boolean land=LAND.on()&&p.isOnGround()&&!ground&&fall>.22;
        boolean jump=JUMP.on()&&ground&&!p.isOnGround()&&v.y>.15;
        if(land||jump){
            int count=land?LAND.value():JUMP.value();
            for(int i=0;i<count;i++){
                double a=Math.PI*2*i/count,dx=Math.cos(a),dz=Math.sin(a);
                c.world.addParticleClient(land?ParticleTypes.CLOUD:ParticleTypes.FIREWORK,
                    x+.38*dx,y+.055,z+.38*dz,dx*.1,land?.01:.13,dz*.1);
            }
        }
        ground=p.isOnGround();
        fall=ground?0:Math.max(fall,-v.y);
    }

    private void hud(DrawContext d){
        var c=MinecraftClient.getInstance();
        var p=c.player;
        if(p==null||c.options.hudHidden||c.currentScreen instanceof ClickGUI)return;
        int w=d.getScaledWindowWidth(),h=d.getScaledWindowHeight();
        if(VIGNETTE.on()){
            d.fillGradient(0,0,w,h/VIGNETTE.value(),0x88040712,0x00040712);
            d.fillGradient(0,h-h/VIGNETTE.value(),w,h,0x00040712,0x88040712);
        }
        if(LOW.on()&&p.getHealth()<p.getMaxHealth()*LOW.value()/100f)
            d.fillGradient(0,h*2/3,w,h,0x00d52438,((int)(76+40*Math.sin(p.age*.36))<<24)|0xd52438);
        if(RETICLE.on()&&c.options.getPerspective().isFirstPerson())
            SmoothRenderer.draw(d,SmoothRenderer.SHAPE,w/2-RETICLE.value(),h/2-RETICLE.value(),2*RETICLE.value(),2*RETICLE.value(),9,1,0,0xccffffff);
        int y=5;
        if(FPS.on()){d.drawTextWithShadow(c.textRenderer,c.getCurrentFps()+" fps",5,y,Settings.ink(FPS));y+=11;}
        if(POSITION.on()){d.drawTextWithShadow(c.textRenderer,p.getBlockPos().toShortString(),5,y,Settings.ink(POSITION));y+=11;}
        if(HEALTH.on())d.drawTextWithShadow(c.textRenderer,"%.1f HP".formatted(p.getHealth()),5,y,Settings.ink(HEALTH));
    }
}
