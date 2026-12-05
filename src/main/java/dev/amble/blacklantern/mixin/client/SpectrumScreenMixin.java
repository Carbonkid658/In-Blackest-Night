package dev.amble.blacklantern.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.platform.InputConstants;
import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackItems;
import dev.amble.client.screens.LanternWidgets;
import dev.amble.client.screens.SpectrumScreen;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Emotion;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.Milestones;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Black Lantern tab: its own row under Star Sapphire, marked with the Black Lantern logo (the death_tab item, the same
 * icon as the power wheel group). Black has no emotion, so its page shows no emotion meter or gates, just how it feeds
 * and its milestones.
 */
@Mixin(SpectrumScreen.class)
public abstract class SpectrumScreenMixin extends Screen {
    @Unique
    private static final int BLACK_ACCENT = 0xFF000000 | BlackColors.TEXT;
    @Unique
    private static final int TAB_HEIGHT = 16;
    @Unique
    private static final int TAB_INDEX = 7;
    @Unique
    private static final int DONE_COLOR = 0xFF7DFF9A;
    @Unique
    private static final int LOCKED_COLOR = 0xFF5E5A50;
    @Unique
    private static final int SCROLLBAR = 2;
    @Unique
    private static ItemStack blacklantern$logo;

    @Shadow
    @Final
    private static int MARGIN;
    @Shadow
    @Final
    private static int LIST_WIDTH;
    @Shadow
    @Final
    private static int HEIGHT;
    @Shadow
    @Final
    private static int LIST_Y;
    @Shadow
    @Final
    private static int DETAIL_X;
    @Shadow
    @Final
    private static int DETAIL_WIDTH;
    @Shadow
    private int left;
    @Shadow
    private int top;
    @Shadow
    private int milestoneScroll;
    @Shadow
    private int milestoneMax;
    @Shadow
    private int milestoneTop;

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

