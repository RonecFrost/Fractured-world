package com.ronecfrost.fracturedworld;
import java.util.function.BiPredicate;
public final class LandmassPlannerTest {
    public static void run(){
        BiPredicate<Integer,Integer> land=(x,z)->x>=0&&x<512&&z>=0&&z<512;
        int splits=0,positive=0,negative=0,high=0,low=0;
        for(long seed=0;seed<500;seed++){
            LandmassPlanner a=new LandmassPlanner(seed),b=new LandmassPlanner(seed);
            var first=a.at(32,32,land);var last=a.at(480,480,land);
            if(!first.equals(last)||!last.equals(b.at(480,480,land))||!first.equals(b.at(32,32,land)))throw new AssertionError("Component changes with generation order");
            if(first.offset()>0)positive++;if(first.offset()<0)negative++;
            if(first.offset()>=128)high++;if(first.offset()<=-128)low++;
            if(first.offset()<LandmassPlanner.MIN_OFFSET||first.offset()>LandmassPlanner.MAX_OFFSET||first.offset()%4!=0)throw new AssertionError("Invalid offset");
            for(int base:new int[]{-224,-64,0,64,192}){
                int satellite=LandmassPlanner.satelliteOffset(seed,123,-456,base);
                if(satellite<LandmassPlanner.MIN_OFFSET||satellite>LandmassPlanner.MAX_OFFSET||Math.abs(satellite-base)<32)throw new AssertionError("Satellite variance");
            }
            if(first.split()){splits++;if(Math.abs(first.offset()-first.second())<112||first.gapDistance(first.line(),first.line())>=0)throw new AssertionError("Invalid split");}
        }
        if(splits<90||splits>160||positive<150||negative<150||high<50||low<50)throw new AssertionError("Unexpected offset distribution "+splits);
        LandmassPlanner a=new LandmassPlanner(4);
        var p=a.at(0,0,(x,z)->true);var q=a.at(100000,100000,(x,z)->true);
        if(!p.equals(q)||p.split())throw new AssertionError("Oversized fallback inconsistent");
        System.out.println("Landmass tests passed: "+splits+"/500 split candidates; "+positive+" raised, "+negative+" lowered");
    }
}
