package com.ronecfrost.waterfalldispersion;
import java.util.function.IntPredicate;

/** Bounded contiguous-run check; offset zero is the bottom falling block. */
public final class FallLength {
    private FallLength(){}
    public static boolean atLeast(int count,IntPredicate fallingAtOffset) {
        if(count<=0)return true;
        // A cheap far-end rejection saves nearly every scan for ordinary short waterfalls.
        if(!fallingAtOffset.test(0))return false;
        if(count==1)return true;
        if(!fallingAtOffset.test(count-1))return false;
        for(int i=1;i<count-1;i++)if(!fallingAtOffset.test(i))return false;
        return true;
    }
}
