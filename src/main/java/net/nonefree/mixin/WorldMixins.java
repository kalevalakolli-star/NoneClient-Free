package net.nonefree.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.*;
import net.minecraft.client.gl.GlobalSettings;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.particle.*;
import net.minecraft.world.World;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.entity.state.*;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.memory.ObjectAllocator;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

import net.nonefree.visual.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import static net.nonefree.NoneFree.F.*;


@Mixin(WorldRenderer.class)
abstract class WorldMixin {
    @Inject(method="renderClouds",at=@At("HEAD"),cancellable=true)
    private void clouds(CallbackInfo ci){if(HIDE_CLOUDS.on())ci.cancel();}
    @Inject(method="render",at=@At("HEAD"))
    private void capture(ObjectAllocator pool,RenderTickCounter ticks,boolean outline,Camera camera,
                         Matrix4f view,Matrix4f projection,Matrix4f frustum,GpuBufferSlice fog,Vector4f tint,boolean sky,CallbackInfo ci){
        if(SKY_SHADERS.on())SkyRenderer.capture(projection,view);

    }
}

@Mixin(GlobalSettings.class)
abstract class GlintMixin {
    @ModifyVariable(method="set",at=@At("HEAD"),argsOnly=true)
    private double glint(double value){return GLINT.on()?value*GLINT.value()/100.:value;}
}

@Mixin(LightmapTextureManager.class)
abstract class LightMixin {
    @ModifyArg(method="update",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",ordinal=0),index=0)
    private float ambient(float value){
        if(!FULLBRIGHT.on())return value;
        return Math.max(value,FULLBRIGHT.value()/100f);
    }
    @ModifyArg(method="update",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;",ordinal=1),index=0)
    private float day(float value){return AMBIENCE.on()?(AMBIENCE.value()==0?1f:AMBIENCE.value()==1?.5f:.12f):value;}
}

@Mixin(SkyRendering.class)
abstract class SkyMixin {
    @Inject(method="renderTopSky",at=@At("HEAD"),cancellable=true)
    private void paint(CallbackInfo ci){
        if(SKY_SHADERS.on()){SkyRenderer.draw();ci.cancel();}
    }
    @Inject(method="renderCelestialBodies",at=@At("HEAD"),cancellable=true)
    private void sun(CallbackInfo ci){if(HIDE_SUN.on())ci.cancel();}
    @Inject(method="updateRenderState",at=@At("TAIL"))
    private void sky(ClientWorld world,float f,Camera camera,SkyRenderState state,CallbackInfo ci){
        if(AMBIENCE.on()){
            int time=AMBIENCE.value();
            state.sunAngle=time*1.5707964f;
            state.moonAngle=state.sunAngle+3.1415927f;
            state.starAngle=state.sunAngle;
            
            state.sunriseAndSunsetColor=time==1?0xbfff8453:0;
            state.starBrightness=time*.38f*1f;
            state.skyColor=switch(time){case 0->0xff77acff;case 1->0xff77579e;default->0xff0a1028;};
        }
        if(SKY_SHADERS.on()){
            state.sunriseAndSunsetColor=0;
            state.starBrightness=0;
            state.shouldRenderSkyDark=false;
        }
    }
}

@Mixin(WeatherRendering.class)
abstract class WeatherMixin {
    @Inject(method="renderPrecipitation",at=@At("HEAD"),cancellable=true)
    private void clear(CallbackInfo ci){if(CLEAR_WEATHER.on())ci.cancel();}
}

@Mixin(ParticleManager.class)
abstract class ParticleMixin {
    @Inject(method="addParticle(Lnet/minecraft/client/particle/Particle;)V",at=@At("HEAD"),cancellable=true)
    private void filter(Particle particle,CallbackInfo ci){
        if((BLOCK_DUST.on() && particle instanceof BlockDustParticle && Math.random()>=BLOCK_DUST.value()/100.)
          || (SPLASH.on() && (particle instanceof RainSplashParticle || particle instanceof SnowflakeParticle) && Math.random()>=SPLASH.value()/100.)
          || (DAMAGE_PARTICLES.on() && particle instanceof DamageParticle && Math.random()>=DAMAGE_PARTICLES.value()/100.)){ci.cancel();return;}
        if(EXPLOSIONS.on() && (particle instanceof ExplosionLargeParticle || particle instanceof ExplosionSmokeParticle || particle instanceof ExplosionEmitterParticle)
           && Math.random()>=EXPLOSIONS.value()/100.)ci.cancel();
    }
}

@Mixin(GameRenderer.class)
abstract class ViewMixin {
    @Inject(method="getFov",at=@At("RETURN"),cancellable=true)
    private void fov(Camera c,float f,boolean world,CallbackInfoReturnable<Float> cir){
        if(!world)return;
        float value=NO_FOV.on()?(MinecraftClient.getInstance().options.getFov().getValue()):cir.getReturnValueF();
        value/=ZOOM.on() && net.nonefree.NoneFree.zoom ? ZOOM.value() : 1f;
        cir.setReturnValue(value);
    }
    @Inject(method="getBasicProjectionMatrix",at=@At("RETURN"))
    private void aspect(float fov,CallbackInfoReturnable<Matrix4f> cir){
        if(ASPECT.on()){
            Matrix4f m=cir.getReturnValue();
            m.m00(m.m11()*9f/ASPECT.value());
        }
    }
    @Inject(method="bobView",at=@At("HEAD"),cancellable=true)
    private void bob(CallbackInfo ci){if(NO_BOB.on() )ci.cancel();}
    @Inject(method="tiltViewWhenHurt",at=@At("HEAD"),cancellable=true)
    private void tilt(CallbackInfo ci){if(NO_HURT_CAM.on() )ci.cancel();}
    @Inject(method="renderHand",at=@At("HEAD"),cancellable=true)
    private void hand(CallbackInfo ci){if(HIDE_HAND.on())ci.cancel();}
    @Inject(method="close",at=@At("HEAD"))
    private void release(CallbackInfo ci){SkyRenderer.close();}
}
