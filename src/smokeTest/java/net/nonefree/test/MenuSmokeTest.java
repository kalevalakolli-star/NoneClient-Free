package net.nonefree.test;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.nonefree.*;
public class MenuSmokeTest implements ClientModInitializer {
    int frames;
    public void onInitializeClient(){
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.getOverlay()!=null)return;
            if(frames==0 && c.currentScreen==null)return;
            if(++frames==5)c.setScreen(new ClickGUI());
            if(frames==10||frames==27){
                var s=c.currentScreen;
                float scale=Math.min(s.width/757f,s.height/414f)*.72f;
                double x=frames==10?80:365,y=frames==10?149:156;
                s.mouseClicked(new net.minecraft.client.gui.Click(s.width*.5+(x-378.5)*scale,s.height*.5+(y-207)*scale,new net.minecraft.client.input.MouseInput(frames==10?1:0,0)),false);
            }
            if(frames==23)c.currentScreen.mouseScrolled(100,100,0,-1);
            if(frames==30&&NoneFree.sky!=3)throw new AssertionError("Sky selection");
            if(frames==18)ScreenshotRecorder.saveScreenshot(c.runDirectory,"settings.png",c.getFramebuffer(),1,t->{});
            if(frames==32)NoneFree.sky=0;
            if(frames==45){
                if(!(c.currentScreen instanceof ClickGUI)||NoneFree.F.values().length!=28)throw new AssertionError();
                System.out.println("NONEFREE_OK");
                c.scheduleStop();
            }
        });
    }
}
