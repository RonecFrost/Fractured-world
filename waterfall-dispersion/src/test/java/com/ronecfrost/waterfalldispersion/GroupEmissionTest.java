package com.ronecfrost.waterfalldispersion;
public final class GroupEmissionTest {
    public static void main(String[] args){
        if(!MistMath.adjacent(1,1,0)||!MistMath.adjacent(1,0,1)||
            MistMath.adjacent(2,0,0)||MistMath.adjacent(0,1,0))throw new AssertionError("Bad connection");
        if(MistMath.weight(0,32)!=1||MistMath.weight(32,32)!=0||
            MistMath.weight(20,32)<=MistMath.weight(28,32))throw new AssertionError("Bad LOD");
        double a=MistMath.groupRate(1,2,1),b=MistMath.groupRate(16,2,1);
        if(!(b>a&&b<a*16))throw new AssertionError("Group must share rate");
        double ra=MistMath.scaledRate(a,a+b,32),rb=MistMath.scaledRate(b,a+b,32);
        if(Math.abs(ra+rb-32)>0.000001||Math.abs(rb/ra-b/a)>0.000001)throw new AssertionError("Bad budget split");
        System.out.println("Group connectivity and emission math passed");
    }
}
