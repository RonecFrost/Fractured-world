package com.ronecfrost.waterfalldispersion;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Settings {
    private Settings(){}
    private static final String PREFIX="waterfalldispersion.configuration.";
    public static final ModConfigSpec COMMON,CLIENT;
    public static final ModConfigSpec.BooleanValue ENABLED,CLEAN_ACTIVE_TAILS,MIST;
    public static final ModConfigSpec.IntValue MAX_FALL,MIST_DISTANCE,MIST_DENSITY;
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
        MIST_DENSITY=b.comment("Particle density from 1 (low) to 3 (high).")
            .translation(PREFIX+"mistDensity").defineInRange("mistDensity",2,1,3);
        CLIENT=b.build();
    }
}
