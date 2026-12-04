package dev.amble.core.black;

import dev.amble.blacklantern.BlackBlocks;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.blocks.DeadCarvedPumpkinBlock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A lit Black battery acts like a sculk catalyst that grows soul soil instead of sculk. It is a copy of how sculk
 * spreads: every death beside the battery drops charged cursors near the body. A cursor creeps across the soul soil
 * it has already made until it reaches fresh ground, turns that into soul soil for one point of charge, and now and
 * then grows a wither rose (in place of a shrieker). Sand becomes soul sand, stone blackstone, andesite, granite and
 * diorite basalt, wet sand or dirt mud, and everything else soul soil. Cursors slowly lose charge
 * while they wander over dead ground, so the spread thins out the way sculk does. Soul soil it made is never reworked.
 * The charge per kill is the {@code blackSculkCharge} server config, split into {@code blackSculkBranches} branches.
 */
public final class BlackSculk {
    private static final int BRANCH_MIN = 3;
    private static final int BRANCH_MAX = 6;
    private static final int MAX_CURSORS = 32;
    private static final int WANDER_PER_CHARGE = 4;
    private static final int ROSE_CHANCE = 33;
    private static final Map<BlockPos, List<Cursor>> SPREADERS = new HashMap<>();

    private static final class Cursor {
        BlockPos pos;
        int charge;
        int wander;
        int delay;

        Cursor(BlockPos pos, int charge) {
            this.pos = pos;
            this.charge = charge;
        }
    }

