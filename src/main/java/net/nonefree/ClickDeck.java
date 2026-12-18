package net.nonefree;
import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.nonefree.gui.*;
import net.nonefree.NoneFree.F;
import static net.nonefree.NoneFree.F.*;
import static net.nonefree.gui.UiRenderer.*;
import static net.nonefree.gui.UiFont.draw;
import static org.lwjgl.glfw.GLFW.*;

final class ClickDeck {
    static final int WIDTH=757,HEIGHT=414;
    private static final int WHITE=0xfff6f7fa,DIM=0xffa6a9b5,EDGE=0x26ffffff;
    private static final int COL=173,ROW=30,HEAD=46;
    private final ClickGUI host;
    private final int[] order={0,1,2,3},scroll=new int[4];
    private final List<List<F>> rows=new ArrayList<>();
    private boolean search,enabledOnly;
    private String query="";
    private float mx,my,dx,dy;
    private int dragging=-1,fromX,fromY,source=-1;
    private F moving;
    private List<String> groups;
    private List<List<F>> visible;
    private static final int[] x=new int[4],y=new int[4];
    private static final boolean[] folded=new boolean[4];
    private static final List<String> categories=new ArrayList<>();
    private static final Map<String,List<F>> modules=new HashMap<>();
    static void reset(){
        categories.clear();
        categories.addAll(List.of("World","Camera","Effects & HUD","Visuals"));
        modules.put("Visuals",new ArrayList<>(List.of(TRAIL,LAND,JUMP,DRIFT,RETICLE,VIGNETTE,LOW)));
        modules.put("World",new ArrayList<>(List.of(SKY_SHADERS,NO_STARS,HIDE_CLOUDS,HIDE_SUN,AMBIENCE,CLEAR_WEATHER,FULLBRIGHT)));
        modules.put("Camera",new ArrayList<>(List.of(NO_FOV,ZOOM,ASPECT,NO_BOB,NO_HURT_CAM,HIDE_HAND,GLINT)));
        modules.put("Effects & HUD",new ArrayList<>(List.of(BLOCK_DUST,SPLASH,EXPLOSIONS,DAMAGE_PARTICLES,POSITION,FPS,HEALTH)));
        for(int i=0;i<4;i++){x[i]=18+i*183;y[i]=88;folded[i]=false;}
    }
    static int scale=72;
    private static void resize(int delta){
        scale=Math.clamp(scale+delta,52,96);
        NoneFree.save();
    }
    static void store(Properties p){
        p.setProperty("scale",String.valueOf(scale));
        p.setProperty("categories",String.join(",",categories));
        for(int i=0;i<4;i++){
            p.setProperty("pos"+i,x[i]+","+y[i]+","+folded[i]);
            String g=categories.get(i);
            p.setProperty(g,String.join(",",modules.get(g).stream().map(Enum::name).toList()));
        }
    }
    static void load(Properties p){
        reset();
        try{scale=Math.clamp(Integer.parseInt(p.getProperty("scale","72")),52,96);}
        catch(NumberFormatException ignored){scale=72;}
        if(!p.containsKey("categories"))return;
        try{
            var saved=new ArrayList<>(List.of(p.getProperty("categories").split(",")));
            if(saved.size()==3&&!saved.contains("Visuals"))saved.add("Visuals");
            if(saved.size()!=4||!saved.containsAll(categories))return;
            Collections.copy(categories,saved);
            for(int i=0;i<4;i++){
                if(!p.containsKey("pos"+i))continue;
                var pos=p.getProperty("pos"+i).split(",");
                x[i]=Math.clamp(Integer.parseInt(pos[0]),8,576);
                y[i]=Math.clamp(Integer.parseInt(pos[1]),79,243);
                folded[i]=Boolean.parseBoolean(pos[2]);
                String g=categories.get(i);
                var items=Arrays.stream(p.getProperty(g).split(",")).map(F::valueOf).toList();
                if(items.size()==7&&items.containsAll(modules.get(g)))Collections.copy(modules.get(g),items);
            }
        }catch(RuntimeException e){reset();}
    }
    private static <T> void move(List<T> list,T from,T to){
        int at=list.indexOf(to);
        list.remove(from);list.add(at,from);
    }
    static void pane(DrawContext c,int a,int b,int w,int h,int r){
        roundedRect(c,a,b,w,h,r,0x88101116);
        SmoothRenderer.draw(c,SmoothRenderer.GLASS,a,b,w,h,r,512,time(),0xe6e6ecff);
    }
    private static float time(){return (System.nanoTime()%1000000000000L)*1e-9f;}
    private void reorder(int i,int to){
        var cat=groups.get(i);
        move(categories,cat,groups.get(to));
        refresh();
    }
    private int target(float u,float v){
        if(source<0||u<x[source]||u>x[source]+COL)return -1;
        int n=(int)Math.floor((v-y[source]-HEAD-5)/ROW);
        return n>=0&&n<count(source)?scroll[source]+n:-1;
    }
    private final List<Hit> actions=new ArrayList<>();
    private record Hit(int x,int y,int w,Runnable fn){}
    ClickDeck(ClickGUI host){this.host=host;filter();}
    private void filter(){
        rows.clear();
        String q=query.toLowerCase(Locale.ROOT).strip();
        groups=categories;
        visible=groups.stream().map(modules::get).toList();
        for(var g:groups){
            rows.add(visible.get(rows.size()).stream().filter(m->!enabledOnly||m.on())
                    .filter(m->q.isBlank()||m.label.toLowerCase(Locale.ROOT).contains(q)).toList());
        }
    }
    private void refresh(){
        java.util.Arrays.fill(scroll,0);filter();
    }
    void resetDrag(){dragging=source=-1;moving=null;search=false;}
    private int capacity(int i){return Math.max(2,(354-y[i]-HEAD)/ROW);}
    private int count(int i){return Math.min(capacity(i),rows.get(i).size());}
    private int height(int i){return folded[i]?HEAD:HEAD+10+Math.max(1,count(i))*ROW;}
    private int find(float u,float v){
        for(int j=3;j>=0;j--){
            int i=order[j];
            if(i<groups.size()&&inside(u,v,x[i],y[i],COL,height(i),9))return i;
        }
        return -1;
    }
    private void raise(int i){
        int j=0;while(order[j]!=i)j++;
        for(;j<3;j++)order[j]=order[j+1];
        order[3]=i;
    }
    private void action(DrawContext c,int left,int top,int width,String label,boolean on,Runnable fn){
        boolean over=inside(mx,my,left,top,width,31,9);
        roundedRect(c,left,top,width,31,9,on?WHITE:over?0x32ffffff:0x11ffffff);
        roundedOutline(c,left,top,width,31,9,over?0x69ffffff:EDGE);
        center(c,label,left+width/2f,top+8,13,width-14,on?0xff121317:WHITE);
        actions.add(new Hit(left,top,width,fn));
    }
    void render(DrawContext c,float u,float v){
        mx=u;my=v;actions.clear();
        float t=time();
        pane(c,10,12,737,57,16);
        roundedOutline(c,10,12,737,57,16,EDGE);
        c.drawTexture(SmoothRenderer.LOGO,Identifier.of("nonefree","textures/gui/nc-logo.png"),
                25,26,0,0,43,29,1536,1024,1536,1024,apply(WHITE));
        draw(c,"NoneClient",79,23,19,WHITE);
        draw(c,"CLICK GUI   /   FREE",80,46,10,DIM);
        action(c,204,25,94,"Active "+total(),enabledOnly,()->{enabledOnly=!enabledOnly;refresh();});
        roundedRect(c,306,25,198,31,10,0x0cffffff);
        roundedOutline(c,306,25,198,31,10,search?WHITE:EDGE);
        disc(c,323,39,5.6f,4.2f,DIM);line(c,327,43,331,47,1.5f,DIM);
        String s=query.isEmpty()&&!search?"Search modules":query+(search?"_":"");
        if(query.isEmpty()&&!search)draw(c,"Ctrl + F",455,34,11,DIM);
        draw(c,s,340,33,Math.min(13,154/Math.max(1,UiFont.width(s,1))),search||!query.isEmpty()?WHITE:DIM);
        action(c,535,25,32,"-",false,()->resize(-4));
        center(c,"Size  "+scale+"%",614,33,13,85,WHITE);
        action(c,661,25,32,"+",false,()->resize(4));
        action(c,700,25,38,"X",false,host::requestClose);
        int hot=find(u,v);
        for(int i:order)if(i<groups.size())column(c,i,hot==i,t);
        pane(c,11,365,735,41,12);
        roundedOutline(c,11,365,735,41,12,EDGE);
        action(c,19,370,32,"<",false,()->sky(-1));
        center(c,Skies.names[NoneFree.sky],120,378,13,130,WHITE);
        action(c,189,370,32,">",false,()->sky(1));
        center(c,"Right-click for settings    /    Drag dots to sort",420,378,12,365,DIM);
        action(c,622,370,116,"Reset layout",false,()->{reset();scale=72;refresh();NoneFree.save();});
    }
    void sky(int step){
        NoneFree.sky=Math.floorMod(NoneFree.sky+step,Skies.names.length);
        SKY_SHADERS.active=true;filter();NoneFree.save();
    }
    private int total(){return visible.stream().mapToInt(l->(int)l.stream().filter(F::on).count()).sum();}
    private void column(DrawContext c,int i,boolean hot,float t){
        int a=x[i],b=y[i],h=height(i);
        var category=groups.get(i);var list=rows.get(i);
        glow(c,a,b+3,COL,h,14,0x77000000);
        pane(c,a,b,COL,h,14);
        c.enableScissor(a,b,a+COL,b+HEAD);
        try{
            roundedRect(c,a,b,COL,h,14,0x1affffff);
            SmoothRenderer.draw(c,SmoothRenderer.CONTOUR,a-235,b-65,COL+280,190,0,0,t+i*5,0xb0ffffff);
        }finally{c.disableScissor();}
        roundedOutline(c,a,b,COL,h,14,dragging==i?WHITE:hot?0x68ffffff:0x38ffffff);
        disc(c,a+21,b+23,8,6.6f,WHITE);disc(c,a+21,b+23,3,0,WHITE);
        draw(c,category,a+38,b+9,15,WHITE);
        draw(c,visible.get(i).stream().filter(F::on).count()+" / "+visible.get(i).size()+" active",a+39,b+27,10,DIM);
        line(c,a+149,b+23,a+159,b+23,1.45f,WHITE);
        if(folded[i]){line(c,a+154,b+18,a+154,b+28,1.45f,WHITE);return;}
        hline(c,a+9,a+COL-9,b+HEAD,EDGE);
        scroll[i]=Math.clamp(scroll[i],0,Math.max(0,list.size()-count(i)));
        if(list.isEmpty())center(c,"No matches",a+COL*.5f,b+60,12,147,DIM);
        for(int k=0;k<count(i);k++){
            var m=list.get(scroll[i]+k);int top=b+HEAD+5+k*ROW;
            boolean over=hot&&inside(mx,my,a+5,top,COL-10,ROW,0);
            boolean on=m.on();
            if(on||over)roundedRect(c,a+6,top+1,COL-12,ROW-2,7,on?WHITE:0x20ffffff);
            int ink=on?0xff11131a:over?WHITE:0xffced0d9;
            String name=m.label;

            float pt=Math.min(13,124/Math.max(1,UiFont.width(name,1)));
            draw(c,name,a+13,top+(ROW-pt)*.5f,pt,ink);
            if(m==moving||source==i&&target(mx,my)==scroll[i]+k)roundedOutline(c,a+6,top+1,COL-12,ROW-2,7,0xff85c4ff);
            if(over||moving!=null){for(int l=0;l<6;l++)disc(c,a+149+l%2*4,top+11+l/2*4,1.15f,0,ink);}
            else if(on){line(c,a+146,top+15,a+150,top+19,1.5f,ink);line(c,a+150,top+19,a+156,top+11,1.5f,ink);}

            else disc(c,a+152,top+15,2.4f,1.3f,0x80ffffff);
        }
        if(list.size()>count(i)){
            float track=count(i)*ROW,thumb=Math.max(15,track*count(i)/list.size());
            roundedRect(c,a+COL-4,b+HEAD+5+scroll[i]*(track-thumb)/(list.size()-count(i)),2,thumb,1,0x70ffffff);
        }
    }
    void click(float u,float v,int button){
        search=false;dragging=-1;moving=null;source=-1;
        if(inside(u,v,306,25,198,31,8)){search=true;if(button==1){query="";refresh();}return;}
        for(Hit h:actions)if(button==0&&inside(u,v,h.x,h.y,h.w,31,6)){h.fn.run();return;}
        int i=find(u,v);if(i<0)return;
        raise(i);
        if(v<y[i]+HEAD){
            if(button==1||button==0&&u>x[i]+140)folded[i]=!folded[i];
            else if(button==0){dragging=i;fromX=x[i];fromY=y[i];dx=u-x[i];dy=v-y[i];}
            return;
        }
        int k=(int)Math.floor((v-y[i]-HEAD-5)/ROW);
        if(k<0||k>=count(i)||folded[i]||u<x[i]+5||u>x[i]+COL-5)return;
        F m=rows.get(i).get(scroll[i]+k);
        if(button==0&&u>=x[i]+139){source=i;moving=m;return;}
        if(button==0){m.active=!m.active;NoneFree.save();filter();scroll[i]=Math.min(scroll[i],rows.get(i).size()-count(i));}
        if(button==1)host.edit(m);
    }
    void drag(float u,float v){
        if(dragging<0)return;
        x[dragging]=Math.clamp(Math.round(u-dx),8,576);
        y[dragging]=Math.clamp(Math.round(v-dy),79,243);
    }
    void release(float u,float v){
        if(moving!=null){
            int k=target(u,v);
            if(k>=0){
                move(modules.get(groups.get(source)),moving,rows.get(source).get(k));
                filter();
            }
        }
        if(dragging>=0)for(int i=0;i<groups.size();i++){
            if(i!=dragging&&inside(u,v,x[i],y[i],COL,HEAD,0)){
                x[dragging]=fromX;y[dragging]=fromY;
                reorder(dragging,i);break;
            }
        }
        dragging=source=-1;moving=null;
    }
    void wheel(float u,float v,double d){
        int i=find(u,v);
        if(i>=0&&!folded[i])scroll[i]=Math.clamp(scroll[i]-(int)Math.signum(d)*3,0,rows.get(i).size()-count(i));
    }
    boolean key(int key,int mods){
        if((mods&GLFW_MOD_CONTROL)!=0&&key==GLFW_KEY_F){search=true;return true;}
        if(!search&&key==GLFW_KEY_ESCAPE&&(!query.isEmpty()||enabledOnly)){query="";enabledOnly=false;refresh();return true;}
        if(!search)return false;
        if(key==GLFW_KEY_BACKSPACE&&!query.isEmpty()){query=query.substring(0,query.offsetByCodePoints(query.length(),-1));refresh();}
        if(key==GLFW_KEY_ESCAPE||key==GLFW_KEY_ENTER){search=false;if(key==GLFW_KEY_ESCAPE){query="";refresh();}}
        return true;
    }
    void type(String s){if(search&&query.length()<32){query+=s;refresh();}}
    void resume(){resetDrag();filter();for(int i=0;i<groups.size();i++)scroll[i]=Math.clamp(scroll[i],0,rows.get(i).size()-count(i));}
}
