package com.ronecfrost.fracturedworld;
import java.util.*;
import java.util.function.BiPredicate;

/** A deterministic bounded coarse connected-component map. No chunk loading. */
public final class LandmassPlanner {
    public static final int CELL=64, MAX_CELLS=2048;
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
        int large=FractureShape.unit(seed+901,0,0)<0.5?-48:48;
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
        if(cells.size()<12||FractureShape.unit(seed+902,ax,az)>=0.05)
            return new Plan(base,base,false,true,0,anchor);
        int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minZ=minX,maxZ=maxX;
        for(long k:cells){minX=Math.min(minX,x(k));maxX=Math.max(maxX,x(k));minZ=Math.min(minZ,z(k));maxZ=Math.max(maxZ,z(k));}
        boolean alongX=maxX-minX>=maxZ-minZ;
        int lineCell=alongX?Math.floorDiv(minX+maxX+1,2):Math.floorDiv(minZ+maxZ+1,2);
        Set<Long> left=new HashSet<>(),right=new HashSet<>();
        for(long k:cells)((alongX?x(k):z(k))<lineCell?left:right).add(k);
        // Reject a split that would produce more than two coarse connected pieces.
        if(left.size()<4||right.size()<4||!connected(left)||!connected(right))
            return new Plan(base,base,false,true,0,anchor);
        int second=base>=0?Math.max(-144,base-112):Math.min(144,base+112);
        return new Plan(base,second,true,alongX,lineCell*CELL,anchor);
    }
    private static boolean connected(Set<Long> set){
        Set<Long> seen=new HashSet<>();ArrayDeque<Long> q=new ArrayDeque<>();
        long first=set.iterator().next();seen.add(first);q.add(first);
        while(!q.isEmpty()){long k=q.removeFirst();for(int[] d:DIR){long n=key(x(k)+d[0],z(k)+d[1]);if(set.contains(n)&&seen.add(n))q.add(n);}}
        return seen.size()==set.size();
    }
    public static int offset(long seed,int gx,int gz){
        // Multiples of four keep biome-quart displacement aligned.
        return 4*((int)Math.floor(73*FractureShape.unit(seed+903,gx,gz))-36);
    }
    public static int satelliteOffset(long seed,int x,int z,int base){
        int delta=4*(4+(int)(FractureShape.unit(seed+904,x,z)*9));
        if(FractureShape.unit(seed+905,x,z)<0.5)delta=-delta;
        return Math.max(-176,Math.min(176,base+delta));
    }
}