    private BlackSculk() {
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(BlackSculk::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SPREADERS.clear());
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (!state.is(BlackBlocks.DEAD_LOG) || !stack.is(ItemTags.AXES) || player.isSpectator()) return InteractionResult.PASS;
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            BlockPos pos = hit.getBlockPos();
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlock(hit.getBlockPos(), BlackBlocks.STRIPPED_DEAD_LOG.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)), Block.UPDATE_ALL_IMMEDIATE);
            if (!player.isCreative()) stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            return InteractionResult.SUCCESS;
        });
        FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
        flammable.add(BlackBlocks.DEAD_LOG, 5, 5);
        flammable.add(BlackBlocks.STRIPPED_DEAD_LOG, 5, 5);
        flammable.add(BlackBlocks.DEAD_PLANKS, 5, 20);
        flammable.add(BlackBlocks.DEAD_PLANK_STAIRS, 5, 20);
        flammable.add(BlackBlocks.DEAD_PLANK_SLAB, 5, 20);
        flammable.add(BlackBlocks.DEAD_PLANK_FENCE, 5, 20);
        flammable.add(BlackBlocks.DEAD_HAY, 60, 20);
    }

    /**
     * Called for each death within reach of a lit Black battery. Instead of one big cursor at the body, which clumps,
     * the charge is split into several branches dropped a few blocks out in spread-out directions, so the soul soil
     * streaks outward like roots.
     */
    public static void feed(ServerLevel level, BlockPos battery, Vec3 at) {
        BlackLanternConfig config = BlackLanternConfig.get();
        if (!config.blackSculkSpread) return;
        List<Cursor> cursors = SPREADERS.computeIfAbsent(battery.immutable(), pos -> new ArrayList<>());
        RandomSource random = level.getRandom();
        int branches = config.blackSculkBranches;
        int charge = Math.max(1, config.blackSculkCharge / branches);
        BlockPos body = BlockPos.containing(at);
        double offset = random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < branches; i++) {
            double angle = offset + Math.PI * 2.0 * i / branches + (random.nextDouble() - 0.5) * 0.6;
            int reach = random.nextIntBetweenInclusive(BRANCH_MIN, BRANCH_MAX);
            int x = body.getX() + (int) Math.round(Math.cos(angle) * reach);
            int z = body.getZ() + (int) Math.round(Math.sin(angle) * reach);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            if (Math.abs(y - body.getY()) > BRANCH_MAX) y = body.getY() - 1;
            if (cursors.size() < MAX_CURSORS) {
                cursors.add(new Cursor(new BlockPos(x, y, z), charge));
            } else {
                cursors.get(random.nextInt(cursors.size())).charge += charge;
            }
        }
    }

    private static void tick(MinecraftServer server) {
        if (SPREADERS.isEmpty()) return;
        if (!BlackLanternConfig.get().blackSculkSpread) {
            SPREADERS.clear();
            return;
        }
        ServerLevel level = server.overworld();
        RandomSource random = level.getRandom();
        SPREADERS.entrySet().removeIf(entry -> {
            BlockPos battery = entry.getKey();
            List<Cursor> cursors = entry.getValue();
            cursors.removeIf(cursor -> !step(level, battery, cursor, random));
            return cursors.isEmpty();
        });
    }

    /** Advances one cursor. Returns false once it has spent its charge. */
    private static boolean step(ServerLevel level, BlockPos battery, Cursor cursor, RandomSource random) {
        if (cursor.delay-- > 0) return true;
        cursor.delay = random.nextInt(2);
        if (!loaded(level, cursor.pos)) return true;

        if (spreadable(level, cursor.pos)) {
            infect(level, cursor.pos, random);
            cursor.charge--;
            return cursor.charge > 0;
        }

        List<BlockPos> fresh = new ArrayList<>();
        List<BlockPos> dead = new ArrayList<>();
        for (BlockPos next : BlockPos.betweenClosed(cursor.pos.offset(-1, -1, -1), cursor.pos.offset(1, 1, 1))) {
            if (next.equals(cursor.pos) || !loaded(level, next) || !inRange(battery, next)) continue;
            if (spreadable(level, next)) {
                fresh.add(next.immutable());
            } else if (dead(level.getBlockState(next)) && exposed(level, next)) {
                dead.add(next.immutable());
            }
        }
        if (!fresh.isEmpty()) {
            cursor.pos = fresh.get(random.nextInt(fresh.size()));
            infect(level, cursor.pos, random);
            cursor.charge--;
        } else if (!dead.isEmpty()) {
            cursor.pos = dead.get(random.nextInt(dead.size()));
            if (++cursor.wander >= WANDER_PER_CHARGE) {
                cursor.wander = 0;
                cursor.charge--;
            }
        } else {
            cursor.charge--;
        }
        return cursor.charge > 0;
    }

    /** The withering never reaches further than {@code blackSculkRange} blocks from its battery. */
    private static boolean inRange(BlockPos battery, BlockPos pos) {
        long dx = pos.getX() - battery.getX();
        long dz = pos.getZ() - battery.getZ();
        long range = BlackLanternConfig.get().blackSculkRange;
        return dx * dx + dz * dz <= range * range;
    }

    /** Ground the infection can take: anything sculk could grow over, plus wood, crops, moss and clay, as long as it touches open air. */
    private static boolean spreadable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return (state.is(BlockTags.SCULK_REPLACEABLE) || living(state)) && !dead(state) && exposed(level, pos);
    }

    private static boolean living(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_STAIRS)
                || state.is(BlockTags.WOODEN_SLABS) || state.is(BlockTags.WOODEN_FENCES) || state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)
                || state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN) || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.CLAY) || state.is(Blocks.HAY_BLOCK);
    }

    /** What the infection leaves behind. Cursors travel across these and never rework them. */
    private static boolean dead(BlockState state) {
        return state.is(Blocks.SOUL_SOIL) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.MUD)
                || state.is(Blocks.BLACKSTONE) || state.is(Blocks.BASALT)
                || state.is(BlackBlocks.DEAD_LOG) || state.is(BlackBlocks.STRIPPED_DEAD_LOG)
                || state.is(BlackBlocks.DEAD_PLANKS) || state.is(BlackBlocks.DEAD_HAY)
                || state.is(BlackBlocks.DEAD_PLANK_STAIRS) || state.is(BlackBlocks.DEAD_PLANK_SLAB) || state.is(BlackBlocks.DEAD_PLANK_FENCE)
                || state.is(BlackBlocks.DEAD_MELON) || state.is(BlackBlocks.DEAD_PUMPKIN)
                || state.is(BlackBlocks.DEAD_CARVED_PUMPKIN) || state.is(BlackBlocks.DEAD_JACK_O_LANTERN)
                || state.is(BlackBlocks.SOUL_MOSS) || state.is(BlackBlocks.SOUL_CLAY);
    }

    /** What a block withers into: sand to soul sand, stone to blackstone, andesite, granite and diorite to basalt, anything else to soul soil. Wet sand or dirt becomes mud. */
    private static BlockState withered(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            boolean stripped = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("stripped_");
            Block log = stripped ? BlackBlocks.STRIPPED_DEAD_LOG : BlackBlocks.DEAD_LOG;
            return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Y));
        }
        if (state.is(Blocks.HAY_BLOCK)) {
            return BlackBlocks.DEAD_HAY.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getOptionalValue(RotatedPillarBlock.AXIS).orElse(Direction.Axis.Y));
        }
        if (state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN)) {
            Block carved = state.is(Blocks.JACK_O_LANTERN) ? BlackBlocks.DEAD_JACK_O_LANTERN : BlackBlocks.DEAD_CARVED_PUMPKIN;
            return carved.defaultBlockState().setValue(DeadCarvedPumpkinBlock.FACING, state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH));
        }
        if (state.is(BlockTags.WOODEN_STAIRS)) return copied(state, BlackBlocks.DEAD_PLANK_STAIRS);
        if (state.is(BlockTags.WOODEN_SLABS)) return copied(state, BlackBlocks.DEAD_PLANK_SLAB);
        if (state.is(BlockTags.WOODEN_FENCES)) return copied(state, BlackBlocks.DEAD_PLANK_FENCE);
        if (state.is(BlockTags.PLANKS)) return BlackBlocks.DEAD_PLANKS.defaultBlockState();
        if (state.is(Blocks.MELON)) return BlackBlocks.DEAD_MELON.defaultBlockState();
        if (state.is(Blocks.PUMPKIN)) return BlackBlocks.DEAD_PUMPKIN.defaultBlockState();
        if (state.is(Blocks.MOSS_BLOCK)) return BlackBlocks.SOUL_MOSS.defaultBlockState();
        if (state.is(Blocks.CLAY)) return BlackBlocks.SOUL_CLAY.defaultBlockState();
        boolean wet = level.getFluidState(pos.above()).is(FluidTags.WATER);
        if (state.is(BlockTags.SAND)) return (wet ? Blocks.MUD : Blocks.SOUL_SAND).defaultBlockState();
        if (state.is(BlockTags.DIRT)) return (wet ? Blocks.MUD : Blocks.SOUL_SOIL).defaultBlockState();
        if (state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE)) return Blocks.BLACKSTONE.defaultBlockState();
        if (state.is(Blocks.ANDESITE) || state.is(Blocks.GRANITE) || state.is(Blocks.DIORITE)) return Blocks.BASALT.defaultBlockState();
        return Blocks.SOUL_SOIL.defaultBlockState();
    }

    /** The dead block with every shared property of the original, so stairs keep their facing, slabs their half, and fences their connections. */
    private static BlockState copied(BlockState from, Block to) {
        BlockState result = to.defaultBlockState();
        for (Property<?> property : from.getProperties()) {
            if (result.hasProperty(property)) result = copy(from, result, property);
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    /** Touches open air, or a plant such as grass or a flower, which the infection clears as it passes. */
    private static boolean exposed(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState next = level.getBlockState(pos.relative(direction));
            if (next.isAir() || plant(next) || next.getFluidState().is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private static boolean plant(BlockState state) {
        return state.getFluidState().isEmpty() && !state.is(Blocks.WITHER_ROSE)
                && (state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS));
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())) != null;
    }

    /** Withers one block, clears any plant on it, and sometimes grows a wither rose in place of a shrieker. */
    private static void infect(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        BlockState top = level.getBlockState(above);
        if (plant(top)) level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        BlockState result = withered(level, pos, level.getBlockState(pos));
        level.setBlock(pos, result, Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.0);
        level.playSound(null, pos, result.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.4F, 0.8F + random.nextFloat() * 0.2F);

        boolean rooted = result.is(Blocks.SOUL_SOIL) || result.is(Blocks.SOUL_SAND) || result.is(Blocks.MUD);
        if (rooted && random.nextInt(ROSE_CHANCE) == 0 && level.getBlockState(above).isAir()) {
            level.setBlock(above, Blocks.WITHER_ROSE.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
