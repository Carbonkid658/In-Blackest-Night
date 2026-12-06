package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.api.ClientModInitializer;

public class BlackLanternClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SoulsHud.init();
        AreaScanClient.init();
        BlockEntityRendererRegistry.register(BlackBlocks.DARK_MATTER_BLOCK_ENTITY, DarkMatterBlockRenderer::new);
    }
}
