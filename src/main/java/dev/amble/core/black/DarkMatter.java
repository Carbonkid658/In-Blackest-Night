package dev.amble.core.black;

import dev.amble.blacklantern.BlackItems;
import dev.amble.blacklantern.BlackBlocks;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.BrightestDayBlocks;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DarkMatter {
    private static final double CATCH_RANGE = 32.0;
    private static final int LIGHT_REACH = 14;

    private static final Map<UUID, Integer> TALLY = new HashMap<>();

    public static void init() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TALLY.remove(handler.player.getUUID()));
    }

    public static void consumed(ItemEntity item) {
        if (!(item.level() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        ItemStack stack = item.getItem();
        if (!stack.is(Items.SCULK) || !(item.getOwner() instanceof ServerPlayer thrower) || thrower.level() != level) return;
        if (Math.hypot(thrower.getX() - item.getX(), thrower.getZ() - item.getZ()) > CATCH_RANGE) return;

        int per = Math.max(1, BlackLanternConfig.get().blackSculkPerShard);
        int tally = TALLY.getOrDefault(thrower.getUUID(), 0) + stack.getCount();
        int made = tally / per;
        TALLY.put(thrower.getUUID(), tally % per);
        if (made <= 0) return;

        ItemEntity matter = new ItemEntity(level, thrower.getX(), thrower.getY() + 0.5, thrower.getZ(), new ItemStack(BlackItems.DARK_MATTER_SHARD, made));
        matter.setNoPickUpDelay();
        level.addFreshEntity(matter);
        level.sendParticles(ParticleTypes.SCULK_SOUL, thrower.getX(), thrower.getY() + 1.0, thrower.getZ(), 24, 0.6, 0.8, 0.6, 0.02);
        level.sendParticles(ParticleTypes.SQUID_INK, thrower.getX(), thrower.getY() + 1.0, thrower.getZ(), 16, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, thrower.getX(), thrower.getY(), thrower.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    public static boolean forgeable(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBiome(pos).is(Biomes.DEEP_DARK)
                && (level.getBrightness(LightLayer.BLOCK, above) == 0 || onlyRingLight(level, above))
                && level.getBrightness(LightLayer.SKY, above) == 0;
    }

    private static boolean onlyRingLight(Level level, BlockPos center) {
        boolean ring = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-LIGHT_REACH, -LIGHT_REACH, -LIGHT_REACH), center.offset(LIGHT_REACH, LIGHT_REACH, LIGHT_REACH))) {
            BlockState state = level.getBlockState(pos);
            if (state.getLightEmission() <= 0) continue;
            if (!state.is(BrightestDayBlocks.CONSTRUCT_LIGHT)) return false;
            ring = true;
        }
        return ring;
    }

    public static void clang(ServerLevel level, BlockPos pos, ServerPlayer smith) {
        if (!level.getBlockState(pos).is(BlackBlocks.DARK_MATTER_ANVIL)) return;
        level.gameEvent(smith, GameEvent.BLOCK_ACTIVATE, pos);
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.01);
    }

    private DarkMatter() {}
}
