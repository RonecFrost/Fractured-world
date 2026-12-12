package com.ronecfrost.waterfalldispersion.mixin;
import com.ronecfrost.waterfalldispersion.Settings;
import com.ronecfrost.waterfalldispersion.WaterColumns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WaterFluid.class)
public abstract class WaterFluidMixin {
    @Inject(method="animateTick",at=@At("TAIL"))
    private void waterfalldispersion$mist(Level level,BlockPos pos,FluidState state,RandomSource random,CallbackInfo ci) {
        // Vanilla invokes this for nearby random display ticks only; no ticking entities.
        if(!level.isClientSide||!Settings.CLIENT.isLoaded()||!Settings.COMMON.isLoaded()||
                !Settings.ENABLED.get()||!Settings.MIST.get()||!WaterColumns.falling(state)||
                !level.getBlockState(pos.below()).isAir())return;
        int density=Settings.MIST_DENSITY.get(),distance=Settings.MIST_DISTANCE.get();
        if(distance==0||random.nextInt(5-density)!=0||!WaterColumns.atLeast(level,pos,Settings.MAX_FALL.get()))return;
        // Tiny droplets at the tip, occasional diffuse clouds farther down the open column.
        for(int i=0;i<density;i++) {
            double fall=i==0?0.4:Math.pow(random.nextDouble(),1.6)*distance;
            int dy=(int)Math.ceil(fall);
            if(pos.getY()-dy<level.getMinBuildHeight())continue;
            boolean clear=true;
            for(int d=1;d<=dy;d++)if(!level.getBlockState(pos.below(d)).isAir()){clear=false;break;}
            if(!clear)continue;
            double spread=0.38+fall*0.035;
            double x=pos.getX()+0.5+(random.nextDouble()-0.5)*spread;
            double z=pos.getZ()+0.5+(random.nextDouble()-0.5)*spread;
            double y=pos.getY()+0.1-fall;
            level.addParticle(i==0?ParticleTypes.SPLASH:ParticleTypes.CLOUD,x,y,z,
                (random.nextDouble()-0.5)*0.08,-0.025,(random.nextDouble()-0.5)*0.08);
        }
    }
}
