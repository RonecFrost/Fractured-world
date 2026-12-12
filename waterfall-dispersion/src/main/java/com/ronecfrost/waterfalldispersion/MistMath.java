package com.ronecfrost.waterfalldispersion;
/** Pure plume profile and distance LOD for independent tests. */
public final class MistMath {
    private MistMath(){}
    public static double clamp(double x){return Math.max(0,Math.min(1,x));}
    public static double radius(double t){t=clamp(t);return 0.22+1.10*t*t;}
    public static double opacity(double t){t=clamp(t);return Math.min(1,0.7+3*t)*0.73*Math.pow(1-t,1.5);}
    public static double descent(double t){return 1.55-1.10*clamp(t);}
    public static int interval(double distance,int range){
        if(distance>range)return 0;
        if(distance<=range*0.45)return 1;
        if(distance<=range*0.75)return 2;
        return 4;
    }
    public static int emission(int density,int interval){
        return interval==0?0:Math.max(2,(4+4*density)/(interval==4?2:1));
    }
    /** Smooth distance LOD. No synchronized every-N-tick bursts. */
    public static double weight(double distance,int range) {
        if(range<=0)return 0;
        double t=clamp((distance/range-0.35)/0.65);
        return 1-t*t*(3-2*t);
    }
    public static double groupRate(int width,int density,double meanWeight) {
        if(width<=0)return 0;
        // A broad sheet shares a plume budget rather than requesting a full burst per block.
        return (5+4*density)*Math.pow(width,0.72)*clamp(meanWeight);
    }
    public static double scaledRate(double rate,double total,int budget) {
        return total>budget?rate*budget/total:rate;
    }
    public static boolean adjacent(int dx,int dy,int dz) {
        return Math.abs(dx)<=1&&Math.abs(dz)<=1&&Math.abs(dy)<=1&&
            (dx!=0||dz!=0);
    }
}
