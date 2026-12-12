package com.ronecfrost.fracturedworld;
import java.util.*;
import java.util.function.BiPredicate;

/** A deterministic bounded coarse connected-component map. No chunk loading. */
public final class LandmassPlanner {
    public static final int CELL=64, MAX_CELLS=2048;
    public static final double SPLIT_CHANCE=0.25;
    public static final int MIN_OFFSET=-224, MAX_OFFSET=192;
    private final long seed;
    private final Map<Long,Plan> plans=new HashMap<>();
    private final Map<Long,Boolean> landCache=new HashMap<>();
    private final Plan giant;
    public record Plan(int offset,int second,boolean split,boolean alongX,int line,long id) {
        public int at(int x,int z){return split&&(alongX?x:z)>=line?second:offset;}
        public double gapDistance(int x,int z){return split?Math.abs((alongX?x:z)-line)-9:99999;}
    }
    public LandmassPlanner(long seed){
        this.seed=seed;
        int large=FractureShape.unit(seed+901,0,0)<0.5?-112:112;
        giant=new Plan(large,large,false,true,0,Long.MIN_VALUE);
    }
    private static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    private static int x(long k){return (int)(k>>32);}
    private static int z(long k){return (int)k;}
    private boolean land(int gx,int gz,BiPredicate<Integer,Integer> sample){
        return landCache.computeIfAbsent(key(gx,gz),k->{
            int ox=gx*CELL,oz=gz*CELL;
            if(sample.test(ox+32,oz+32))return true;
            for(int a:new int[]{16,48})for(int b:new int[]{16,48})if(sample.test(ox+a,oz+b))return true;
            return false;
        });
    }
    public synchronized Plan at(int bx,int bz,BiPredicate<Integer,Integer> sample){
        // Eviction cannot change a component's result: all oversized components use the same plan.
        if(plans.size()>100000||landCache.size()>180000){plans.clear();landCache.clear();}
        int gx=Math.floorDiv(bx,CELL),gz=Math.floorDiv(bz,CELL);
        if(!land(gx,gz,sample)){
            int best=Integer.MAX_VALUE;long nearest=0;
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++){
                if(a==0&&b==0||!land(gx+a,gz+b,sample))continue;
                int dx=(gx+a)*CELL+32-bx,dz=(gz+b)*CELL+32-bz;
                int d=dx*dx+dz*dz;
                // Distances in blocks exceed 999 near corners; use full range.
                if(d<best){best=d;nearest=key(gx+a,gz+b);}
            }
            if(best==Integer.MAX_VALUE)return giant;
            gx=x(nearest);gz=z(nearest);
        }
        long start=key(gx,gz);
        Plan existing=plans.get(start);if(existing!=null)return existing;
        Set<Long> visited=new HashSet<>();ArrayDeque<Long> queue=new ArrayDeque<>();
        visited.add(start);queue.add(start);
        boolean large=false;Plan known=null;
        while(!queue.isEmpty()){
            long k=queue.removeFirst();Plan p=plans.get(k);
            if(p!=null){known=p;break;}
            if(visited.size()>MAX_CELLS){large=true;break;}
            for(int[] d:DIR){
                int nx=x(k)+d[0],nz=z(k)+d[1];long n=key(nx,nz);
                if(!visited.contains(n)&&land(nx,nz,sample)){visited.add(n);queue.addLast(n);}
            }
        }
        Plan plan=known!=null?known:large?giant:make(visited);
        for(long k:visited)plans.put(k,plan);
        return plan;
    }
    private static final int[][] DIR={{1,0},{-1,0},{0,1},{0,-1}};
    private Plan make(Set<Long> cells){
        long anchor=Collections.min(cells);
        int ax=x(anchor),az=z(anchor);
        int base=offset(seed,ax,az);
        if(cells.size()<8||FractureShape.unit(seed+902,ax,az)>=SPLIT_CHANCE)
            return new Plan(base,base,false,true,0,anchor);
        int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minZ=minX,maxZ=maxX;
        for(long k:cells){minX=Math.min(minX,x(k));maxX=Math.max(maxX,x(k));minZ=Math.min(minZ,z(k));maxZ=Math.max(maxZ,z(k));}
        boolean preferX=maxX-minX>=maxZ-minZ;
        // Try central and off-center cuts on both axes. Prefer balanced,
        // connected pieces over a single arbitrary midpoint.
        boolean bestAxis=preferX;
        int bestLine=0;
        double bestScore=-1;
        for(boolean alongX:new boolean[]{preferX,!preferX}){
            int min=alongX?minX:minZ,max=alongX?maxX:maxZ;
            if(max<=min)continue;
            Set<Integer> lines=new LinkedHashSet<>();
            for(double fraction:new double[]{0.5,0.4,0.6,0.3,0.7,0.2,0.8}){
                int line=min+(int)Math.round((max-min+1)*fraction);
                if(line>min&&line<=max)lines.add(line);
            }
            for(int line:lines){
                Set<Long> left=new HashSet<>(),right=new HashSet<>();
                for(long k:cells)((alongX?x(k):z(k))<line?left:right).add(k);
                int smaller=Math.min(left.size(),right.size());
                if(smaller<4||smaller<cells.size()*0.20)continue;
                double score=smaller/(double)cells.size()+(alongX==preferX?0.025:0);
                if(score<=bestScore||!connected(left)||!connected(right))continue;
                bestScore=score;bestLine=line;bestAxis=alongX;
            }
        }
        if(bestScore<0)return new Plan(base,base,false,true,0,anchor);
        int second=oppositeOffset(seed,ax,az,base);
        return new Plan(base,second,true,bestAxis,bestLine*CELL,anchor);
    }
    public static int oppositeOffset(long seed,int gx,int gz,int base){
        // Opposite elevation bands guarantee conspicuous separation even when
        // the first half is near the middle of its allowed range.
        int magnitude=112+4*(int)(FractureShape.unit(seed+906,gx,gz)*(base>=0?29:21));
        return base>=0?-magnitude:magnitude;
    }
    private static boolean connected(Set<Long> set){
        Set<Long> seen=new HashSet<>();ArrayDeque<Long> q=new ArrayDeque<>();
        long first=set.iterator().next();seen.add(first);q.add(first);
        while(!q.isEmpty()){long k=q.removeFirst();for(int[] d:DIR){long n=key(x(k)+d[0],z(k)+d[1]);if(set.contains(n)&&seen.add(n))q.add(n);}}
        return seen.size()==set.size();
    }
    public static int offset(long seed,int gx,int gz){
        // Multiples of four keep biome-quart displacement aligned.
        double u=FractureShape.unit(seed+903,gx,gz);
        if(u<0.45)return -64-4*(int)(41*FractureShape.unit(seed+907,gx,gz));
        if(u<0.90)return 64+4*(int)(33*FractureShape.unit(seed+907,gx,gz));
        return 4*((int)(25*FractureShape.unit(seed+907,gx,gz))-12);
    }
    public static int satelliteOffset(long seed,int x,int z,int base){
        int delta=4*(8+(int)(FractureShape.unit(seed+904,x,z)*17));
        if(FractureShape.unit(seed+905,x,z)<0.5)delta=-delta;
        int target=base+delta;
        if(target<MIN_OFFSET||target>MAX_OFFSET)target=base-delta;
        return Math.max(MIN_OFFSET,Math.min(MAX_OFFSET,target));
    }
}
