package za.co.neroland.nerotrees.ancestor;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.block.AncestorHeartBlock;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.block.SapVeinBlock;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.Roots;

/**
 * What the middle of the great Heart knows: whose it was, what its seed passes on, and the way its sap runs. It does not
 * need the tree above it. Whoever reaches it first gets the Ancestor Seed; who that was is not kept.
 */
public class AncestorHeartEntity extends BlockEntity {

    private static final String KEPT = "ancestor";
    private static final int BEAT = 40;
    private static final int HEARD = 24;
    /** The light passes one stop of the way in so many ticks. */
    private static final int EVERY = 2;
    private static final int SHINES = 3;
    private static final int RIPENS = 200;
    private static final int LOOKS = 60;

    private CompoundTag story = new CompoundTag();
    /** From this block to the Heart of the tree. */
    private int dx;
    private int dy;
    private int dz;
    private boolean taken;
    /** Where the larders are, as cells from the Heart of the tree: their fruit ripens again. */
    private int[] larders = new int[0];
    /** The light on its way up; only in memory. */
    private @Nullable List<Roots.Stop> way;
    private int at;

    public AncestorHeartEntity(BlockPos pos, BlockState state) {
        super(AncestorContent.HEART_ENTITY.get(), pos, state);
    }

    /** @param tree where the Heart of the tree is */
    void belongs(AncestorStory to, Roots roots, BlockPos tree) {
        larders = roots.rooms(Hall.LARDER).stream().mapToInt(Integer::intValue).toArray();
        story = to.save();
        dx = tree.getX() - worldPosition.getX();
        dy = tree.getY() - worldPosition.getY();
        dz = tree.getZ() - worldPosition.getZ();
        setChanged();
    }

    public boolean taken() {
        return taken;
    }

    public void tick(ServerLevel level) {
        if (level.getGameTime() % RIPENS == 0) {
            ripen(level);
        }
        List<Roots.Stop> now = way;
        if (now != null) {
            if (level.getGameTime() % EVERY == 0) {
                if (at < now.size()) {
                    light(level, now.get(at++));
                } else {
                    way = null;
                }
            }
            return;
        }
        long time = level.getGameTime();
        if (time % BEAT == 0 && level.hasNearbyAlivePlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, HEARD)) {
            level.playSound(null, worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, taken ? 0.5F : 1.4F,
                    taken ? 0.6F : 0.8F);
            if (!taken) {
                level.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                        worldPosition.getZ() + 0.5, 30, 2.6, 2.6, 2.6, 0.1);
            }
        }
    }

    /** Now and then a fruit in a larder is ripe again. */
    private void ripen(ServerLevel level) {
        for (int cell : larders) {
            BlockPos middle = worldPosition.offset(dx, dy, dz).offset(Cells.x(cell), Cells.y(cell) + 4, Cells.z(cell));
            for (int i = 0; i < LOOKS; i++) {
                BlockPos pos = middle.offset(level.getRandom().nextInt(17) - 8, level.getRandom().nextInt(9) - 3,
                        level.getRandom().nextInt(17) - 8);
                if (!level.isLoaded(pos)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.getBlock().getStateDefinition().getProperty("ripe") instanceof BooleanProperty ripe
                        && !state.getValue(ripe)) {
                    level.setBlock(pos, state.setValue(ripe, true), Block.UPDATE_CLIENTS);
                    break;
                }
            }
        }
    }

    /** Somebody has come all the way down. */
    public void touched(ServerLevel level, ServerPlayer who) {
        if (taken) {
            who.sendOverlayMessage(Component.translatable("nerotrees.ancestor.taken"));
            return;
        }
        AncestorStory of = AncestorStory.load(story);
        if (of == null) {
            return;
        }
        taken = true;
        setChanged();
        Block.popResource(level, who.blockPosition(), seed(of));
        who.giveExperiencePoints(250);
        TreeMilestones.record(who, TreeMilestones.HEART_REACHED);
        who.sendOverlayMessage(Component.translatable("nerotrees.ancestor.seed_given"));
        way = new Roots(of.plan()).vein();
        at = 0;
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 0.7F);
        level.playSound(null, worldPosition, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.4F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 90, 1.5, 1.5, 1.5, 0.22);
        int reach = AncestorHeartBlock.REACH;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-reach, -reach, -reach),
                worldPosition.offset(reach, reach, reach))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof AncestorHeartBlock) {
                level.setBlock(pos, state.setValue(AncestorHeartBlock.AWAKE, false),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Its seed grows into a tree with the same body and face, the same leaves, and one gift. */
    private static ItemStack seed(AncestorStory of) {
        ItemStack out = new ItemStack(AncestorContent.ANCESTOR_SEED.get());
        new SeedTraits(Optional.of(of.seed()), Optional.of(of.leaves()), Optional.of(of.gift()),
                Optional.of(of.species())).put(out);
        return out;
    }

    private void light(ServerLevel level, Roots.Stop stop) {
        BlockPos middle = worldPosition.offset(dx, dy, dz).offset(Math.round(stop.x()), Math.round(stop.y()), Math.round(stop.z()));
        if (!level.isLoaded(middle)) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-SHINES, -SHINES, -SHINES),
                middle.offset(SHINES, SHINES, SHINES))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof SapVeinBlock vein) {
                vein.shine(level, pos.immutable(), state);
            } else if (state.getBlock() instanceof SapDoorBlock && !state.getValue(SapDoorBlock.OPEN)) {
                SapDoorBlock.openFor(level, pos.immutable());
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, middle.getX() + 0.5, middle.getY() + 0.5, middle.getZ() + 0.5, 6, 0.7, 0.7,
                0.7, 0.03);
        if (at % 4 == 0) {
            level.playSound(null, middle, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F,
                    0.6F + 0.9F * at / Math.max(1, way == null ? 1 : way.size()));
        }
    }

    private void read(CompoundTag tag) {
        story = Tags.part(tag, "story");
        dx = Tags.number(tag, "x", 0);
        dy = Tags.number(tag, "y", 0);
        dz = Tags.number(tag, "z", 0);
        larders = Tags.ints(tag, "larders");
        taken = Tags.number(tag, "taken", 0) != 0;
    }

    private CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.put("story", story.copy());
        tag.putInt("x", dx);
        tag.putInt("y", dy);
        tag.putInt("z", dz);
        tag.putIntArray("larders", larders);
        tag.putInt("taken", taken ? 1 : 0);
        return tag;
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        read(input.read(KEPT, CompoundTag.CODEC).orElseGet(CompoundTag::new));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(KEPT, CompoundTag.CODEC, write());
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(Tags.part(tag, KEPT));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(KEPT, write());
    }
    *///?}

    /** For tests and world generation: the species it was. */
    public @Nullable Identifier species() {
        AncestorStory of = AncestorStory.load(story);
        return of == null ? null : of.species();
    }
}
