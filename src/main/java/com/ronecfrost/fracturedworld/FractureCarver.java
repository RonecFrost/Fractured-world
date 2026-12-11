package com.ronecfrost.fracturedworld;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.Heightmap;

/** Operates on populated source chunks in place. Does not request adjacent chunks. */
public final class FractureCarver {
    private FractureCarver() {}
    public static void carve(WorldGenContext context, ChunkAccess chunk) {
        long seed=context.level().getSeed();
        BiomeSource source=context.generator().getBiomeSource();
        Climate.Sampler sampler=context.level().getChunkSource().randomState().sampler();
        int sea=context.generator().getSeaLevel();
        Map<Long,Boolean> oceanCache=new HashMap<>();
        int min=chunk.getMinBuildHeight();
        int max=Math.min(chunk.getMaxBuildHeight(),min+16*(chunk.getHighestFilledSectionIndex()+1));
        if(max<=min) return;
        int x0=chunk.getPos().getMinBlockX(), z0=chunk.getPos().getMinBlockZ();
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        BlockState air=Blocks.AIR.defaultBlockState();
        boolean changed=false;
        for(int x=x0;x<x0+16;x++) for(int z=z0;z<z0+16;z++) {
            boolean ocean=ocean(source,sampler,sea,x,z,oceanCache);
            int bottom=ocean?Integer.MAX_VALUE:FractureShape.bottom(seed,x,z,coastDistance(source,sampler,sea,x,z,oceanCache));
            for(int y=min;y<max;y++) {
                // Ocean remnants retain only underground source material, never ocean water.
                boolean deep=ocean && FractureShape.deep(seed,x,y,z);
                if(!ocean && y>=bottom && y>=-59) continue;
                pos.set(x,y,z);
                BlockState state=chunk.getBlockState(pos);
                if(state.isAir()) continue;
                if(deep && !state.is(Blocks.BEDROCK) && state.getFluidState().isEmpty() && !state.hasBlockEntity()) continue;
                if(state.hasBlockEntity()) chunk.removeBlockEntity(pos);
                chunk.setBlockState(pos,air,false);
                changed=true;
            }
        }
        if(changed) {
            Heightmap.primeHeightmaps(chunk,EnumSet.allOf(Heightmap.Types.class));
            chunk.setUnsaved(true);
        }
    }
    private static boolean ocean(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,Map<Long,Boolean> cache) {
        int qx=x>>2,qz=z>>2;
        long key=((long)qx<<32) ^ (qz&0xffffffffL);
        return cache.computeIfAbsent(key,k->source.getNoiseBiome(qx,sea>>2,qz,sampler).is(BiomeTags.IS_OCEAN));
    }
    private static double coastDistance(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,Map<Long,Boolean> cache) {
        // Bounded regional sampling, independent of neighbor chunk availability.
        double best=144;
        for(int d=8;d<=128;d+=8) {
            if(d>=best) break;
            for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
                if(dx==0 && dz==0) continue;
                double distance=d*Math.hypot(dx,dz);
                if(distance>=best) continue;
                if(ocean(source,sampler,sea,x+dx*d,z+dz*d,cache)) best=distance;
            }
        }
        return best;
    }
}
