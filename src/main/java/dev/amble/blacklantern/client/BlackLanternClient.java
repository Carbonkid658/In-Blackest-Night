package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackBlocks;
import dev.amble.core.ringpowers.constructs.RiseConstruct;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.api.ClientModInitializer;

public class BlackLanternClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SoulsHud.init();
        AreaScanClient.init();
//        RiseHuntClient.init();
        RisenTrailClient.init();
        RiseConstruct.localPlayer = () -> Minecraft.getInstance().player;
        BlockEntityRendererRegistry.register(BlackBlocks.DARK_MATTER_BLOCK_ENTITY, DarkMatterBlockRenderer::new);
    }
}
