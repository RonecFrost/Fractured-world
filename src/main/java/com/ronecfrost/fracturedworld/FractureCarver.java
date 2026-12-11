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
    private record Column(boolean cut, long deepMask, int bottom, int dryDistance, boolean river) {}
    public static void carve(WorldGenContext context, ChunkAccess chunk) {
        long seed=context.level().getSeed();
        BiomeSource source=context.generator().getBiomeSource();
        Climate.Sampler sampler=context.level().getChunkSource().randomState().sampler();
        int sea=context.generator().getSeaLevel();
        int min=chunk.getMinBuildHeight();
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        Map<Long,Integer> biomeCache=new HashMap<>();
        Map<Long,Integer> maskCache=new HashMap<>();
        Map<Long,Double> coastCache=new HashMap<>();
        Column[] columns=new Column[256];
        // Compute once per column, not once per Y. Quart-cell masks are global and seam-stable.
        for(int lx=0;lx<16;lx++) for(int lz=0;lz<16;lz++) {
            int x=x0+lx,z=z0+lz,qx=x>>2,qz=z>>2;
            int biome=biome(source,sampler,sea,qx,qz,biomeCache);
            boolean ocean=(biome&OCEAN)!=0, river=(biome&RIVER)!=0;
            double coast=ocean?0:smoothedCoast(source,sampler,sea,x,z,biomeCache,coastCache);
            boolean active=!river && coast<155 && FractureShape.activeCrack(seed,x,z);
            double crack=active?FractureShape.crackDistance(seed,x,z):999;
            boolean cut=ocean || (active && coast<84 && crack<FractureShape.fissureWidth(coast));
            int bottom=cut?Integer.MAX_VALUE:FractureShape.crackedBottom(seed,x,z,coast,crack,active);
            int dist=cut?0:dryDistance(seed,source,sampler,sea,qx,qz,biomeCache,maskCache);
            // Dry columns immediately beside new fine cracks even if a quart sample misses one.
            if(active && coast<84 && crack<8) dist=Math.min(dist,12);
            long deep=ocean?FractureShape.deepMask(seed,x,z):0L;
            columns[lx*16+lz]=new Column(cut,deep,bottom,dist,river);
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
                        int action=FractureShape.fluidAction(c.dryDistance(),y-c.bottom(),c.river());
                        boolean wet=!state.getFluidState().isEmpty() || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE);
                        if(wet && action==FractureShape.DRAIN) {
                            if(state.hasProperty(BlockStateProperties.WATERLOGGED)
                                && state.getValue(BlockStateProperties.WATERLOGGED)) {
                                BlockState dry=state.setValue(BlockStateProperties.WATERLOGGED,false);
                                replacement=dry.getFluidState().isEmpty()?dry:air;
                            } else replacement=air;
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
            int x=qx*4+2,z=qz*4+2;
            // Conservative coarse mask for fluid drainage only. Actual cracks are block-resolution.
            if(!FractureShape.activeCrack(seed,x,z) || FractureShape.crackDistance(seed,x,z)>6) return b;
            return coastDistance(source,sampler,sea,x,z,biomes)<90?b|CUT:b;
        });
    }
    private static int dryDistance(long seed,BiomeSource source,Climate.Sampler sampler,int sea,int qx,int qz,Map<Long,Integer> biomes,Map<Long,Integer> masks) {
        // Chebyshev rings: 20-block river buffer, 32-block general buffer. No solid plugs.
        for(int r=0;r<=8;r++) {
            for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r) continue;
                if((mask(seed,source,sampler,sea,qx+dx,qz+dz,biomes,masks)&(OCEAN|BEACH|CUT))!=0) return r*4;
            }
        }
        return 36;
    }
    // Interpolate between globally aligned sample points to remove the stair-step
    // artifacts caused by the old eight-block radial distance estimates.
    private static double smoothedCoast(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,
            Map<Long,Integer> biomes,Map<Long,Double> distances) {
        int gx=Math.floorDiv(x,4),gz=Math.floorDiv(z,4);
        double tx=Math.floorMod(x,4)/4.0,tz=Math.floorMod(z,4)/4.0;
        double a=coastNode(source,sampler,sea,gx,gz,biomes,distances);
        double b=coastNode(source,sampler,sea,gx+1,gz,biomes,distances);
        double c=coastNode(source,sampler,sea,gx,gz+1,biomes,distances);
        double d=coastNode(source,sampler,sea,gx+1,gz+1,biomes,distances);
        return (a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz;
    }
    private static double coastNode(BiomeSource source,Climate.Sampler sampler,int sea,int gx,int gz,
            Map<Long,Integer> biomes,Map<Long,Double> distances) {
        return distances.computeIfAbsent(key(gx,gz),k->coastDistance(source,sampler,sea,gx*4,gz*4,biomes));
    }
    private static double coastDistance(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,Map<Long,Integer> cache) {
        if((biome(source,sampler,sea,x>>2,z>>2,cache)&OCEAN)!=0) return 0;
        double best=144;
        for(int d=4;d<=128;d+=4) {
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
