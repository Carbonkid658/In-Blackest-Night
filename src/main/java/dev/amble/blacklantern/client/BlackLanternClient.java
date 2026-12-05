package dev.amble.blacklantern.client;

import net.fabricmc.api.ClientModInitializer;

public class BlackLanternClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SoulsHud.init();
        AreaScanClient.init();
    }
}
