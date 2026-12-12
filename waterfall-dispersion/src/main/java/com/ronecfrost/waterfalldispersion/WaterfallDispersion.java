package com.ronecfrost.waterfalldispersion;

import net.neoforged.fml.ModContainer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(WaterfallDispersion.ID)
public final class WaterfallDispersion {
    public static final String ID="waterfalldispersion";
    public WaterfallDispersion(ModContainer container,IEventBus bus) {
        MistTypes.TYPES.register(bus);
        container.registerConfig(ModConfig.Type.COMMON,Settings.COMMON);
        container.registerConfig(ModConfig.Type.CLIENT,Settings.CLIENT);
    }
}
