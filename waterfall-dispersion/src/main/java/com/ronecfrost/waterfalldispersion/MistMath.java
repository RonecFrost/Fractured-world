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
}
