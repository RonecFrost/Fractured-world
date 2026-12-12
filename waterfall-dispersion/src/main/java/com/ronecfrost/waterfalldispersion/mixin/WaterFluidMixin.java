package com.ronecfrost.waterfalldispersion.mixin;
import com.ronecfrost.waterfalldispersion.client.MistEmitters;
import net.minecraft.core.BlockPos;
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
    private void waterfalldispersion$observe(Level level,BlockPos pos,FluidState state,RandomSource random,CallbackInfo ci) {
        MistEmitters.observe(level,pos,state);
    }
}
