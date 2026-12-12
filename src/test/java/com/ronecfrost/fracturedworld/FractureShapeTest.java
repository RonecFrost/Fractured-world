package com.ronecfrost.fracturedworld;
public final class FractureShapeTest {
    public static void main(String[] args) {
        long seed=8675309;
        int deep=0,empty=0,eligible=0,oldEligible=0, candidates=0,spikeSteps=0;
        for(int x=-384;x<=384;x+=4) for(int z=-384;z<=384;z+=4) {
            int coast=FractureShape.bottom(seed,x,z,0),inland=FractureShape.bottom(seed,x,z,144);
            if(coast<inland||inland< -59||coast>30) throw new AssertionError("Bad thickness");
            long mask=FractureShape.deepMask(seed,x,z);
            if(mask!=0) {deep++;int top=63-Long.numberOfLeadingZeros(mask);if(top%4!=0)spikeSteps++;} else empty++;
            if(mask!=FractureShape.deepMask(seed,x,z)||FractureShape.deep(seed,x,63,z)) throw new AssertionError("Invalid deep mask");
            if(FractureShape.deepCell(seed,x,z))eligible++;
            if(FractureShape.unit(seed+101,x,z)<0.47)oldEligible++;
        }
        for(int x=-20;x<=20;x++) for(int z=-20;z<=20;z++) {
            var s=FractureShape.candidate(seed,x,z);
            if(s==null)continue;
            candidates++;
            if(!FractureShape.coastalCandidate(s,s.radius()+8)||FractureShape.coastalCandidate(s,100))throw new AssertionError("Inland island");
            if(FractureShape.satelliteEdge(seed,s,(int)s.x(),(int)s.z())<=0)throw new AssertionError("Missing core");
        }
        if(FractureShape.fluidAction(0,20,true,0)!=FractureShape.KEEP||
           FractureShape.fluidAction(0,20,false,0)!=FractureShape.DRAIN||
           FractureShape.fluidAction(0,20,true,-20)!=FractureShape.DRAIN||
           FractureShape.fluidAction(36,20,false,0)!=FractureShape.KEEP)throw new AssertionError("Bad river drainage");
        if(FractureShape.bevel(0)<=FractureShape.bevel(8)||FractureShape.bevel(26)!=0||
           FractureShape.segmentDistance(4,2,0,0,8,0)!=2)throw new AssertionError("Bad shoreline geometry");
        if(deep==0||empty==0||eligible<=oldEligible||candidates==0||spikeSteps==0)throw new AssertionError("Missing geometry variation");
        LandmassPlannerTest.run();
        System.out.println("Shape checks passed: "+deep+" deep samples, "+empty+" empty, "+candidates+" satellite candidates.");
    }
}
