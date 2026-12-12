package com.ronecfrost.fracturedworld;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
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

/** All geography uses seed-stable samples, never loads adjacent chunks. */
public final class FractureCarver {
    private FractureCarver() {}
    private static final int OCEAN=1,BEACH=2,RIVER=4;
    private record Column(boolean cut,long deepMask,int bottom,int dryDistance,boolean outlet,int top,int offset) {}
    private static final Map<ServerLevel,LandmassPlanner> PLANNERS=new WeakHashMap<>();
    private static synchronized LandmassPlanner planner(ServerLevel level){return PLANNERS.computeIfAbsent(level,l->new LandmassPlanner(l.getSeed()));}
    private record Outlet(int ax,int az,int bx,int bz) {}
    public static void carve(WorldGenContext context,ChunkAccess chunk) {
        long seed=context.level().getSeed();
        BiomeSource source=context.generator().getBiomeSource();
        Climate.Sampler sampler=context.level().getChunkSource().randomState().sampler();
        int sea=context.generator().getSeaLevel(),min=chunk.getMinBuildHeight();
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        Map<Long,Integer> biomes=new HashMap<>();
        LandmassPlanner planner=planner(context.level());
        java.util.function.BiPredicate<Integer,Integer> land=(x,z)->(biome(source,sampler,sea,x>>2,z>>2,biomes)&OCEAN)==0;
        Map<Long,LandmassPlanner.Plan> localPlans=new HashMap<>();
        Map<Long,Double> coast=new HashMap<>();
        List<FractureShape.Satellite> satellites=new ArrayList<>();
        List<Outlet> outlets=new ArrayList<>();
        // Candidates selected from a fixed seed grid; all chunks see the same rings.
        int cell=FractureShape.SATELLITE_CELL;
        for(int gx=Math.floorDiv(x0-23,cell);gx<=Math.floorDiv(x0+38,cell);gx++)
            for(int gz=Math.floorDiv(z0-23,cell);gz<=Math.floorDiv(z0+38,cell);gz++) {
                FractureShape.Satellite s=FractureShape.candidate(seed,gx,gz);
                if(s==null) continue;
                int sx=(int)Math.round(s.x()),sz=(int)Math.round(s.z());
                double d=signedShore(source,sampler,sea,sx,sz,biomes,coast);
                if(!FractureShape.coastalCandidate(s,d)) continue;
                // Avoid fragment rings crossing a nearby river or its mouth.
                boolean nearRiver=false;
                int r=(int)Math.ceil((s.radius()+s.gap()+2)/4);
                for(int a=-r;a<=r&&!nearRiver;a++) for(int b=-r;b<=r;b++)
                    if(a*a+b*b<=r*r && (biome(source,sampler,sea,(sx>>2)+a,(sz>>2)+b,biomes)&RIVER)!=0) {nearRiver=true;break;}
                if(!nearRiver) satellites.add(s);
            }
        // For nearby river cells, project a short outlet toward the nearest ocean.
        // Only existing source water is retained, not a new sheet of water.
        for(int qx=(x0>>2)-8;qx<=(x0>>2)+11;qx++)
            for(int qz=(z0>>2)-8;qz<=(z0>>2)+11;qz++) {
                if((biome(source,sampler,sea,qx,qz,biomes)&RIVER)==0) continue;
                int best=65,bx=0,bz=0;
                for(int a=-8;a<=8;a++) for(int b=-8;b<=8;b++) {
                    int d=a*a+b*b;
                    if(d>=best) continue;
                    if((biome(source,sampler,sea,qx+a,qz+b,biomes)&OCEAN)!=0) {best=d;bx=qx+a;bz=qz+b;}
                }
                if(best<=64) outlets.add(new Outlet(qx*4+2,qz*4+2,bx*4+2,bz*4+2));
            }
        Column[] columns=new Column[256];
        for(int lx=0;lx<16;lx++) for(int lz=0;lz<16;lz++) {
            int x=x0+lx,z=z0+lz,qx=x>>2,qz=z>>2;
            int biome=biome(source,sampler,sea,qx,qz,biomes);
            boolean ocean=(biome&OCEAN)!=0,river=(biome&RIVER)!=0;
            boolean outlet=river;
            if(!ocean&&!outlet) for(Outlet o:outlets)
                if(FractureShape.segmentDistance(x,z,o.ax(),o.az(),o.bx(),o.bz())<=3.5) {outlet=true;break;}
            double shore=ocean?-1:signedShore(source,sampler,sea,x,z,biomes,coast);
            double edge=outlet?Math.max(0,shore):FractureShape.roundedShore(seed,x,z,shore);
            boolean cut=ocean||(!outlet&&edge<0);
            double islandRadius=0;
            FractureShape.Satellite fragment=null;
            if(!cut&&!outlet) for(FractureShape.Satellite s:satellites) {
                double f=FractureShape.satelliteEdge(seed,s,x,z);
                if(f>=0) {fragment=s;islandRadius=s.radius();edge=Math.min(edge,f);}
                else if(f> -s.gap()) {cut=true;break;}
                else edge=Math.min(edge,-f-s.gap());
            }
            int offset=-288;
            if(!ocean){
                // One coarse plan per 64-block land cell; fine coast slivers resolve individually.
                long planKey=key(Math.floorDiv(x,LandmassPlanner.CELL),Math.floorDiv(z,LandmassPlanner.CELL));
                LandmassPlanner.Plan plan=localPlans.computeIfAbsent(planKey,k->planner.at(Math.floorDiv(x,LandmassPlanner.CELL)*LandmassPlanner.CELL+32,Math.floorDiv(z,LandmassPlanner.CELL)*LandmassPlanner.CELL+32,land));
                offset=plan.at(x,z);
                if(plan.split()){
                    double gap=plan.gapDistance(x,z);
                    if(gap<0)cut=true;
                    edge=Math.min(edge,gap);
                }
                if(fragment!=null){
                    // All columns of one satellite use its center's parent plan.
                    // Otherwise a satellite crossing a coarse grid line could shear.
                    int fx=(int)Math.round(fragment.x()),fz=(int)Math.round(fragment.z());
                    int cx=Math.floorDiv(fx,LandmassPlanner.CELL),cz=Math.floorDiv(fz,LandmassPlanner.CELL);
                    LandmassPlanner.Plan parent=localPlans.computeIfAbsent(key(cx,cz),k->planner.at(cx*LandmassPlanner.CELL+32,cz*LandmassPlanner.CELL+32,land));
                    offset=LandmassPlanner.satelliteOffset(seed,fx,fz,parent.at(fx,fz));
                }
            }
            int surface=chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,lx,lz);
            int bottom=cut?Integer.MAX_VALUE:FractureShape.bottom(seed,x,z,Math.max(0,edge));
            int top=Integer.MAX_VALUE;
            if(!cut&&!outlet && edge<26) {
                // Bevel the original top as well as the bottom, leaving a rounded cliff shoulder.
                top=surface-FractureShape.bevel(edge);
                // The two surfaces meet in a thin rounded rim, rather than a 40-block wall.
                double round=Math.sqrt(Math.max(0,Math.min(1,edge/26.0)));
                int rimBottom=top-(int)Math.round(4+42*round);
                double blend=Math.max(0,Math.min(1,edge/26.0));
                bottom=(int)Math.round(rimBottom*(1-blend)+bottom*blend);
                bottom=Math.max(-59,Math.min(bottom,top-3));
            }
            if(!cut&&islandRadius>0) {
                bottom=Math.min(top==Integer.MAX_VALUE?surface-4:top-4,FractureShape.satelliteBottom(surface,edge,islandRadius));
            }
            if(!cut&&outlet) bottom=Math.min(bottom,sea-14);
            int dist=cut?0:(int)Math.max(0,Math.min(edge,shore));
            // Keep beaches dry even where their original biome is wide.
            if((biome&BEACH)!=0) dist=0;
            long deep=ocean?FractureShape.deepMask(seed,x,z):0L;
            columns[lx*16+lz]=new Column(cut,deep,bottom,dist,outlet,top,offset);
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
                        boolean deep=y>=-58&&y<=-8&&(c.deepMask()&(1L<<(y+58)))!=0;
                        if(!deep||state.is(Blocks.BEDROCK)||!state.getFluidState().isEmpty()||state.hasBlockEntity()) replacement=air;
                    } else if(y<c.bottom()||y>c.top()||state.is(Blocks.BEDROCK)) {
                        replacement=air;
                    } else {
                        boolean wet=!state.getFluidState().isEmpty()||state.is(Blocks.ICE)||state.is(Blocks.FROSTED_ICE);
                        if(wet && FractureShape.fluidAction(c.dryDistance(),y-c.bottom(),c.outlet(),y-sea)==FractureShape.DRAIN) {
                            if(state.hasProperty(BlockStateProperties.WATERLOGGED)&&state.getValue(BlockStateProperties.WATERLOGGED)) {
                                BlockState dry=state.setValue(BlockStateProperties.WATERLOGGED,false);
                                replacement=dry.getFluidState().isEmpty()?dry:air;
                            } else replacement=air;
                        } else if(c.outlet()&&c.dryDistance()<=8&&!state.getFluidState().isEmpty()) {
                            pos.set(x0+lx,y,z0+lz);
                            chunk.markPosForPostprocessing(pos);
                        }
                    }
                    if(replacement==null||replacement==state) continue;
                    pos.set(x0+lx,y,z0+lz);
                    if(state.hasBlockEntity()&&!replacement.is(state.getBlock())) chunk.removeBlockEntity(pos);
                    chunk.setBlockState(pos,replacement,false);
                    changed=true;
                }
            }
        }
        int[] shifts=new int[256];
        for(int i=0;i<256;i++)shifts[i]=columns[i].offset();
        VerticalRelocator.move(context,chunk,shifts);
        for(var entry:chunk.getHeightmaps())java.util.Arrays.fill(entry.getValue().getRawData(),0L);
        Heightmap.primeHeightmaps(chunk,EnumSet.allOf(Heightmap.Types.class));
        chunk.setUnsaved(true);
    }
    private static long key(int x,int z) {return ((long)x<<32)^(z&0xffffffffL);}
    private static int biome(BiomeSource source,Climate.Sampler sampler,int sea,int qx,int qz,Map<Long,Integer> cache) {
        return cache.computeIfAbsent(key(qx,qz),k->{
            Holder<Biome> b=source.getNoiseBiome(qx,sea>>2,qz,sampler);
            return (b.is(BiomeTags.IS_OCEAN)?OCEAN:0)|(b.is(BiomeTags.IS_BEACH)?BEACH:0)|(b.is(BiomeTags.IS_RIVER)?RIVER:0);
        });
    }
    private static double signedShore(BiomeSource source,Climate.Sampler sampler,int sea,int x,int z,Map<Long,Integer> biomes,Map<Long,Double> distances) {
        int gx=Math.floorDiv(x-2,4),gz=Math.floorDiv(z-2,4);
        double tx=Math.floorMod(x-2,4)/4.0,tz=Math.floorMod(z-2,4)/4.0;
        double a=node(source,sampler,sea,gx,gz,biomes,distances),b=node(source,sampler,sea,gx+1,gz,biomes,distances);
        double c=node(source,sampler,sea,gx,gz+1,biomes,distances),d=node(source,sampler,sea,gx+1,gz+1,biomes,distances);
        return (a+(b-a)*tx)*(1-tz)+(c+(d-c)*tx)*tz;
    }
    private static double node(BiomeSource source,Climate.Sampler sampler,int sea,int gx,int gz,Map<Long,Integer> biomes,Map<Long,Double> distances) {
        return distances.computeIfAbsent(key(gx,gz),k->{
            boolean ocean=(biome(source,sampler,sea,gx,gz,biomes)&OCEAN)!=0;
            // Exact nearest opposite quart cell within 48 blocks, then bounded
            // radial samples for the broad inland keel. Stop once a ring cannot improve.
            int best=145;
            for(int r=1;r<=12&&r*r<best;r++)
                for(int a=-r;a<=r;a++) for(int b=-r;b<=r;b++) {
                    if(Math.max(Math.abs(a),Math.abs(b))!=r) continue;
                    int d=a*a+b*b;
                    if(d>=best) continue;
                    if(((biome(source,sampler,sea,gx+a,gz+b,biomes)&OCEAN)!=0)!=ocean) best=d;
                }
            if(best<145) return (ocean?-1:1)*(4*Math.sqrt(best)-2);
            double far=144;
            if(!ocean) for(int r=13;r<=32;r+=2)
                for(int a=-1;a<=1;a++) for(int b=-1;b<=1;b++) {
                    if(a==0&&b==0) continue;
                    double d=4*r*Math.hypot(a,b);
                    if(d<far&&(biome(source,sampler,sea,gx+a*r,gz+b*r,biomes)&OCEAN)!=0) far=d;
                }
            return ocean?-48:far;
        });
    }
}
