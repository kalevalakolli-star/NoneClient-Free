package net.nonefree.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.*;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.system.MemoryUtil;
import java.io.IOException;
import java.nio.ByteBuffer;
import static org.lwjgl.stb.STBTruetype.*;

/** Signed distance glyphs. One immutable GUI submission per string, one atlas per client. */
public final class UiFont {
    private static final RenderPipeline FONT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
            .withLocation(Identifier.of("nonefree", "pipeline/type"))
            .withFragmentShader(Identifier.of("nonefree", "core/type")).build());
    private static final int EM = 40, CELL = 64, SIZE = 1024;
    private static final Glyph[] glyphs = new Glyph[256];
    private static TextureSetup atlas;
    private record Glyph(float advance, int x, int y, int w, int h, float u, float v) {}
    public static void initialize() { }

    private static void load() {
        NativeImage image = new NativeImage(SIZE, SIZE, true);
        try (var stream = UiFont.class.getResourceAsStream("/assets/nonefree/font/work-sans.ttf");
             var info = STBTTFontinfo.malloc()) {
            byte[] data = stream.readAllBytes();
            ByteBuffer buffer = MemoryUtil.memAlloc(data.length);
            try {
                if (!stbtt_InitFont(info, buffer.put(data).flip())) throw new IllegalStateException("Invalid Work Sans");
                float scale = stbtt_ScaleForMappingEmToPixels(info, EM);
                int[] w={0}, h={0}, x={0}, y={0}, advance={0};
                for (int i=32; i<256; i++) {
                    if (i>=127 && i<160) continue;
                    stbtt_GetCodepointHMetrics(info,i,advance,null);
                    ByteBuffer sdf = stbtt_GetCodepointSDF(info,scale,i,6,(byte)128,20,w,h,x,y);
                    int left = (i%16)*CELL, top = (i/16)*CELL;
                    if (sdf != null) {
                        try {
                            for (int row=0; row<h[0]; row++) for (int col=0; col<w[0]; col++)
                                image.setColorArgb(left+col,top+row,(sdf.get(row*w[0]+col)<<24)|0xffffff);
                        } finally { stbtt_FreeSDF(sdf); }
                    }
                    glyphs[i] = new Glyph(advance[0]*scale,x[0],y[0],sdf==null?0:w[0],h[0],left/(float)SIZE,top/(float)SIZE);
                }
            } finally { MemoryUtil.memFree(buffer); }
        } catch (IOException e) { throw new IllegalStateException(e); }
        var texture = new NativeImageBackedTexture(() -> "NoneClient type", image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(Identifier.of("nonefree","type"), texture);
        atlas = TextureSetup.of(texture.getGlTextureView(),RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
    }

    private static Glyph glyph(char c) { return c<256 && glyphs[c]!=null ? glyphs[c] : glyphs['?']; }
    public static float width(String value,float size) {
        if (atlas==null) load();
        float length=0;
        for (int i=0; i<value.length(); i++) length+=glyph(value.charAt(i)).advance;
        return length*size/EM;
    }

    public static void draw(DrawContext ctx,String value,float x,float y,float size,int color) {
        int tint=color;
        if ((tint>>>24)==0 || value.isEmpty()) return;
        float width=width(value,size);
        var pose=new Matrix3x2f(ctx.getMatrices()).translate(x,y+size*.8f).scale(size/EM);
        var clip=ctx.scissorStack.peekLast();
        var bounds=new ScreenRect(-10,-50,(int)Math.ceil(width*EM/size)+20,70).transformEachVertex(pose);
        if (clip!=null) bounds=bounds.intersection(clip);
        if (bounds!=null) ctx.state.addSimpleElement(new Label(value,pose,tint,clip,bounds));
    }

    private record Label(String text, Matrix3x2f matrix, int color, ScreenRect scissorArea,
                         ScreenRect bounds) implements SimpleGuiElementRenderState {
        public TextureSetup textureSetup() {return atlas;}
        public RenderPipeline pipeline() {return FONT;}
        public void setupVertices(VertexConsumer out) {
            float pen=0;
            for (int i=0; i<text.length(); i++) {
                Glyph g=glyph(text.charAt(i));
                if (g.w>0) {
                    float x=pen+g.x, y=g.y, u=g.u+g.w/(float)SIZE, v=g.v+g.h/(float)SIZE;
                    out.vertex(matrix,x,y).texture(g.u,g.v).color(color);
                    out.vertex(matrix,x,y+g.h).texture(g.u,v).color(color);
                    out.vertex(matrix,x+g.w,y+g.h).texture(u,v).color(color);
                    out.vertex(matrix,x+g.w,y).texture(u,g.v).color(color);
                }
                pen+=g.advance;
            }
        }
    }
}
