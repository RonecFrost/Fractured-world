package com.ronecfrost.waterfalldispersion.client;
import com.ronecfrost.waterfalldispersion.MistMath;
import com.ronecfrost.waterfalldispersion.MistTypes;
import com.ronecfrost.waterfalldispersion.Settings;
import com.ronecfrost.waterfalldispersion.WaterColumns;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Local client-only tip cache. Discovery uses existing display ticks, emission is regular. */
public final class MistEmitters {
    private MistEmitters(){}
    private static final int MAX_TIPS=384;
    private static final Map<BlockPos,Tip> tips=new HashMap<>();
    private static ClientLevel world;
    private static long tick;
    private static int lastLimit=-1;
    private static final class Tip{
        final BlockPos pos;
        Vec3 flow=Vec3.ZERO;
        long checked=-100;
        Tip(BlockPos p){pos=p;}
    }
    private static boolean enabled(){
        return Settings.COMMON.isLoaded()&&Settings.CLIENT.isLoaded()&&Settings.ENABLED.get()&&Settings.MIST.get()&&Settings.MIST_DISTANCE.get()>0;
    }
    private static void world(ClientLevel level){
        if(world!=level){tips.clear();world=level;tick=0;lastLimit=-1;}
    }
    public static void observe(Level level,BlockPos pos,FluidState state){
        if(!(level instanceof ClientLevel client)||!enabled()||!WaterColumns.falling(state))return;
        world(client);
        // Discover a tip from nearby falling blocks too, improving detection of narrow falls.
        BlockPos end=pos;
        for(int i=0;i<5;i++){
            BlockPos below=end.below();
            if(below.getY()<level.getMinBuildHeight())return;
            var next=level.getBlockState(below);
            if(next.isAir()){
                BlockPos key=end.immutable();
                if(tips.containsKey(key)||tips.size()>=MAX_TIPS)return;
                if(WaterColumns.atLeast(level,end,Settings.MAX_FALL.get()))tips.put(key,new Tip(key));
                return;
            }
            if(!next.is(Blocks.WATER)||!WaterColumns.falling(next.getFluidState()))return;
            end=below;
        }
    }
    public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        ClientLevel level=mc.level;
        world(level);
        if(level==null||mc.player==null||!enabled()){tips.clear();return;}
        if(mc.isPaused())return;
        tick++;
        int limit=Settings.MAX_FALL.get();
        if(limit!=lastLimit){lastLimit=limit;for(Tip t:tips.values())t.checked=-100;}
        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        int range=Settings.MIST_RANGE.get(),density=Settings.MIST_DENSITY.get();
        double rangeSq=(double)range*range;
        ArrayList<Tip> ready=new ArrayList<>();
        for(Iterator<Tip> it=tips.values().iterator();it.hasNext();){
            Tip t=it.next();BlockPos p=t.pos;
            double distance=camera.distanceToSqr(p.getX()+0.5,p.getY(),p.getZ()+0.5);
            if(distance>(range+12.0)*(range+12.0)||!level.hasChunkAt(p)||
                    !WaterColumns.falling(level.getFluidState(p))||!level.getBlockState(p.below()).isAir()){it.remove();continue;}
            if(tick-t.checked>=30){
                if(!WaterColumns.atLeast(level,p,limit)){it.remove();continue;}
                t.flow=estimate(level,p,limit);
                t.checked=tick;
            }
            if(distance>rangeSq)continue;
            int interval=MistMath.interval(Math.sqrt(distance),range);
            if(interval>0&&Math.floorMod(tick+p.asLong(),interval)==0)ready.add(t);
        }
        ready.sort(Comparator.comparingDouble(t->camera.distanceToSqr(t.pos.getX()+0.5,t.pos.getY(),t.pos.getZ()+0.5)));
        int budget=Settings.PARTICLE_BUDGET.get();
        // Fair round-robin among visible tips; near emitters already receive higher tick frequency.
        if(ready.isEmpty())return;
        int start=(int)(tick%ready.size());
        RandomSource r=level.random;
        for(int i=0;i<ready.size()&&budget>0;i++){
            Tip t=ready.get((start+i)%ready.size());
            int interval=MistMath.interval(Math.sqrt(camera.distanceToSqr(t.pos.getX()+0.5,t.pos.getY(),t.pos.getZ()+0.5)),range);
            int count=Math.min(budget,MistMath.emission(density,interval));
            emit(level,t,r,count);
            budget-=count;
        }
    }
    private static Vec3 drift(Tip tip){
        Vec3 v=switch(Settings.DRIFT.get()){
            case FLOW->tip.flow;
            case WEST->new Vec3(-1,0,0);
            case EAST->new Vec3(1,0,0);
            case NORTH->new Vec3(0,0,-1);
            case SOUTH->new Vec3(0,0,1);
            case STILL->Vec3.ZERO;
        };
        return v.scale(Settings.DRIFT_STRENGTH.get()/100.0);
    }
    private static void emit(ClientLevel level,Tip tip,RandomSource r,int count){
        Vec3 wind=drift(tip);BlockPos p=tip.pos;
        int spray=Math.max(1,count/3);
        for(int i=0;i<count;i++){
            double a=r.nextDouble()*Math.PI*2;
            double radial=Math.sqrt(r.nextDouble())*0.48;
            double x=p.getX()+0.5+Math.cos(a)*radial,z=p.getZ()+0.5+Math.sin(a)*radial;
            double y=p.getY()+0.12-r.nextDouble()*0.25;
            double lateral=0.025+r.nextDouble()*0.085;
            double dx=wind.x*0.085+Math.cos(a)*lateral,dz=wind.z*0.085+Math.sin(a)*lateral;
            if(i<spray){
                // Real vanilla water spray mixed with falling droplets near the cut.
                level.addParticle(i%3==0?ParticleTypes.FALLING_WATER:ParticleTypes.SPLASH,
                    x,y,z,dx,-0.18-r.nextDouble()*0.12,dz);
            }else{
                level.addParticle(MistTypes.MIST.get(),x,y,z,dx,-0.3,dz);
            }
        }
    }
    private static Vec3 estimate(ClientLevel level,BlockPos bottom,int limit){
        BlockPos top=bottom.above(limit);
        // The top is usually the last non-falling fluid feeding the column.
        // Avoid neighbor reads if they would cross an unloaded chunk.
        Vec3 sum=Vec3.ZERO;
        for(int dy=0;dy<=2;dy++){
            BlockPos p=top.above(dy);
            if(p.getY()>=level.getMaxBuildHeight())break;
            if(!level.hasChunkAt(p)||!level.hasChunkAt(p.east())||!level.hasChunkAt(p.west())||
                !level.hasChunkAt(p.north())||!level.hasChunkAt(p.south()))continue;
            FluidState fluid=level.getFluidState(p);
            if(fluid.is(FluidTags.WATER)){
                Vec3 flow=fluid.getFlow(level,p);
                sum=sum.add(flow.x,0,flow.z);
            }
            // Neighboring upstream water is also a useful hint for source blocks with zero flow.
            if(sum.horizontalDistanceSqr()<0.0025){
                for(Direction d:Direction.Plane.HORIZONTAL){
                    BlockPos n=p.relative(d);
                    FluidState neighbor=level.getFluidState(n);
                    if(neighbor.is(FluidTags.WATER)&&!WaterColumns.falling(neighbor)){
                        double weight=neighbor.isSource()?2:1;
                        sum=sum.add(-d.getStepX()*weight,0,-d.getStepZ()*weight);
                    }
                }
            }
            if(sum.horizontalDistanceSqr()>=0.0025)return sum.normalize();
        }
        return new Vec3(-1,0,0);
    }
}
