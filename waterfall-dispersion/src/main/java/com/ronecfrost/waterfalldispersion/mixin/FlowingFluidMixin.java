package com.ronecfrost.waterfalldispersion.mixin;
import com.ronecfrost.waterfalldispersion.Settings;
import com.ronecfrost.waterfalldispersion.WaterColumns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method="spreadTo",at=@At("HEAD"),cancellable=true)
    private void waterfalldispersion$limit(LevelAccessor access,BlockPos target,BlockState targetState,
            Direction direction,FluidState incoming,CallbackInfo ci) {
        if(direction!=Direction.DOWN||!WaterColumns.falling(incoming)||!(access instanceof Level level)||level.isClientSide)return;
        if(!Settings.COMMON.isLoaded()||!Settings.ENABLED.get())return;
        if(WaterColumns.atLeast(level,target.above(),Settings.MAX_FALL.get()))ci.cancel();
    }
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void waterfalldispersion$clean(Level level,BlockPos pos,FluidState state,CallbackInfo ci) {
        if(level.isClientSide||!WaterColumns.falling(state)||!Settings.COMMON.isLoaded()||
                !Settings.ENABLED.get()||!Settings.CLEAN_ACTIVE_TAILS.get())return;
        if(level.getBlockState(pos).is(Blocks.WATER)&&WaterColumns.atLeast(level,pos,Settings.MAX_FALL.get()+1)) {
            // Only a non-source falling water block; vanilla neighbor updates drain its tail.
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
            ci.cancel();
        }
    }
}
