package com.ronecfrost.waterfalldispersion;
public final class FallLengthTest {
    public static void main(String[] args) {
        for(int limit:new int[]{8,32,64,128,256}) {
            if(FallLength.atLeast(limit,i->i<limit-1))throw new AssertionError("Short fall blocked");
            if(!FallLength.atLeast(limit,i->i<limit))throw new AssertionError("Limit missed");
            if(FallLength.atLeast(limit+1,i->i<limit))throw new AssertionError("Last allowed block removed");
            if(!FallLength.atLeast(limit+1,i->i<limit+1))throw new AssertionError("Over-limit tail missed");
            if(FallLength.atLeast(limit,i->i!=limit/2))throw new AssertionError("Interrupted waterfall did not reset");
            int[] reads={0};
            if(FallLength.atLeast(limit,i->{reads[0]++;return i==0;})||reads[0]>2)throw new AssertionError("Slow short-fall rejection");
        }
        System.out.println("Waterfall length tests passed");
    }
}
