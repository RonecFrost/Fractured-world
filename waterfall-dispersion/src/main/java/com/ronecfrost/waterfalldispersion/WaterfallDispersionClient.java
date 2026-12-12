package com.ronecfrost.waterfalldispersion;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import com.ronecfrost.waterfalldispersion.client.MistParticle;
import com.ronecfrost.waterfalldispersion.client.MistEmitters;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value=WaterfallDispersion.ID,dist=Dist.CLIENT)
public final class WaterfallDispersionClient {
    public WaterfallDispersionClient(ModContainer container,IEventBus bus) {
        bus.addListener(WaterfallDispersionClient::registerParticles);
        NeoForge.EVENT_BUS.addListener(MistEmitters::tick);
        container.registerExtensionPoint(IConfigScreenFactory.class,(mc,parent)->new ConfigurationScreen(container,parent));
    }
    private static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(MistTypes.MIST.get(),MistParticle.Provider::new);
    }
}
