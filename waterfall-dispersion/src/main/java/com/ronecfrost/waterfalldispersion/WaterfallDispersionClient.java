package com.ronecfrost.waterfalldispersion;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value=WaterfallDispersion.ID,dist=Dist.CLIENT)
public final class WaterfallDispersionClient {
    public WaterfallDispersionClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,(mc,parent)->new ConfigurationScreen(container,parent));
    }
}
