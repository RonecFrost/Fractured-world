package com.ronecfrost.waterfalldispersion.client;

import com.ronecfrost.waterfalldispersion.MistMath;
import com.ronecfrost.waterfalldispersion.MistTypes;
import com.ronecfrost.waterfalldispersion.Settings;
import com.ronecfrost.waterfalldispersion.WaterColumns;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Client-only, bounded endpoint discovery and connected-sheet emission. */
public final class MistEmitters {
    private MistEmitters(){}
    private static final int MAX_TIPS=384, MAX_PENDING=768, DISCOVERY_PER_TICK=24;
    private static final Map<BlockPos,Tip> tips=new HashMap<>();
    private static final ArrayDeque<BlockPos> pending=new ArrayDeque<>();
    private static final Set<BlockPos> queued=new HashSet<>();
    private static final Map<BlockPos,Long> rejected=new HashMap<>();
    private static List<Group> groups=new ArrayList<>();
    private static ClientLevel world;
    private static long tick;
    private static int lastLimit=-1;
    private static boolean dirty=true;
    private static final Comparator<Tip> ORDER=Comparator.comparingLong(t->t.pos.asLong());
    private static final class Tip{
        final BlockPos pos;
        Vec3 flow=Vec3.ZERO;
        long nextCheck;
        Tip(BlockPos p){pos=p;}
    }
    private static final class Group{
        final List<Tip> members;
        final long key;
        double credit;
        long serial;
        int cursor;
        Vec3 wind=new Vec3(-1,0,0);
        Group(List<Tip> members){
            this.members=members;members.sort(ORDER);
            key=members.get(0).pos.asLong();
            credit=0;
        }
    }
    private record Active(Group group,List<Tip> visible,double rate){}
    private static boolean enabled(){
        return Settings.COMMON.isLoaded()&&Settings.CLIENT.isLoaded()&&Settings.ENABLED.get()
            &&Settings.MIST.get()&&Settings.MIST_DISTANCE.get()>0;
    }
    private static void clear(){
        tips.clear();pending.clear();queued.clear();rejected.clear();groups=new ArrayList<>();dirty=true;
    }
    private static void world(ClientLevel level){
        if(world!=level){clear();world=level;tick=0;lastLimit=-1;}
    }
    private static void enqueue(BlockPos p){
        if(tips.containsKey(p)||queued.contains(p)||pending.size()>=MAX_PENDING)return;
        Long until=rejected.get(p);
        if(until!=null&&until>tick)return;
        p=p.immutable();
        queued.add(p);pending.addLast(p);
    }
    public static void observe(Level level,BlockPos pos,FluidState state){
        if(!(level instanceof ClientLevel client)||!enabled()||!WaterColumns.falling(state))return;
        world(client);
        BlockPos end=pos;
        for(int i=0;i<5;i++){
            BlockPos below=end.below();
            if(below.getY()<level.getMinBuildHeight())return;
            var next=level.getBlockState(below);
            if(next.isAir()){enqueue(end);return;}
            if(!next.is(Blocks.WATER)||!WaterColumns.falling(next.getFluidState()))return;
            end=below;
        }
    }
    private static boolean isTip(ClientLevel level,BlockPos p){
        return p.getY()>level.getMinBuildHeight()&&p.getY()<level.getMaxBuildHeight()&&
            level.hasChunkAt(p)&&WaterColumns.falling(level.getFluidState(p))&&level.getBlockState(p.below()).isAir();
    }
    private static void discover(ClientLevel level,Vec3 camera,int limit,int range){
        for(int i=0;i<DISCOVERY_PER_TICK&&!pending.isEmpty();i++){
            BlockPos p=pending.removeFirst();queued.remove(p);
            if(tips.containsKey(p)||tips.size()>=MAX_TIPS)continue;
            double reach=range+8.0;
            if(camera.distanceToSqr(p.getX()+0.5,p.getY(),p.getZ()+0.5)>reach*reach)continue;
            if(!isTip(level,p)||!WaterColumns.atLeast(level,p,limit)){
                if(rejected.size()<2048)rejected.put(p,tick+30);
                continue;
            }
            Tip t=new Tip(p);
            t.flow=estimate(level,p,limit);
            t.nextCheck=tick+30+Math.floorMod(p.asLong(),20);
            tips.put(p,t);dirty=true;
            // Discover the complete connected sheet, not just random display-tick columns.
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=-1;dy<=1;dy++){
                if(!MistMath.adjacent(dx,dy,dz))continue;
                BlockPos n=p.offset(dx,dy,dz);
                if(!tips.containsKey(n)&&isTip(level,n))enqueue(n);
            }
        }
    }
    private static void rebuild(){
        Map<Long,Group> previous=new HashMap<>();
        for(Group g:groups)previous.put(g.key,g);
        Map<BlockPos,Tip> remaining=new HashMap<>(tips);
        ArrayList<Tip> ordered=new ArrayList<>(tips.values());ordered.sort(ORDER);
        ArrayList<Group> next=new ArrayList<>();
        for(Tip start:ordered){
            if(remaining.remove(start.pos)==null)continue;
            ArrayList<Tip> members=new ArrayList<>();
            ArrayDeque<Tip> search=new ArrayDeque<>();search.add(start);
            while(!search.isEmpty()){
                Tip t=search.removeFirst();members.add(t);
                for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=-1;dy<=1;dy++){
                    if(!MistMath.adjacent(dx,dy,dz))continue;
                    Tip n=remaining.remove(t.pos.offset(dx,dy,dz));
                    if(n!=null)search.addLast(n);
                }
            }
            Group g=new Group(members), prior=previous.get(g.key);
            if(prior!=null){g.credit=prior.credit;g.cursor=prior.cursor;g.serial=prior.serial;g.wind=prior.wind;}
            else{
                // Preserve phase if a new endpoint changes a connected group's canonical key.
                for(Group old:groups)if(old.members.stream().anyMatch(t->members.contains(t))){
                    g.credit=old.credit;g.cursor=old.cursor;g.serial=old.serial;g.wind=old.wind;break;
                }
            }
            next.add(g);
        }
        groups=next;dirty=false;
    }
    public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();ClientLevel level=mc.level;world(level);
        if(level==null||mc.player==null||!enabled()){clear();return;}
        if(mc.isPaused())return;
        tick++;
        int limit=Settings.MAX_FALL.get();
        if(limit!=lastLimit){lastLimit=limit;for(Tip t:tips.values())t.nextCheck=tick+Math.floorMod(t.pos.asLong(),10);}
        Vec3 camera=mc.gameRenderer.getMainCamera().getPosition();
        int range=Settings.MIST_RANGE.get(),density=Settings.MIST_DENSITY.get();
        if((tick%20)==0)rejected.entrySet().removeIf(e->e.getValue()<=tick);
        int rechecks=0;
        for(Iterator<Tip> it=tips.values().iterator();it.hasNext();){
            Tip t=it.next();BlockPos p=t.pos;
            double distance=camera.distanceToSqr(p.getX()+0.5,p.getY(),p.getZ()+0.5);
            if(distance>(range+12.0)*(range+12.0)||!isTip(level,p)){it.remove();dirty=true;continue;}
            if(tick>=t.nextCheck&&rechecks<16){
                rechecks++;
                if(!WaterColumns.atLeast(level,p,limit)){it.remove();dirty=true;continue;}
                t.flow=estimate(level,p,limit);t.nextCheck=tick+40;
            }
        }
        discover(level,camera,limit,range);
        if(dirty)rebuild();
        ArrayList<Active> active=new ArrayList<>();double total=0;
        for(Group g:groups){
            ArrayList<Tip> visible=new ArrayList<>();double weights=0;
            Vec3 flow=Vec3.ZERO;
            for(Tip t:g.members){
                double d=Math.sqrt(camera.distanceToSqr(t.pos.getX()+0.5,t.pos.getY(),t.pos.getZ()+0.5));
                double w=MistMath.weight(d,range);
                if(w<=0)continue;
                visible.add(t);weights+=w;flow=flow.add(t.flow.scale(w));
            }
            if(visible.isEmpty()){g.credit=0;continue;}
            if(flow.horizontalDistanceSqr()>=0.0025)g.wind=g.wind.scale(0.85).add(flow.normalize().scale(0.15));
            double rate=MistMath.groupRate(visible.size(),density,weights/visible.size());
            active.add(new Active(g,visible,rate));total+=rate;
        }
        if(active.isEmpty()||total<=0)return;
        int budget=Settings.PARTICLE_BUDGET.get();
        for(Active a:active)a.group.credit=Math.min(budget,a.group.credit+MistMath.scaledRate(a.rate,total,budget));
        // A persistent fractional-credit scheduler shares every tick proportionally.
        // Pick the highest owed group; no giant per-column bursts.
        RandomSource random=level.random;
        while(budget>0){
            Active best=null;
            for(Active a:active)if(a.group.credit>=1&&(best==null||a.group.credit>best.group.credit))best=a;
            if(best==null)break;
            Group g=best.group;g.credit-=1;budget--;
            // Spread particles over the entire sheet in a rotating order.
            Tip t=best.visible.get(Math.floorMod(g.cursor++,best.visible.size()));
            emitOne(level,g,t,random);
        }
    }
    private static Vec3 drift(Group group){
        Vec3 v=switch(Settings.DRIFT.get()){
            case FLOW->group.wind;
            case WEST->new Vec3(-1,0,0);
            case EAST->new Vec3(1,0,0);
            case NORTH->new Vec3(0,0,-1);
            case SOUTH->new Vec3(0,0,1);
            case STILL->Vec3.ZERO;
        };
        return v.scale(Settings.DRIFT_STRENGTH.get()/100.0);
    }
    private static void emitOne(ClientLevel level,Group group,Tip tip,RandomSource r){
        Vec3 wind=drift(group);BlockPos p=tip.pos;
        // Rotate through visual stages independently of column selection so a
        // waterfall whose width is a multiple of the cycle never gets striped.
        int kind=r.nextInt(10);group.serial++;
        double a=r.nextDouble()*Math.PI*2;
        double radial=Math.sqrt(r.nextDouble())*0.58;
        double x=p.getX()+0.5+Math.cos(a)*radial,z=p.getZ()+0.5+Math.sin(a)*radial;
        double y=p.getY()+1.12-r.nextDouble()*0.28;
        double lateral=0.025+r.nextDouble()*0.085;
        double dx=wind.x*0.085+Math.cos(a)*lateral,dz=wind.z*0.085+Math.sin(a)*lateral;
        if(kind<2){
            // Short upper spray, independent of the long cloud plume.
            int height=Settings.SPRAY_HEIGHT.get();
            double upper=1+r.nextDouble()*Math.max(0,height-1);
            BlockPos src=p.above((int)Math.floor(upper));
            if(!WaterColumns.falling(level.getFluidState(src)))upper=1;
            level.addParticle(ParticleTypes.SPLASH,x,p.getY()+upper,z,dx,-0.12,dz);
        }else if(kind<4){
            level.addParticle(kind==2?ParticleTypes.FALLING_WATER:ParticleTypes.SPLASH,x,y,z,dx,-0.2,dz);
        }else{
            level.addParticle(MistTypes.MIST.get(),x,y,z,dx,-0.3,dz);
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
