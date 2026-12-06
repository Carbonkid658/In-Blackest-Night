package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackSouls;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.CorpsSynergy;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

/** The soul meter, drawn just right of the ring's charge bar where Red's blood bar would sit. */
public final class SoulsHud {
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int OFFHAND_SLOT_WIDTH = 29;
    private static final int BAR_WIDTH = 2;
    private static final int ICON_SIZE = 16;
    private static final int SOULS_COLOR = 0xFF6FD6E0;

    public static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, BlackLantern.id("souls"), SoulsHud::extract);
    }

    private static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return;
        ItemStack ring = PowerRingItem.getWornRing(player);
        if (ring.isEmpty() || !PowerRingItem.usesPower(ring)) return;
        int souls = BlackSouls.get(player);
        if (souls <= 0) return;

        int x = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH - OFFHAND_SLOT_WIDTH - ICON_SIZE - BAR_WIDTH - 6;
        int y = graphics.guiHeight() - ICON_SIZE - 3;
        int barX = x + ICON_SIZE + 2;
        int soulsX = barX + BAR_WIDTH + 1 + CorpsSynergy.get(player).influences().size();
        int soulsFilled = Math.max(1, Math.round(ICON_SIZE * souls / (float) BlackLanternConfig.get().soulsMax));
        int awakenY = y + ICON_SIZE - Math.round(ICON_SIZE * BlackLanternConfig.get().soulsAwaken / (float) BlackLanternConfig.get().soulsMax);
        int soulsColor = souls < BlackLanternConfig.get().soulsAwaken ? ARGB.color(140, SOULS_COLOR) : SOULS_COLOR;
        graphics.fill(soulsX, y, soulsX + BAR_WIDTH, y + ICON_SIZE, 0x80000000);
        graphics.fill(soulsX, y + ICON_SIZE - soulsFilled, soulsX + BAR_WIDTH, y + ICON_SIZE, soulsColor);
        graphics.fill(soulsX, awakenY, soulsX + BAR_WIDTH, awakenY + 1, 0xFFB8B8C8);
    }

    private SoulsHud() {}
}
