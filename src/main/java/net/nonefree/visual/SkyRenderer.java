package net.nonefree.visual;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import java.util.OptionalInt;
import net.nonefree.NoneFree;

/** Fullscreen triangle during Minecraft's sky pass, before terrain and entities. */
public final class SkyRenderer {
    private static final RenderPipeline PIPE=RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POST_EFFECT_PROCESSOR_SNIPPET)
            .withLocation(Identifier.of("nonefree","pipeline/sky"))
            .withVertexShader(Identifier.of("nonefree","core/effects"))
            .withFragmentShader(Identifier.of("nonefree","core/sky"))
            .withUniform("Atmosphere",UniformType.UNIFORM_BUFFER).build());
    private static final Matrix4f inverse=new Matrix4f();
    private static GpuBuffer uniforms;
    private static long last;
    private static double time;
    public static void initialize(){}
    public static void close(){
        if(uniforms!=null){uniforms.close();uniforms=null;}
    }
    public static void capture(Matrix4f projection,Matrix4f view){
        inverse.set(projection).mul(view).invert();
        long now=System.nanoTime();
        time+=Math.min(.1,(now-last)*1e-9)*0.55f*NoneFree.F.SKY_SHADERS.value()/100f;
        last=now;
    }
    public static void draw(){
        var target=MinecraftClient.getInstance().getFramebuffer();
        var gpu=RenderSystem.getDevice();
        if(uniforms==null)uniforms=gpu.createBuffer(()->"NoneClient atmosphere",GpuBuffer.USAGE_COPY_DST|GpuBuffer.USAGE_UNIFORM,96);
        var encoder=gpu.createCommandEncoder();
        try(var stack=MemoryStack.stackPush()){
            var data=stack.calloc(96);
            inverse.get(0,data);
            data.position(64).putFloat(NoneFree.sky).putFloat((float)time)
                    .putFloat(net.nonefree.Settings.size/100f).putFloat(net.nonefree.Settings.light/100f)
                    .putFloat(!NoneFree.F.NO_STARS.on()?1f:0f).rewind();
            encoder.writeToBuffer(uniforms.slice(),data);
        }
        try(var pass=encoder.createRenderPass(()->"NoneClient sky",target.getColorAttachmentView(),OptionalInt.empty())){
            pass.setPipeline(PIPE);
            pass.setUniform("Atmosphere",uniforms);
            pass.draw(0,3);
        }
    }
}
