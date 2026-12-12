package com.ronecfrost.fracturedworld;

/** Pure, seed-stable geometry; never depends on generation order. */
public final class FractureShape {
    private FractureShape() {}
    public static double unit(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }
    private static double smooth(double t) { return t*t*(3-2*t); }
    private static double lerp(double a,double b,double t) { return a+(b-a)*t; }
    public static double noise(long seed, int x, int z, int scale) {
        int gx = Math.floorDiv(x, scale), gz = Math.floorDiv(z, scale);
        double tx = smooth(Math.floorMod(x, scale)/(double)scale);
        double tz = smooth(Math.floorMod(z, scale)/(double)scale);
        return lerp(lerp(unit(seed,gx,gz),unit(seed,gx+1,gz),tx),
                    lerp(unit(seed,gx,gz+1),unit(seed,gx+1,gz+1),tx),tz);
    }
    public static int bottom(long seed,int x,int z,double coastDistance) {
        double t=smooth(Math.max(0,Math.min(1,coastDistance/144.0)));
        // Rolling interior keel instead of a constant floor or large flat terraces.
        double interior=-58+16*noise(seed+15,x,z,170);
        double lip=18+8*noise(seed+16,x,z,60);
        double detail=(noise(seed+31,x,z,32)-0.5)*6+(noise(seed+32,x,z,9)-0.5)*2;
        return Math.max(-59,Math.min(30,(int)Math.round(lerp(lip,interior,t)+detail)));
    }
    public static final int SATELLITE_CELL=40;
    public record Satellite(double x,double z,double radius,double gap) {}
    public static Satellite candidate(long seed,int gx,int gz) {
        if(unit(seed+201,gx,gz)>0.94) return null;
        return new Satellite(gx*40.0+20+4*(unit(seed+202,gx,gz)-0.5),
            gz*40.0+20+4*(unit(seed+203,gx,gz)-0.5),
            6+6*unit(seed+204,gx,gz),4+2*unit(seed+205,gx,gz));
    }
    public static boolean coastalCandidate(Satellite s,double signedShore) {
        return signedShore>=s.radius()+1 && signedShore<=s.radius()+22;
    }
    // Positive inside the fragment, negative in its surrounding gap.
    public static double satelliteEdge(long seed,Satellite s,int x,int z) {
        double dx=x-s.x(),dz=z-s.z();
        double radius=s.radius()+(noise(seed+206,x,z,16)-0.5)*3+(noise(seed+207,x,z,7)-0.5)*1.5;
        return radius-Math.hypot(dx,dz);
    }
    // A signed coastline in blocks, rounded and mildly eroded, never expanded into ocean.
    public static double roundedShore(long seed,int x,int z,double signedDistance) {
        return signedDistance-1.5-3.5*noise(seed+208,x,z,30)-1.5*noise(seed+209,x,z,9);
    }
    public static final int KEEP=0,DRAIN=1;
    public static int fluidAction(int distance,int aboveBottom,boolean outlet,int relativeSea) {
        // Preserve only the shallow river channel, not deep aquifers under it.
        if(outlet && relativeSea>=-10 && relativeSea<=4 && aboveBottom>2) return KEEP;
        return distance<=32 || aboveBottom<=6 ? DRAIN : KEEP;
    }
    public static double segmentDistance(double x,double z,double ax,double az,double bx,double bz) {
        double dx=bx-ax,dz=bz-az;
        double t=Math.max(0,Math.min(1,((x-ax)*dx+(z-az)*dz)/Math.max(1,dx*dx+dz*dz)));
        return Math.hypot(x-(ax+t*dx),z-(az+t*dz));
    }
    public static int bevel(double edge) {
        return (int)Math.round(25*(1-Math.sqrt(Math.max(0,1-Math.pow(1-Math.max(0,Math.min(1,edge/26.0)),2)))));
    }
    public static int satelliteBottom(int surface,double edge,double radius) {
        double t=Math.sqrt(Math.max(0,Math.min(1,edge/Math.max(1,radius))));
        return Math.max(-59,surface-(int)Math.round(5+35*t));
    }
    public static final double DEEP_CHANCE=0.73;
    public static final int DEEP_CELL=144;
    public static boolean deepCell(long seed,int gx,int gz) {
        return unit(seed+101,gx,gz)<DEEP_CHANCE;
    }
    /** Each bit represents an original underground Y from -58 to -8.
     * Angular rock faces, pointed crests and torn-out top sections, calculated once per column.
     */
    public static long deepMask(long seed,int x,int z) {
        int cell=DEEP_CELL,gx=Math.floorDiv(x,cell),gz=Math.floorDiv(z,cell);
        double rough=(noise(seed+106,x,z,15)-0.5)*0.34;
        double tear=noise(seed+107,x,z,19), chip=noise(seed+108,x,z,7);
        long mask=0;
        for(int a=gx-1;a<=gx+1;a++) for(int b=gz-1;b<=gz+1;b++) {
            if(!deepCell(seed,a,b)) continue;
            double cx=a*(double)cell+36+72*unit(seed+102,a,b);
            double cz=b*(double)cell+36+72*unit(seed+103,a,b);
            double rx=19+34*unit(seed+104,a,b),rz=19+34*unit(seed+105,a,b);
            double angle=unit(seed+109,a,b)*Math.PI;
            double cos=Math.cos(angle),sin=Math.sin(angle);
            double dx=Math.abs(((x-cx)*cos+(z-cz)*sin)/rx);
            double dz=Math.abs((-(x-cx)*sin+(z-cz)*cos)/rz);
            double angular=Math.max(dx,dz)+0.34*Math.min(dx,dz);
            double d=0.55*angular+0.45*Math.hypot(dx,dz);
            if(d>=1+rough) continue;
            double depth=Math.max(0,1-d+rough);
            double ridge=1-Math.abs(2*noise(seed+111,x,z,17)-1);
            double spike=Math.pow(ridge,5)*12*Math.min(1,depth*3);
            int top=-35+(int)Math.round(15*Math.sqrt(depth)+spike+(noise(seed+112,x,z,6)-0.5)*5);
            // Smooth the underside while preserving the torn, stepped upper surface.
            int bottom=-33-(int)Math.round(21*Math.sqrt(depth)+(noise(seed+110,x,z,18)-0.5)*3);
            top-=(int)Math.round(18*smooth(Math.max(0,(tear-0.52)/0.48)));
            top-=(int)Math.round(7*smooth(Math.max(0,(chip-0.65)/0.35)));
            top=Math.min(-8,top); bottom=Math.max(-58,bottom);
            for(int y=bottom;y<=top;y++) mask|=1L<<(y+58);
        }
        return mask;
    }
    public static boolean deep(long seed,int x,int y,int z) {
        return y>=-58 && y<=-8 && (deepMask(seed,x,z)&(1L<<(y+58)))!=0;
    }
}
