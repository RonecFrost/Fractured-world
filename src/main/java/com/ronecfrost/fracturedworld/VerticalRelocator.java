package com.ronecfrost.fracturedworld;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.ticks.ProtoChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import com.ronecfrost.fracturedworld.mixin.ProtoChunkTicksAccess;

/** Moves already-carved source columns before lighting. X/Z never change. */
public final class VerticalRelocator {
    private VerticalRelocator(){}
    private static int offset(int[] shifts,BlockPos p){return shifts[(p.getX()&15)*16+(p.getZ()&15)];}
    private static boolean in(ChunkAccess chunk,int y){return y>=chunk.getMinBuildHeight()&&y<chunk.getMaxBuildHeight();}
    public static void move(WorldGenContext context,ChunkAccess chunk,int[] shifts){
        int min=chunk.getMinBuildHeight(),max=chunk.getMaxBuildHeight();
        int x0=chunk.getPos().getMinBlockX(),z0=chunk.getPos().getMinBlockZ();
        Map<BlockPos,CompoundTag> entities=new HashMap<>();
        for(BlockPos p:new ArrayList<>(chunk.getBlockEntitiesPos())){
            if(!chunk.getBlockState(p).hasBlockEntity()){chunk.removeBlockEntity(p);continue;}
            CompoundTag tag=chunk.getBlockEntityNbtForSaving(p,context.level().registryAccess());
            BlockPos target=p.above(offset(shifts,p));
            if(tag!=null&&in(chunk,target.getY())){
                tag=tag.copy();tag.putInt("x",target.getX());tag.putInt("y",target.getY());tag.putInt("z",target.getZ());entities.put(target,tag);
            }
            chunk.removeBlockEntity(p);
        }
        List<BlockPos> posts=new ArrayList<>();
        var lists=chunk.getPostProcessing();
        for(int i=0;i<lists.length;i++){
            var list=lists[i];if(list==null)continue;
            for(int n=0;n<list.size();n++){
                BlockPos p=ProtoChunk.unpackOffsetCoordinates(list.getShort(n),chunk.getSectionYFromSectionIndex(i),chunk.getPos());
                if(!chunk.getBlockState(p).isAir()){
                    BlockPos target=p.above(offset(shifts,p));if(in(chunk,target.getY()))posts.add(target);
                }
            }
            list.clear();
        }
        var sections=chunk.getSections();
        int low=sections.length,high=-1;
        for(int i=0;i<sections.length;i++)if(!sections[i].hasOnlyAir()){low=Math.min(low,i);high=i;}
        int from=min+low*16,to=Math.min(max,min+(high+1)*16);
        BlockState air=Blocks.AIR.defaultBlockState();
        BlockState[] states=new BlockState[Math.max(0,to-from)];
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        for(int lx=0;lx<16;lx++)for(int lz=0;lz<16;lz++){
            int dy=shifts[lx*16+lz];if(dy==0)continue;
            for(int y=from;y<to;y++)states[y-from]=chunk.getBlockState(pos.set(x0+lx,y,z0+lz));
            for(int y=from;y<to;y++)if(!states[y-from].isAir())chunk.setBlockState(pos.set(x0+lx,y,z0+lz),air,false);
            for(int y=from;y<to;y++){
                BlockState state=states[y-from];int dest=y+dy;
                if(!state.isAir()&&in(chunk,dest))chunk.setBlockState(pos.set(x0+lx,dest,z0+lz),state,false);
            }
        }
        for(var e:entities.entrySet())if(chunk.getBlockState(e.getKey()).hasBlockEntity())chunk.setBlockEntityNbt(e.getValue());
        for(BlockPos p:posts)if(!chunk.getBlockState(p).isAir())chunk.markPosForPostprocessing(p);
        if(chunk.getBlockTicks() instanceof ProtoChunkTicks<?> ticks)shiftTicks(ticks,chunk,shifts,false);
        if(chunk.getFluidTicks() instanceof ProtoChunkTicks<?> ticks)shiftTicks(ticks,chunk,shifts,true);
        if(chunk instanceof ProtoChunk proto){
            proto.getEntities().removeIf(tag->!shiftEntity(tag,chunk,shifts));
        }
        // Use source biome resolver at original altitude for each biome quart.
        var source=context.generator().getBiomeSource();
        var sampler=context.level().getChunkSource().randomState().sampler();
        chunk.fillBiomesFromNoise((qx,qy,qz,s)->source.getNoiseBiome(qx,qy-shifts[((qx*4+2)&15)*16+((qz*4+2)&15)]/4,qz,s),sampler);
    }
    @SuppressWarnings("unchecked")
    private static <T> void shiftTicks(ProtoChunkTicks<T> ticks,ChunkAccess chunk,int[] shifts,boolean fluid){
        ProtoChunkTicksAccess<T> access=(ProtoChunkTicksAccess<T>)(Object)ticks;
        List<SavedTick<T>> old=new ArrayList<>(ticks.scheduledTicks());
        access.fracturedworld$ticks().clear();access.fracturedworld$positions().clear();
        for(SavedTick<T> t:old){
            BlockPos target=t.pos().above(offset(shifts,t.pos()));
            if(!in(chunk,target.getY()))continue;
            BlockState state=chunk.getBlockState(target);
            if(fluid?state.getFluidState().getType()!=t.type():state.getBlock()!=t.type())continue;
            access.fracturedworld$schedule(new SavedTick<>(t.type(),target,t.delay(),t.priority()));
        }
    }
    private static boolean shiftEntity(CompoundTag tag,ChunkAccess chunk,int[] shifts){
        ListTag p=tag.getList("Pos",Tag.TAG_DOUBLE);if(p.size()!=3)return true;
        BlockPos src=BlockPos.containing(p.getDouble(0),p.getDouble(1),p.getDouble(2));
        int dy=offset(shifts,src);
        double y=p.getDouble(1)+dy;
        if(!in(chunk,(int)Math.floor(y)))return false;
        p.set(1,DoubleTag.valueOf(y));tag.put("Pos",p);
        if(tag.contains("TileY",Tag.TAG_INT))tag.putInt("TileY",tag.getInt("TileY")+dy);
        if(tag.contains("Passengers",Tag.TAG_LIST)){
            ListTag passengers=tag.getList("Passengers",Tag.TAG_COMPOUND);
            for(int i=passengers.size()-1;i>=0;i--)if(!shiftEntity(passengers.getCompound(i),chunk,shifts))passengers.remove(i);
        }
        return true;
    }
}
