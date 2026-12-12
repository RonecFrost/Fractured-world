package com.ronecfrost.waterfalldispersion.client;

import com.ronecfrost.waterfalldispersion.MistMath;
import com.ronecfrost.waterfalldispersion.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;

/** A tiny dense puff grows, moves down and outward, and fades; no world entities. */
public final class MistParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final double vx,vz,fallSpeed;
    private final float variation;
    private MistParticle(ClientLevel level,double x,double y,double z,double dx,double dy,double dz,SpriteSet sprites) {
        super(level,x,y,z);
        this.sprites=sprites;
        this.vx=dx;this.vz=dz;
        // The emitter supplies the target fall distance encoded as downward speed.
        int distance=Settings.MIST_DISTANCE.get();
        double travel=Math.min(distance,Math.max(1,distance*(0.65+random.nextDouble()*0.35)));
        lifetime=Math.max(8,Math.min(100,(int)Math.round(14+travel*3)));
        fallSpeed=travel/lifetime;
        variation=0.8f+random.nextFloat()*0.45f;
        hasPhysics=false;gravity=0;friction=1;
        xd=vx;zd=vz;yd=-fallSpeed*MistMath.descent(0);
        setColor(0.85f,0.93f,0.98f);
        quadSize=(float)MistMath.radius(0)*variation;
        setAlpha((float)MistMath.opacity(0));
        setSpriteFromAge(sprites);
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @Override public void tick(){
        if(!Settings.CLIENT.isLoaded()||!Settings.MIST.get()||Settings.MIST_DISTANCE.get()==0){remove();return;}
        double t=(double)age/lifetime;
        // Increasing horizontal displacement and slowing downward descent give a spreading cone.
        double spread=0.55+1.45*t;
        xd=vx*spread;zd=vz*spread;yd=-fallSpeed*MistMath.descent(t);
        super.tick();
        if(!isAlive())return;
        t=(double)age/lifetime;
        quadSize=(float)MistMath.radius(t)*variation;
        setAlpha((float)MistMath.opacity(t));
        setSpriteFromAge(sprites);
        // Avoid showing clouds through solid terrain or far outside the local view.
        if((age&3)==0){
            BlockPos p=BlockPos.containing(x,y,z);
            if(!level.hasChunkAt(p)){remove();return;}
            var block=level.getBlockState(p);
            // The plume now overlaps the last water blocks. Do not kill newborn
            // puffs just because they are inside the falling sheet.
            boolean inWater=block.is(net.minecraft.world.level.block.Blocks.WATER);
            if(!block.isAir()&&!(inWater&&age<=24)){remove();return;}
            var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double range=Settings.MIST_RANGE.get()+8.0;
            if(camera.distanceToSqr(x,y,z)>range*range)remove();
        }
    }
    public static final class Provider implements ParticleProvider<SimpleParticleType>{
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites){this.sprites=sprites;}
        @Override public Particle createParticle(SimpleParticleType type,ClientLevel level,double x,double y,double z,double dx,double dy,double dz){
            return new MistParticle(level,x,y,z,dx,dy,dz,sprites);
        }
    }
}
