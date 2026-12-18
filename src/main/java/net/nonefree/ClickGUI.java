package net.nonefree;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.*;
import net.minecraft.text.Text;
import static org.lwjgl.glfw.GLFW.*;

public final class ClickGUI extends Screen {
    private final ClickDeck deck=new ClickDeck(this);
    private Settings editor;
    void edit(NoneFree.F f){deck.resetDrag();editor=new Settings(f);}
    private void back(){editor=null;deck.resume();NoneFree.save();}
    public ClickGUI(){super(Text.literal("NoneClient Free"));}
    public boolean shouldPause(){return false;}
    private float scale(){return Math.min((float)width/ClickDeck.WIDTH,(float)height/ClickDeck.HEIGHT)*ClickDeck.scale/100f;}
    private float x(double u){return (float)((u-width*.5)/scale()+ClickDeck.WIDTH*.5);}
    private float y(double v){return (float)((v-height*.5)/scale()+ClickDeck.HEIGHT*.5);}
    public void renderBackground(DrawContext c,int u,int v,float d){}
    public void render(DrawContext c,int u,int v,float d){
        c.fill(0,0,width,height,0x64000000);
        var pose=c.getMatrices();
        pose.pushMatrix();
        try{
            pose.translate(width*.5f,height*.5f).scale(scale()).translate(-ClickDeck.WIDTH*.5f,-ClickDeck.HEIGHT*.5f);
            if(editor!=null)editor.render(c,x(u),y(v));else deck.render(c,x(u),y(v));
        }finally{pose.popMatrix();}
    }
    void requestClose(){close();}
    public void removed(){NoneFree.save();super.removed();}
    public boolean mouseClicked(Click c,boolean twice){if(editor!=null){if(editor.click(x(c.x()),y(c.y()),c.button()))back();return true;}deck.click(x(c.x()),y(c.y()),c.button());return true;}
    public boolean mouseDragged(Click c,double dx,double dy){if(editor==null&&c.button()==0)deck.drag(x(c.x()),y(c.y()));return true;}
    public boolean mouseReleased(Click c){if(editor==null)deck.release(x(c.x()),y(c.y()));return true;}
    public boolean mouseScrolled(double u,double v,double h,double d){if(editor!=null)editor.scroll(d);else deck.wheel(x(u),y(v),d);return true;}
    public boolean keyPressed(KeyInput k){
        if(editor!=null&&editor.key(k.key()))return true;
        if(editor!=null&&k.key()==GLFW_KEY_ESCAPE){back();return true;}
        if(k.key()==GLFW_KEY_RIGHT_SHIFT){close();return true;}
        if(editor!=null)return true;
        return deck.key(k.key(),k.modifiers())||super.keyPressed(k);
    }
    public boolean charTyped(CharInput i){if(editor==null&&i.isValidChar())deck.type(i.asString());return true;}
}