    @Shadow
    private int task(GuiGraphicsExtractor graphics, RingRanks.Ranks ranks, Milestone task, int rank, int accent, int x, int y, int width) {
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

    /** While the Black tab is open no emotion row is highlighted. */
    @ModifyExpressionValue(method = "list", at = @At(value = "FIELD", target = "Ldev/amble/client/screens/SpectrumScreen;selected:Ldev/amble/core/progression/Emotion;"))
    private Emotion blacklantern$noEmotionSelected(Emotion selected) {
        return this.blacklantern$black ? null : selected;
    }

    @Inject(method = "list", at = @At("TAIL"))
    private void blacklantern$tab(GuiGraphicsExtractor graphics, Player player, int mouseX, int mouseY, CallbackInfo ci) {
        if (blacklantern$logo == null) blacklantern$logo = new ItemStack(BlackItems.DEATH_TAB);
        int x = this.left + MARGIN;
        int y = this.rowY(TAB_INDEX);
        boolean hovered = this.blacklantern$overTab(mouseX, mouseY);
        if (this.blacklantern$black || hovered) graphics.fill(x, y, x + LIST_WIDTH, y + TAB_HEIGHT, ARGB.color(this.blacklantern$black ? 0x50 : 0x28, BLACK_ACCENT));
        graphics.fill(x, y, x + 3, y + TAB_HEIGHT, BLACK_ACCENT);
        graphics.item(blacklantern$logo, x + 5, y);

        String label = this.font.plainSubstrByWidth(LanternCorps.BLACK.displayName().getString(), LIST_WIDTH - 34);
        graphics.text(this.font, label, x + 23, y + 4, this.blacklantern$black ? 0xFFFFFFFF : LanternWidgets.TEXT, true);
        boolean worn = PowerRingItem.getWornCorps(player).orElse(null) == LanternCorps.BLACK;
        graphics.text(this.font, String.valueOf(RingRanks.rank(player, LanternCorps.BLACK)), x + LIST_WIDTH - 9, y + 4,
                worn ? DONE_COLOR : LanternWidgets.TEXT_DIM, true);
    }

    /** The Black page replaces the emotion meter and gates with feeding and White balance notes. */
    @Inject(method = "detail", at = @At("HEAD"), cancellable = true)
    private void blacklantern$blackDetail(GuiGraphicsExtractor graphics, Player player, LanternCorps corps, int accent, CallbackInfo ci) {
        if (!this.blacklantern$black) return;
        ci.cancel();
        int x = this.left + DETAIL_X;
        int y = this.top + LIST_Y;
        int rank = RingRanks.rank(player, LanternCorps.BLACK);

        graphics.text(this.font, LanternCorps.BLACK.displayName(), x, y, accent, true);
        Component rankText = Component.translatable("gui.brightestday.spectrum.rank", rank, RingRanks.MAX_RANK);
        graphics.text(this.font, rankText, x + DETAIL_WIDTH - this.font.width(rankText), y, LanternWidgets.TEXT, true);
        y += 12;

        y = this.blacklantern$paragraph(graphics, "gui.brightestday.spectrum.path.black", x, y, LanternWidgets.TEXT_DIM);
        y = this.blacklantern$paragraph(graphics, "gui.brightestday.spectrum.black_feeding", x, y, LanternWidgets.TEXT);

        int capacity = Math.round(RingRanks.capacityFraction(rank) * 100);
        int arsenal = Math.round(RingRanks.arsenalFraction(rank) * 100);
        graphics.text(this.font, Component.translatable("gui.brightestday.spectrum.capacity", capacity, arsenal), x, y, LanternWidgets.TEXT_DIM, false);
        y += 14;

        graphics.text(this.font, Component.translatable("gui.brightestday.spectrum.milestones"), x, y, LanternWidgets.TEXT, true);
        y += 11;
        this.milestoneTop = y;
        int bottom = this.top + HEIGHT - MARGIN;
        int listWidth = DETAIL_WIDTH - SCROLLBAR - 3;
        graphics.enableScissor(x - 1, y, x + DETAIL_WIDTH + 1, bottom);
        int start = y;
        y -= this.milestoneScroll;
        RingRanks.Ranks ranks = RingRanks.get(player);
        for (int tier = Milestones.FIRST_TIER; tier <= Milestones.LAST_TIER; tier++) {
            Milestone milestone = ranks.milestone(LanternCorps.BLACK, tier).orElse(null);
            if (milestone == null) {
                graphics.text(this.font, Component.translatable("gui.brightestday.spectrum.unrevealed", tier), x + 9, y, LOCKED_COLOR, false);
                y += 17;
                continue;
            }
            y = this.task(graphics, ranks, milestone, rank, accent, x, y, listWidth);
        }
        graphics.disableScissor();

        int content = y + this.milestoneScroll - start;
        int view = bottom - start;
        this.milestoneMax = Math.max(0, content - view);
        this.milestoneScroll = Math.min(this.milestoneScroll, this.milestoneMax);
        if (this.milestoneMax > 0) {
            int barX = x + DETAIL_WIDTH - SCROLLBAR;
            int thumb = Math.max(10, view * view / content);
            int thumbY = start + Math.round((view - thumb) * this.milestoneScroll / (float) this.milestoneMax);
            graphics.fill(barX, start, barX + SCROLLBAR, bottom, LanternWidgets.BAR_EMPTY);
            graphics.fill(barX, thumbY, barX + SCROLLBAR, thumbY + thumb, accent);
        }
    }

    @Unique
    private int blacklantern$paragraph(GuiGraphicsExtractor graphics, String key, int x, int y, int color) {
        for (FormattedCharSequence line : this.font.split(Component.translatable(key), DETAIL_WIDTH)) {
            graphics.text(this.font, line, x, y, color, false);
            y += 9;
        }
        return y + 4;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void blacklantern$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (this.blacklantern$overTab(event.x(), event.y())) {
            this.blacklantern$black = true;
            this.milestoneScroll = 0;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            cir.setReturnValue(true);
            return;
        }
        int x = this.left + MARGIN;
        for (int i = 0; i < Emotion.values().length; i++) {
            int y = this.rowY(i);
            if (event.x() >= x && event.x() < x + LIST_WIDTH && event.y() >= y && event.y() < y + 22) {
                this.blacklantern$black = false;
                return;
            }
        }
    }

    @Unique
    private boolean blacklantern$overTab(double mouseX, double mouseY) {
        int x = this.left + MARGIN;
        int y = this.rowY(TAB_INDEX);
        return mouseX >= x && mouseX < x + LIST_WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT;
    }
}
