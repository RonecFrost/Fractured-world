package com.ronecfrost.fracturedworld;
public final class FractureShapeTest {
    public static void main(String[] args) {
        long seed=8675309;
        int deep=0,empty=0,fissures=0,eligible=0,previous=0,interiorLow=100,interiorHigh=-100;
        for(int x=-384;x<=384;x+=4) for(int z=-384;z<=384;z+=4) {
            int coast=FractureShape.bottom(seed,x,z,0), inland=FractureShape.bottom(seed,x,z,144);
            if(coast<inland || inland < -59 || coast>30) throw new AssertionError("Bad thickness");
            interiorLow=Math.min(interiorLow,inland);interiorHigh=Math.max(interiorHigh,inland);
            if(inland!=FractureShape.bottom(seed,x,z,144)) throw new AssertionError("Not deterministic");
            if(FractureShape.deepMask(seed,x,z)!=0) deep++; else empty++;
            if(FractureShape.fissure(seed,x,z,24,false)) fissures++;
            if(FractureShape.fissure(seed,x,z,24,true) || FractureShape.fissure(seed,x,z,144,false)) throw new AssertionError("Unsafe fracture");
            if(FractureShape.deepMask(seed,x,z)!=FractureShape.deepMask(seed,x,z)) throw new AssertionError("Non-deterministic deep shape");
            if(FractureShape.deep(seed,x,63,z)) throw new AssertionError("Surface ocean not removed");
            int cracked=FractureShape.crackedBottom(seed,x,z,40,0,true);
            if(cracked<=FractureShape.bottom(seed,x,z,40)) throw new AssertionError("Missing underside groove");
            if(FractureShape.crackedBottom(seed,x,z,160,0,true)!=FractureShape.bottom(seed,x,z,160)) throw new AssertionError("Inland crack");
            if(FractureShape.deepCell(seed,x,z)) eligible++;
            if(FractureShape.unit(seed+101,x,z)<0.32) previous++;
        }
        if(FractureShape.fluidAction(0,100,false)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(32,100,false)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(36,100,false)!=FractureShape.KEEP ||
           FractureShape.fluidAction(20,100,true)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(24,100,true)!=FractureShape.KEEP ||
           FractureShape.fluidAction(36,6,false)!=FractureShape.DRAIN ||
           FractureShape.fluidAction(36,7,false)!=FractureShape.KEEP) throw new AssertionError("Bad fluid buffer");
        if(deep==0 || empty==0 || fissures==0 || interiorHigh-interiorLow<6 || eligible<=previous) throw new AssertionError("No fragment variation");
        System.out.println("Shape checks passed: "+deep+" fragment samples, "+empty+" empty; "+fissures+" fissure samples; deep cells "+previous+" -> "+eligible);
    }
}
