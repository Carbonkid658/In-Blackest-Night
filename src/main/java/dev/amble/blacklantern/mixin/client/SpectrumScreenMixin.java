package dev.amble.blacklantern.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import dev.amble.client.screens.SpectrumScreen;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Emotion;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

/** A wither skull above the emotion list opens the Black Lantern's ranks, which have no emotion of their own. */
@Mixin(SpectrumScreen.class)
public abstract class SpectrumScreenMixin extends Screen {
    @Unique
    private static final int BLACK_ACCENT = 0xFF8A8A96;
    @Unique
    private static final int SKULL_SIZE = 16;
    @Unique
    private static final ItemStack SKULL = new ItemStack(Items.WITHER_SKELETON_SKULL);

    @Shadow
    @Final
    private static int MARGIN;
    @Shadow
    @Final
    private static int LIST_WIDTH;
    @Shadow
    @Final
    private static int ROW_HEIGHT;
    @Shadow
    private int left;
    @Shadow
    private int top;
    @Shadow
    private int milestoneScroll;

    @Unique
    private boolean blacklantern$black;
    @Unique
    private boolean blacklantern$opened;

    protected SpectrumScreenMixin(Component title) {
        super(title);
    }

    @Shadow
    private int rowY(int index) {
        throw new AssertionError();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void blacklantern$openOnBlack(CallbackInfo ci) {
        if (this.blacklantern$opened || this.minecraft.player == null) return;
        this.blacklantern$opened = true;
        this.blacklantern$black = PowerRingItem.getWornCorps(this.minecraft.player).orElse(null) == LanternCorps.BLACK;
    }

    @ModifyVariable(method = "extractRenderState", at = @At("STORE"))
    private LanternCorps blacklantern$corps(LanternCorps corps) {
        return this.blacklantern$black ? LanternCorps.BLACK : corps;
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;opaque(I)I"))
    private int blacklantern$accent(int accent) {
        return this.blacklantern$black ? BLACK_ACCENT : accent;
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ldev/amble/client/screens/SpectrumScreen;detail(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;Ldev/amble/core/ringpowers/LanternCorps;I)V"))
    private void blacklantern$skull(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        int x = this.blacklantern$skullX();
        int y = this.blacklantern$skullY();
        boolean over = this.blacklantern$overSkull(mouseX, mouseY);
        if (this.blacklantern$black || over) {
            graphics.fill(x - 1, y - 1, x + SKULL_SIZE + 1, y + SKULL_SIZE + 1, ARGB.color(this.blacklantern$black ? 0x60 : 0x30, BLACK_ACCENT));
        }
        graphics.item(SKULL, x, y);
        if (over) graphics.setTooltipForNextFrame(this.font, List.of(LanternCorps.BLACK.displayName()), Optional.empty(), mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void blacklantern$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (this.blacklantern$overSkull(event.x(), event.y())) {
            this.blacklantern$black = true;
            this.milestoneScroll = 0;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            cir.setReturnValue(true);
            return;
        }
        int x = this.left + MARGIN;
        for (int i = 0; i < Emotion.values().length; i++) {
            int y = this.rowY(i);
            if (event.x() >= x && event.x() < x + LIST_WIDTH && event.y() >= y && event.y() < y + ROW_HEIGHT - 2) {
                this.blacklantern$black = false;
                return;
            }
        }
    }

    @Unique
    private int blacklantern$skullX() {
        return this.left + MARGIN + LIST_WIDTH - SKULL_SIZE;
    }

    @Unique
    private int blacklantern$skullY() {
        return this.top + 4;
    }

    @Unique
    private boolean blacklantern$overSkull(double mouseX, double mouseY) {
        int x = this.blacklantern$skullX();
        int y = this.blacklantern$skullY();
        return mouseX >= x && mouseX < x + SKULL_SIZE && mouseY >= y && mouseY < y + SKULL_SIZE;
    }
}
