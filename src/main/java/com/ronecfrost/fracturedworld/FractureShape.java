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
        double t = smooth(Math.max(0,Math.min(1,coastDistance/128.0)));
        double rough = (noise(seed+15,x,z,48)-0.5)*14 + (noise(seed+31,x,z,13)-0.5)*5;
        return Math.max(-59,Math.min(30,(int)Math.round(25-84*t+rough)));
    }
    /** Narrow, sparse coastal fissures; never deliberately cut a river biome. */
    public static boolean fissure(long seed,int x,int z,double oceanDistance,boolean river) {
        if(river || oceanDistance > 96 || oceanDistance < 8) return false;
        double ridge=Math.abs(noise(seed+201,x,z,96)-0.5);
        return ridge < 0.025 && noise(seed+202,x,z,256)>0.64;
    }
    public static final int KEEP=0, DRAIN=1, SEAL=2;
    /** Distances are in blocks, including beach and fissure buffers. */
    public static int fluidAction(int distance,int aboveBottom) {
        if(distance<=20) return DRAIN;
        if(distance<=32 || aboveBottom<=8) return SEAL;
        return KEEP;
    }
    /** Each bit represents an original underground Y from -58 to -8.
     * Angular rock faces, stepped shelves and torn-out top slabs, calculated once per column.
     */
    public static long deepMask(long seed,int x,int z) {
        int cell=192,gx=Math.floorDiv(x,cell),gz=Math.floorDiv(z,cell);
        double rough=(noise(seed+106,x,z,15)-0.5)*0.34;
        double tear=noise(seed+107,x,z,19), chip=noise(seed+108,x,z,7);
        long mask=0;
        for(int a=gx-1;a<=gx+1;a++) for(int b=gz-1;b<=gz+1;b++) {
            if(unit(seed+101,a,b)>0.32) continue;
            double cx=a*(double)cell+48+96*unit(seed+102,a,b);
            double cz=b*(double)cell+48+96*unit(seed+103,a,b);
            double rx=24+42*unit(seed+104,a,b),rz=24+42*unit(seed+105,a,b);
            double angle=unit(seed+109,a,b)*Math.PI;
            double cos=Math.cos(angle),sin=Math.sin(angle);
            double dx=Math.abs(((x-cx)*cos+(z-cz)*sin)/rx);
            double dz=Math.abs((-(x-cx)*sin+(z-cz)*cos)/rz);
            double d=Math.max(dx,dz)+0.34*Math.min(dx,dz);
            if(d>=1+rough) continue;
            double depth=Math.max(0,1-d+rough);
            int top=-33+4*(int)Math.floor(5*Math.sqrt(depth));
            int bottom=-33-3*(int)Math.ceil(7*Math.sqrt(depth));
            if(tear>0.59) top-=4*(1+(int)Math.floor((tear-0.59)*10));
            if(chip>0.74) top-=4;
            top=Math.min(-8,top); bottom=Math.max(-58,bottom);
            for(int y=bottom;y<=top;y++) mask|=1L<<(y+58);
        }
        return mask;
    }
    public static boolean deep(long seed,int x,int y,int z) {
        return y>=-58 && y<=-8 && (deepMask(seed,x,z)&(1L<<(y+58)))!=0;
    }
}
