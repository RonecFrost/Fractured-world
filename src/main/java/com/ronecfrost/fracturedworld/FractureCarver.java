package com.ronecfrost.fracturedworld;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.Heightmap;

/** Seed-only coastal masks; never loads another chunk. All changes before initial lighting. */
public final class FractureCarver {
    private FractureCarver() {}
    private static final int OCEAN=1, BEACH=2, RIVER=4, CUT=8;
    private record Column(boolean cut, long deepMask, int bottom, int dryDistance) {}
    public static void carve(WorldGenContext context, ChunkAccess chunk) {
        long seed=context.level().getSeed();
        BiomeSource source=context.generator().getBiomeSource();
        Climate.Sampler sampler=context.level().getChunkSource().randomState().sampler();
        int sea=context.generator().getSeaLevel();
        int min=chunk.getMinBuildHeight();
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        Map<Long,Integer> biomeCache=new HashMap<>();
        Map<Long,Integer> maskCache=new HashMap<>();
        Column[] columns=new Column[256];
        // Compute once per column, not once per Y. Quart-cell masks are global and seam-stable.
        for(int lx=0;lx<16;lx++) for(int lz=0;lz<16;lz++) {
            int x=x0+lx,z=z0+lz,qx=x>>2,qz=z>>2;
            int mask=mask(seed,source,sampler,sea,qx,qz,biomeCache,maskCache);
            boolean cut=(mask&(OCEAN|CUT))!=0;
            int bottom=cut?Integer.MAX_VALUE:FractureShape.bottom(seed,x,z,coastDistance(source,sampler,sea,x,z,biomeCache));
            int dist=cut?0:dryDistance(seed,source,sampler,sea,qx,qz,biomeCache,maskCache);
            long deep=(mask&OCEAN)!=0?FractureShape.deepMask(seed,x,z):0L;
            columns[lx*16+lz]=new Column(cut,deep,bottom,dist);
        }
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        BlockState air=Blocks.AIR.defaultBlockState();
        boolean changed=false;
        LevelChunkSection[] sections=chunk.getSections();
        for(int s=0;s<sections.length;s++) {
            LevelChunkSection section=sections[s];
            if(section.hasOnlyAir()) continue;
            int baseY=min+s*16;
            for(int lx=0;lx<16;lx++) for(int lz=0;lz<16;lz++) {
                Column c=columns[lx*16+lz];
                for(int ly=0;ly<16;ly++) {
                    int y=baseY+ly;
                    BlockState state=section.getBlockState(lx,ly,lz);
                    if(state.isAir()) continue;
                    BlockState replacement=null;
                    if(c.cut()) {
                        boolean deep=y>=-58 && y<=-8 && (c.deepMask()&(1L<<(y+58)))!=0;
                        if(!deep || state.is(Blocks.BEDROCK) || !state.getFluidState().isEmpty() || state.hasBlockEntity())
                            replacement=air;
                    } else if(y<c.bottom() || state.is(Blocks.BEDROCK)) {
                        replacement=air;
                    } else {
                        int action=FractureShape.fluidAction(c.dryDistance(),y-c.bottom());
                        boolean wet=!state.getFluidState().isEmpty() || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE);
                        if(wet && action==FractureShape.DRAIN) {
                            if(state.hasProperty(BlockStateProperties.WATERLOGGED)
                                && state.getValue(BlockStateProperties.WATERLOGGED)) {
                                BlockState dry=state.setValue(BlockStateProperties.WATERLOGGED,false);
                                replacement=dry.getFluidState().isEmpty()?dry:air;
                            } else replacement=air;
                        } else if(wet && action==FractureShape.SEAL) {
                            // Solid, non-falling natural plugs stop exposed aquifers and river mouths.
                            replacement=(y<0?Blocks.DEEPSLATE:y>=sea-12&&y<=sea+4?Blocks.CLAY:Blocks.STONE).defaultBlockState();
                        }
                    }
                    if(replacement==null || replacement==state) continue;
                    pos.set(x0+lx,y,z0+lz);
                    if(state.hasBlockEntity() && !replacement.is(state.getBlock())) chunk.removeBlockEntity(pos);
                    chunk.setBlockState(pos,replacement,false);
                    changed=true;
                }
            }
        }
        if(changed) {
            Heightmap.primeHeightmaps(chunk,EnumSet.allOf(Heightmap.Types.class));
            chunk.setUnsaved(true);
        }
    }
    private static long key(int x,int z) {return ((long)x<<32)^(z&0xffffffffL);}
    private static int biome(BiomeSource source,Climate.Sampler sampler,int sea,int qx,int qz,Map<Long,Integer> cache) {
        return cache.computeIfAbsent(key(qx,qz),k->{
            Holder<Biome> b=source.getNoiseBiome(qx,sea>>2,qz,sampler);
            return (b.is(BiomeTags.IS_OCEAN)?OCEAN:0)|(b.is(BiomeTags.IS_BEACH)?BEACH:0)|(b.is(BiomeTags.IS_RIVER)?RIVER:0);
        });
    }
    private static int mask(long seed,BiomeSource source,Climate.Sampler sampler,int sea,int qx,int qz,Map<Long,Integer> biomes,Map<Long,Integer> masks) {
        return masks.computeIfAbsent(key(qx,qz),k->{
            int b=biome(source,sampler,sea,qx,qz,biomes);
            if((b&(OCEAN|BEACH|RIVER))!=0) return b;
            // Cheap rejection avoids the coastal search in most columns.
            int x=qx*4+2,z=qz*4+2;
            if(Math.abs(FractureShape.noise(seed+201,x,z,96)-0.5)>=0.025 ||
               FractureShape.noise(seed+202,x,z,256)<=0.64) return b;
            return FractureShape.fissure(seed,x,z,coastDistance(source,sampler,sea,x,z,biomes),false)?b|CUT:b;
        });
    }
    private static int dryDistance(long seed,BiomeSource source,Climate.Sampler sampler,int sea,int qx,int qz,Map<Long,Integer> biomes,Map<Long,Integer> masks) {
        // Chebyshev rings: every column in a dry quart cell is drained; 20-block buffer, then 12-block seal.
        for(int r=0;r<=8;r++) {
            for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r) continue;
                if((mask(seed,source,sampler,sea,qx+dx,qz+dz,biomes,masks)&(OCEAN|BEACH|CUT))!=0) return r*4;
            }
        }
        return 36;
    }
    private static double coastDistance(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,Map<Long,Integer> cache) {
        double best=144;
        for(int d=8;d<=128;d+=8) {
            if(d>=best) break;
            for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
                if(dx==0&&dz==0) continue;
                double distance=d*Math.hypot(dx,dz);
                if(distance>=best) continue;
                if((biome(source,sampler,sea,(x+dx*d)>>2,(z+dz*d)>>2,cache)&OCEAN)!=0) best=distance;
            }
        }
        return best;
    }
}
