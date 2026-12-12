package com.ronecfrost.fracturedworld.mixin;
import java.util.List;
import java.util.Set;
import net.minecraft.world.ticks.ProtoChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(ProtoChunkTicks.class)
public interface ProtoChunkTicksAccess<T> {
    @Accessor("ticks") List<SavedTick<T>> fracturedworld$ticks();
    @Accessor("ticksPerPosition") Set<SavedTick<?>> fracturedworld$positions();
    @Invoker("schedule") void fracturedworld$schedule(SavedTick<T> tick);
}
