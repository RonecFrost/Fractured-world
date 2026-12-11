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
    /** Distance to a warped Voronoi cell boundary, in blocks. Adjacent boundaries
     * naturally meet in forks, unlike isolated circular holes.
     */
    public static double crackDistance(long seed,int x,int z) {
        final int scale=76;
        double wx=x+15*(noise(seed+211,x,z,47)-0.5)+6*(noise(seed+212,x,z,13)-0.5);
        double wz=z+15*(noise(seed+213,x,z,47)-0.5)+6*(noise(seed+214,x,z,13)-0.5);
        int gx=(int)Math.floor(wx/scale),gz=(int)Math.floor(wz/scale);
        double first=Double.POSITIVE_INFINITY,second=Double.POSITIVE_INFINITY, ax=0,az=0,bx=0,bz=0;
        for(int a=gx-1;a<=gx+1;a++) for(int b=gz-1;b<=gz+1;b++) {
            double px=(a+0.2+0.6*unit(seed+215,a,b))*scale;
            double pz=(b+0.2+0.6*unit(seed+216,a,b))*scale;
            double d=(wx-px)*(wx-px)+(wz-pz)*(wz-pz);
            if(d<first) {second=first;bx=ax;bz=az;first=d;ax=px;az=pz;}
            else if(d<second) {second=d;bx=px;bz=pz;}
        }
        return (second-first)/(2*Math.max(1,Math.hypot(ax-bx,az-bz)));
    }
    public static boolean activeCrack(long seed,int x,int z) {
        return noise(seed+202,x,z,192)>0.43;
    }
    public static double fissureWidth(double coastDistance) {
        // Taper into the interior instead of slicing the whole continent.
        return 3.2*Math.max(0,1-coastDistance/84.0);
    }
    public static boolean fissure(long seed,int x,int z,double oceanDistance,boolean river) {
        return !river && oceanDistance<84 && activeCrack(seed,x,z)
            && crackDistance(seed,x,z)<fissureWidth(oceanDistance);
    }
    /** Raised narrow grooves on the underside, strongest at the coast. */
    public static int crackedBottom(long seed,int x,int z,double coastDistance,double crack,boolean active) {
        int base=bottom(seed,x,z,coastDistance);
        if(!active || coastDistance>=155) return base;
        double fade=1-smooth(Math.max(0,Math.min(1,coastDistance/155.0)));
        double groove=1-smooth(Math.max(0,Math.min(1,crack/11.0)));
        return Math.min(40,base+(int)Math.round(25*fade*groove));
    }
    public static final int KEEP=0, DRAIN=1;
    /** Remove fluids instead of introducing artificial solid materials.
     * River-tagged columns retain a narrower buffer; underground exposed water is drained.
     */
    public static int fluidAction(int distance,int aboveBottom,boolean river) {
        return distance<=(river?20:32) || aboveBottom<=6 ? DRAIN : KEEP;
    }
    public static final double DEEP_CHANCE=0.47;
    public static boolean deepCell(long seed,int gx,int gz) {
        return unit(seed+101,gx,gz)<DEEP_CHANCE;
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
            if(!deepCell(seed,a,b)) continue;
            double cx=a*(double)cell+48+96*unit(seed+102,a,b);
            double cz=b*(double)cell+48+96*unit(seed+103,a,b);
            double rx=24+42*unit(seed+104,a,b),rz=24+42*unit(seed+105,a,b);
            double angle=unit(seed+109,a,b)*Math.PI;
            double cos=Math.cos(angle),sin=Math.sin(angle);
            double dx=Math.abs(((x-cx)*cos+(z-cz)*sin)/rx);
            double dz=Math.abs((-(x-cx)*sin+(z-cz)*cos)/rz);
            double angular=Math.max(dx,dz)+0.34*Math.min(dx,dz);
            double d=0.55*angular+0.45*Math.hypot(dx,dz);
            if(d>=1+rough) continue;
            double depth=Math.max(0,1-d+rough);
            int top=-33+4*(int)Math.floor(5*Math.sqrt(depth));
            // Smooth the underside while preserving the torn, stepped upper surface.
            int bottom=-33-(int)Math.round(21*Math.sqrt(depth)+(noise(seed+110,x,z,18)-0.5)*3);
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
