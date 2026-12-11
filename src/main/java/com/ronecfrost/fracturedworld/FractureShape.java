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
    /** Rare source remnants: separate ellipsoids entirely within former ocean columns. */
    public static boolean deep(long seed,int x,int y,int z) {
        if (y < -58 || y > -8) return false;
        int cell=192, gx=Math.floorDiv(x,cell), gz=Math.floorDiv(z,cell);
        for(int a=gx-1;a<=gx+1;a++) for(int b=gz-1;b<=gz+1;b++) {
            if(unit(seed+101,a,b)>0.32) continue;
            double cx=a*(double)cell+48+96*unit(seed+102,a,b);
            double cz=b*(double)cell+48+96*unit(seed+103,a,b);
            double rx=24+42*unit(seed+104,a,b), rz=24+42*unit(seed+105,a,b);
            double dy=(y+33)/21.0, dx=(x-cx)/rx, dz=(z-cz)/rz;
            double edge=1+(noise(seed+106,x,z,15)-0.5)*0.22;
            if(dx*dx+dy*dy+dz*dz < edge) return true;
        }
        return false;
    }
}
