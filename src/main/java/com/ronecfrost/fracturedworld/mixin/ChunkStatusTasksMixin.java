package com.ronecfrost.fracturedworld.mixin;

import java.util.concurrent.CompletableFuture;
import com.ronecfrost.fracturedworld.FractureCarver;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkStatusTasks.class)
public abstract class ChunkStatusTasksMixin {
    private static final ResourceKey<DimensionType> FRACTUREDWORLD_TYPE=ResourceKey.create(
        Registries.DIMENSION_TYPE,ResourceLocation.fromNamespaceAndPath("fracturedworld","fractured"));
    @Inject(method="initializeLight",at=@At("HEAD"))
    private static void fracturedworld$carve(WorldGenContext context,ChunkStep step,
        StaticCache2D<GenerationChunkHolder> cache,ChunkAccess chunk,
        CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        if(!context.level().dimension().equals(Level.OVERWORLD)) return;
        if(!context.level().dimensionTypeRegistration().is(FRACTUREDWORLD_TYPE)) return;
        if(!(chunk instanceof ProtoChunk) || chunk instanceof ImposterProtoChunk) return;
        if(chunk.getPersistedStatus()!=ChunkStatus.FEATURES) return;
        FractureCarver.carve(context,chunk);
    }
}
