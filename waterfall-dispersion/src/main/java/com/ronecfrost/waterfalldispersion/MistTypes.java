package com.ronecfrost.waterfalldispersion;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MistTypes {
    private MistTypes(){}
    public static final DeferredRegister<ParticleType<?>> TYPES=
        DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE,WaterfallDispersion.ID);
    public static final DeferredHolder<ParticleType<?>,SimpleParticleType> MIST=
        TYPES.register("mist",()->new SimpleParticleType(false));
}
