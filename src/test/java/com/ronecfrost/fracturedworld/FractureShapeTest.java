package com.ronecfrost.fracturedworld;
public final class FractureShapeTest {
    public static void main(String[] args) {
        long seed=8675309;
        int deep=0,empty=0;
        for(int x=-384;x<=384;x+=8) for(int z=-384;z<=384;z+=8) {
            int coast=FractureShape.bottom(seed,x,z,0), inland=FractureShape.bottom(seed,x,z,144);
            if(coast<inland || inland < -59 || coast>30) throw new AssertionError("Bad thickness");
            if(inland!=FractureShape.bottom(seed,x,z,144)) throw new AssertionError("Not deterministic");
            if(FractureShape.deep(seed,x,-33,z)) deep++; else empty++;
            if(FractureShape.deep(seed,x,63,z)) throw new AssertionError("Surface ocean not removed");
        }
        if(deep==0 || empty==0) throw new AssertionError("No fragment variation");
        System.out.println("Shape checks passed: "+deep+" fragment samples, "+empty+" empty.");
    }
}
