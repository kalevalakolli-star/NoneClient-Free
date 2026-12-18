package net.nonefree;

import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.nonefree.gui.*;
import static net.nonefree.gui.UiRenderer.*;
import static net.nonefree.gui.UiFont.draw;
import net.nonefree.NoneFree.F;
import static net.nonefree.NoneFree.F.*;
import static org.lwjgl.glfw.GLFW.*;

public final class Settings {
    private record Choice(String label,int[] values,String[] names){}
    private static final Map<F,Choice> choices=new EnumMap<>(F.class);
    static void option(F f,String title,int a,int b,int c,String names){
        choices.put(f,new Choice(title,new int[]{a,b,c},names.split("/")));
    }
    static {
        option(SKY_SHADERS,"Speed",100,50,175,"1x/0.5x/1.75x");
        option(AMBIENCE,"Time",1,2,0,"Sunset/Night/Day");
        option(FULLBRIGHT,"Brightness",100,50,75,"100%/50%/75%");
        option(ZOOM,"Magnification",3,5,8,"3x/5x/8x");
        option(ASPECT,"Aspect ratio",21,24,32,"21:9/24:9/32:9");
        option(GLINT,"Remaining shine",0,25,50,"Off/25%/50%");
        for(F f:List.of(SPLASH,BLOCK_DUST,EXPLOSIONS,DAMAGE_PARTICLES))
            option(f,"Particles visible",0,25,50,"None/25%/50%");
        option(TRAIL,"Density",2,4,1,"Normal/Light/Dense");
        option(DRIFT,"Density",3,6,1,"Normal/Light/Dense");
        option(LAND,"Particle count",24,12,48,"24/12/48");
        option(JUMP,"Particle count",12,6,24,"12/6/24");
        option(RETICLE,"Radius",9,6,12,"9 px/6 px/12 px");
        option(VIGNETTE,"Edge depth",5,8,3,"Normal/Soft/Deep");
        option(LOW,"Health threshold",35,20,50,"35%/20%/50%");
        for(F f:List.of(FPS,POSITION,HEALTH))option(f,"Text color",-1,0xff9edbff,0xffffb4cf,"White/Ice/Rose");
    }
    static int value(F f){return choices.get(f).values[f.mode];}
    static int ink(F f){return value(f);}
    public static int size=100,light=100;
    static int favorites;
    static int get(Properties p,String k,int fallback,int min,int max){
        try{return Math.clamp(Integer.parseInt(p.getProperty(k)),min,max);}
        catch(NumberFormatException e){return fallback;}
    }
    static void load(Properties p){
        size=get(p,"size",100,50,150);
        light=get(p,"light",100,50,150);
        favorites=get(p,"favorites",0,0,(1<<21)-1);
        for(F f:F.values()){
            f.mode=get(p,"mode."+f,0,0,2);
            f.bind=get(p,"bind."+f,0,0,GLFW_KEY_LAST);
            f.hold=Boolean.parseBoolean(p.getProperty("hold."+f));
        }
    }
    static void store(Properties p){
        p.setProperty("size",""+size);
        p.setProperty("light",""+light);
        p.setProperty("favorites",""+favorites);
        for(F f:F.values()){
            p.setProperty("mode."+f,""+f.mode);
            p.setProperty("bind."+f,""+f.bind);
            p.setProperty("hold."+f,""+f.hold);
        }
    }
    final F f;
    boolean binding,only;
    int row;
    float x,y;
    private record Hit(int x,int y,int w,int h,int button,Runnable fn){}
    private final List<Hit> hits=new ArrayList<>();
    private static final int DIM=0xffbbc2d1;
    Settings(F module){f=module;row=Math.clamp(NoneFree.sky/3-1,0,4);}
    void button(DrawContext c,int a,int b,int w,String text,boolean on,Runnable action){
        boolean hot=inside(x,y,a,b,w,29,7);
        roundedRect(c,a,b,w,29,7,on?-1:hot?0x44ffffff:0x18ffffff);
        roundedOutline(c,a,b,w,29,7,0x33ffffff);
        center(c,text,a+w*.5f,b+7,13,w-12,on?0xff14151a:-1);
        hits.add(new Hit(a,b,w,29,0,action));
    }
    void render(DrawContext c,float u,float v){
        x=u;y=v;hits.clear();
        ClickDeck.pane(c,10,12,737,390,16);
        roundedOutline(c,10,12,737,390,16,0x55ffffff);
        button(c,26,26,78,"<  Back",false,()->back=true);
        draw(c,f.label,121,29,19,-1);
        button(c,503,26,126,binding?"Press key...":f.bind==0?"Bind key":InputUtil.Type.KEYSYM.createFromCode(f.bind).getLocalizedText().getString(),binding,()->binding=true);
        button(c,638,26,91,f.active?"Enabled":"Disabled",f.active,()->f.active=!f.active);
        hline(c,26,730,68,0x44ffffff);
        if(f==SKY_SHADERS)skies(c);
        else{
            draw(c,"Activation",42,99,16,-1);
            button(c,42,128,134,"Toggle",!f.hold,()->f.hold=false);
            button(c,185,128,134,"Hold key",f.hold,()->{f.hold=true;if(f.bind==0)binding=true;});
            draw(c,"Hold activates while the assigned key is down. Disable the toggle first.",42,169,13,DIM);
            Choice ch=choices.get(f);
            if(ch!=null){
                draw(c,ch.label,42,216,16,-1);
                for(int i=0;i<3;i++){
                    int k=i;
                    button(c,42+143*i,245,134,ch.names[i],i==f.mode,()->f.mode=k);
                }
            }
            button(c,42,343,132,"Reset settings",false,()->{f.bind=f.mode=0;f.hold=false;});
        }
        if(binding){
            roundedRect(c,10,75,737,320,15,0xf5101116);
            center(c,"Press a key to bind",378,188,23,640,-1);
            center(c,"Delete to clear    /    Esc to cancel",378,231,15,640,DIM);
        }
    }
    int[] ids(){
        return java.util.stream.IntStream.range(0,Skies.names.length).filter(i->!only||(favorites&(1<<i))!=0).toArray();
    }
    void scroll(double delta){row=Math.clamp(row-(int)Math.signum(delta),0,Math.max(0,(ids().length+2)/3-3));}
    void preview(DrawContext c,int i,int a,int b,int w,int h){
        float time=(System.nanoTime()%1000000000000L)*5.5e-10f*SKY_SHADERS.value()/100f;
        SmoothRenderer.draw(c,SmoothRenderer.SKY,a,b,w,h,8,i,time,0xff000000|(size<<16)|(light<<8)|(NO_STARS.on()?0:255));
    }
    void skies(DrawContext c){
        int[] list=ids();
        int selected=NoneFree.sky,show=selected;
        for(int k=0;k<9&&row*3+k<list.length;k++){
            int i=list[row*3+k],a=307+k%3*141,b=122+k/3*78;
            boolean hot=inside(x,y,a,b,133,72,8);
            if(hot)show=i;
            hits.add(new Hit(a,b,133,72,0,()->{NoneFree.sky=i;f.active=true;}));
            hits.add(new Hit(a,b,133,72,1,()->{favorites^=1<<i;scroll(0);}));
            roundedRect(c,a,b,133,72,8,i==selected?-1:0x18ffffff);
            preview(c,i,a+3,b+3,127,46);
            center(c,Skies.names[i],a+66,b+53,12,125,i==selected?0xff13151a:-1);
            if(hot)roundedOutline(c,a,b,133,72,8,-1);
            if((favorites&(1<<i))!=0)disc(c,a+120,b+13,4,0,0xffffde86);
        }
        preview(c,show,27,84,255,124);
        draw(c,Skies.names[show],28,216,17,-1);
        draw(c,"Speed",28,255,13,DIM);
        button(c,143,246,139,choices.get(f).names[f.mode],false,()->f.mode=(f.mode+1)%3);
        for(int i=0;i<2;i++){
            int b=282+i*36;
            boolean scale=i==0;
            draw(c,scale?"Scale":"Brightness",28,b+7,13,DIM);
            button(c,143,b,32,"-",false,()->{if(scale)size=Math.max(50,size-10);else light=Math.max(50,light-10);});
            center(c,(scale?size:light)+"%",212,b+7,13,70,-1);
            button(c,250,b,32,"+",false,()->{if(scale)size=Math.min(150,size+10);else light=Math.min(150,light+10);});
        }
        button(c,27,357,123,NO_STARS.active?"Stars off":"Stars on",!NO_STARS.active,()->NO_STARS.active=!NO_STARS.active);
        button(c,159,357,123,"Reset",false,()->{f.mode=0;size=light=100;NO_STARS.active=false;});
        button(c,307,83,90,"All  "+Skies.names.length,!only,()->{only=false;row=0;});
        button(c,405,83,133,"Favorites  "+Integer.bitCount(favorites),only,()->{only=true;row=0;});
        button(c,647,83,36,"<",false,()->scroll(1));
        button(c,691,83,36,">",false,()->scroll(-1));
        center(c,list.length==0?"0 / 0":(row*3+1)+" - "+Math.min(row*3+9,list.length)+" / "+list.length,592,90,12,98,DIM);
        if(list.length==0)center(c,"Right-click a sky in All to save it here",515,219,14,390,DIM);
        center(c,"Hover to preview    /    Click to apply    /    Right-click to favorite",516,365,12,417,DIM);
    }
    boolean back;
    boolean click(float u,float v,int b){
        if(binding){binding=false;return false;}
        if(!inside(u,v,10,12,737,390,16))return true;
        for(Hit h:hits)if(h.button==b&&inside(u,v,h.x,h.y,h.w,h.h,7)){
            h.fn.run();NoneFree.save();break;
        }
        return back;
    }
    boolean key(int key){
        if(!binding)return false;
        if(key==GLFW_KEY_ESCAPE){binding=false;return true;}
        if(key<32||key==GLFW_KEY_RIGHT_SHIFT)return true;
        f.bind=key==GLFW_KEY_DELETE||key==GLFW_KEY_BACKSPACE?0:key;
        if(f.bind==0)f.hold=false;
        f.held=false;binding=false;NoneFree.save();return true;
    }
}
