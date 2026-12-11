package com.ronecfrost.fracturedworld;
public final class FractureShapeTest {
    public static void main(String[] args) {
        long seed=8675309;
        int deep=0,empty=0,fissures=0;
        for(int x=-384;x<=384;x+=8) for(int z=-384;z<=384;z+=8) {
            int coast=FractureShape.bottom(seed,x,z,0), inland=FractureShape.bottom(seed,x,z,144);
            if(coast<inland || inland < -59 || coast>30) throw new AssertionError("Bad thickness");
            if(inland!=FractureShape.bottom(seed,x,z,144)) throw new AssertionError("Not deterministic");
            if(FractureShape.deepMask(seed,x,z)!=0) deep++; else empty++;
            if(FractureShape.fissure(seed,x,z,48,false)) fissures++;
            if(FractureShape.fissure(seed,x,z,48,true) || FractureShape.fissure(seed,x,z,144,false)) throw new AssertionError("Unsafe fracture");
            if(FractureShape.deepMask(seed,x,z)!=FractureShape.deepMask(seed,x,z)) throw new AssertionError("Non-deterministic deep shape");
            if(FractureShape.deep(seed,x,63,z)) throw new AssertionError("Surface ocean not removed");
        }
        if(FractureShape.fluidAction(0,100)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(20,100)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(24,100)!=FractureShape.SEAL ||
           FractureShape.fluidAction(32,100)!=FractureShape.SEAL ||
           FractureShape.fluidAction(36,8)!=FractureShape.SEAL ||
           FractureShape.fluidAction(36,9)!=FractureShape.KEEP) throw new AssertionError("Bad fluid buffer");
        if(deep==0 || empty==0 || fissures==0) throw new AssertionError("No fragment variation");
        System.out.println("Shape checks passed: "+deep+" fragment samples, "+empty+" empty.");
    }
}
