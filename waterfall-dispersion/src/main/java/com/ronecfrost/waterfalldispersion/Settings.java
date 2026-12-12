package com.ronecfrost.waterfalldispersion;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Settings {
    private Settings(){}
    private static final String PREFIX="waterfalldispersion.configuration.";
    public static final ModConfigSpec COMMON,CLIENT;
    public static final ModConfigSpec.BooleanValue ENABLED,CLEAN_ACTIVE_TAILS,MIST;
    public static final ModConfigSpec.IntValue MAX_FALL,MIST_DISTANCE,MIST_DENSITY,MIST_RANGE,PARTICLE_BUDGET,DRIFT_STRENGTH,SPRAY_HEIGHT;
    public enum Drift { FLOW, WEST, EAST, NORTH, SOUTH, STILL }
    public static final ModConfigSpec.EnumValue<Drift> DRIFT;
    static {
        ModConfigSpec.Builder b=new ModConfigSpec.Builder();
        ENABLED=b.comment("Limit newly flowing vanilla waterfalls. Sources and bubble columns are not removed.")
            .translation(PREFIX+"enabled").define("enabled",true);
        MAX_FALL=b.comment("Maximum uninterrupted falling-water blocks. Existing stopped falls may need their source toggled after changing this.")
            .translation(PREFIX+"maxFall").defineInRange("maxFall",64,8,256);
        CLEAN_ACTIVE_TAILS=b.comment("Remove over-limit falling water when it receives a normal fluid tick. Does not scan the world.")
            .translation(PREFIX+"cleanActiveTails").define("cleanActiveTails",true);
        COMMON=b.build();
        b=new ModConfigSpec.Builder();
        MIST=b.comment("Draw local mist particles below the end of a long waterfall.")
            .translation(PREFIX+"mist").define("mist",true);
        MIST_DISTANCE=b.comment("Maximum distance in blocks below the waterfall for decorative mist.")
            .translation(PREFIX+"mistDistance").defineInRange("mistDistance",20,0,40);
        MIST_DENSITY=b.comment("Particle density from 1 (low) to 3 (high); all levels are denser than v0.1.0.")
            .translation(PREFIX+"mistDensity").defineInRange("mistDensity",2,1,3);
        MIST_RANGE=b.comment("Maximum camera distance for new mist emission. Vanilla particle discovery is local.")
            .translation(PREFIX+"mistRange").defineInRange("mistRange",32,8,48);
        PARTICLE_BUDGET=b.comment("Maximum new spray and mist particles per client tick across all waterfalls.")
            .translation(PREFIX+"particleBudget").defineInRange("particleBudget",96,16,256);
        DRIFT=b.comment("FLOW estimates the horizontal flow at the waterfall head; west if ambiguous.")
            .translation(PREFIX+"drift").defineEnum("drift",Drift.FLOW);
        DRIFT_STRENGTH=b.comment("Horizontal drift strength in percent.")
            .translation(PREFIX+"driftStrength").defineInRange("driftStrength",100,0,200);
        SPRAY_HEIGHT=b.comment("How many blocks above the waterfall tip the additional short-lived spray can begin. The main plume starts one block higher regardless.")
            .translation(PREFIX+"sprayHeight").defineInRange("sprayHeight",3,1,6);
        CLIENT=b.build();
    }
}
