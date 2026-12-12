package com.ronecfrost.waterfalldispersion;
public final class MistMathTest {
    public static void main(String[] args){
        if(MistMath.radius(1)<=MistMath.radius(0)||MistMath.opacity(1)!=0||
                MistMath.opacity(0.7)>=MistMath.opacity(0.1))throw new AssertionError("Bad plume fade");
        if(MistMath.descent(0)<=MistMath.descent(1))throw new AssertionError("Bad descent");
        if(MistMath.interval(33,32)!=0||MistMath.interval(1,32)!=1||
                MistMath.interval(30,32)!=4||MistMath.emission(3,1)<=MistMath.emission(1,1)||
                MistMath.emission(3,4)>=MistMath.emission(3,1))throw new AssertionError("Bad LOD");
        System.out.println("Mist profile and LOD tests passed");
    }
}
