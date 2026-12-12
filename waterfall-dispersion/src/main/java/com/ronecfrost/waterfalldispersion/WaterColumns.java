package com.ronecfrost.waterfalldispersion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public final class WaterColumns {
    private WaterColumns(){}
    public static boolean falling(FluidState s) {
        return s.is(Fluids.FLOWING_WATER)&&s.hasProperty(FlowingFluid.FALLING)&&s.getValue(FlowingFluid.FALLING);
    }
    public static boolean atLeast(Level level,BlockPos bottom,int count) {
        if(bottom.getY()+count-1>=level.getMaxBuildHeight()||bottom.getY()<level.getMinBuildHeight())return false;
        if(!level.hasChunkAt(bottom))return false;
        // All reads are within one horizontal chunk; no neighboring chunks are loaded.
        BlockPos.MutableBlockPos cursor=new BlockPos.MutableBlockPos();
        return FallLength.atLeast(count,offset->{
            cursor.set(bottom.getX(),bottom.getY()+offset,bottom.getZ());
            var state=level.getBlockState(cursor);
            return state.is(Blocks.WATER)&&falling(state.getFluidState());
        });
    }
}
