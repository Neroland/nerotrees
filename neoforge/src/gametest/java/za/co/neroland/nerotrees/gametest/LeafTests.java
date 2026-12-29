package za.co.neroland.nerotrees.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerotrees.leaves.LeafGifts;
import za.co.neroland.nerotrees.registry.content.WildContent;

/** What the leaves of Minecraft give; cherry, acacia and azalea are in {@link GroveTests#leavesGive}. */
final class LeafTests {

    private LeafTests() {
    }

    /** Oak drops an apple now and then, birch its bark, and a mangrove leaf under water a breath. */
    static void whenBroken(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            field.check(found(field, Blocks.OAK_LEAVES, Items.APPLE, 6_000), "no apple from six thousand oak leaves");
            field.check(found(field, Blocks.BIRCH_LEAVES, WildContent.PAPER_BARK.get(), 400), "no bark from birch leaves");
            field.check(!found(field, Blocks.PALE_OAK_LEAVES, Items.APPLE, 2_000), "apples from any leaves");

            field.player.setAirSupply(100);
            LeafGifts.broken(field.level, field.player, field.heart, Blocks.MANGROVE_LEAVES.defaultBlockState());
            field.check(field.player.getAirSupply() == 100, "a breath above water");
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(-1, 0, -1), field.heart.offset(3, 3, 1))) {
                field.level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            field.player.setPos(field.heart.getX() + 1.5, field.heart.getY(), field.heart.getZ() + 0.5);
            field.player.baseTick();
            field.check(field.player.isUnderWater(), "the player is not under water");
            int air = field.player.getAirSupply();
            LeafGifts.broken(field.level, field.player, field.heart, Blocks.MANGROVE_LEAVES.defaultBlockState());
            field.check(field.player.getAirSupply() == air + 60, "no breath: " + air + ", " + field.player.getAirSupply());
        }).start();
    }

    private static boolean found(Field field, Block leaf, Item gift, int tries) {
        for (int i = 0; i < tries; i++) {
            LeafGifts.broken(field.level, field.player, field.heart, leaf.defaultBlockState());
        }
        boolean out = false;
        for (ItemEntity item : field.level.getEntitiesOfClass(ItemEntity.class, new AABB(field.heart).inflate(3))) {
            out |= item.getItem().is(gift);
            item.discard();
        }
        return out;
    }

    /** Jungle leaves fill a bottle in the rain, and stay wet a while after it. */
    static void wetLeavesFillABottle(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            field.level.setBlockAndUpdate(field.heart, Blocks.JUNGLE_LEAVES.defaultBlockState());
            field.level.setRainLevel(0);
            field.use(new ItemStack(Items.GLASS_BOTTLE), field.heart);
            field.check(field.player.getMainHandItem().is(Items.GLASS_BOTTLE), "dry leaves fill a bottle");
            field.level.setRainLevel(1);
            field.check(field.level.isRaining(), "it does not rain");
            field.use(new ItemStack(Items.GLASS_BOTTLE), field.heart);
            field.check(field.player.getMainHandItem().is(Items.POTION), "wet leaves fill no bottle");
            field.level.setRainLevel(0);
        }).start();
    }

    /** Bone meal under a dark oak raises a mushroom, and none under the open sky. */
    static void darkOaksRaiseMushrooms(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos ground = field.heart.below();
        field.steps().now(() -> {
            field.level.setBlockAndUpdate(ground, Blocks.PODZOL.defaultBlockState());
            field.check(!raised(field, ground), "a mushroom under the sky");
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(-2, 6, -2), field.heart.offset(2, 6, 2))) {
                field.level.setBlockAndUpdate(pos, Blocks.DARK_OAK_LEAVES.defaultBlockState());
            }
            field.check(raised(field, ground), "no mushroom after sixty tries");
        }).start();
    }

    private static boolean raised(Field field, BlockPos ground) {
        for (int i = 0; i < 60; i++) {
            field.use(new ItemStack(Items.BONE_MEAL), ground);
            if (field.level.getBlockState(ground.above()).is(Blocks.RED_MUSHROOM)
                    || field.level.getBlockState(ground.above()).is(Blocks.BROWN_MUSHROOM)) {
                return true;
            }
        }
        return false;
    }

    /** The same fall hurts half as much on spruce leaves as on others. */
    static void spruceIsSoft(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            float hard = hurt(field, Blocks.OAK_LEAVES);
            float soft = hurt(field, Blocks.SPRUCE_LEAVES);
            field.check(hard > 4 && soft > 0 && soft <= hard / 2 + 1, "a fall hurts " + soft + " instead of " + hard);
        }).start();
    }

    private static float hurt(Field field, Block on) {
        Zombie zombie = EntityTypes.ZOMBIE.create(field.level, EntitySpawnReason.COMMAND);
        zombie.setPos(field.heart.getX() + 0.5, field.heart.getY() + 1, field.heart.getZ() + 0.5);
        on.fallOn(field.level, on.defaultBlockState(), field.heart, zombie, 15);
        return ((LivingEntity) zombie).getMaxHealth() - zombie.getHealth();
    }

    /** Pale oak leaves rustle at night when something hunts beside them, and only then. */
    static void paleOaksWarn(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            field.check(!LeafGifts.hunted(field.level, field.heart), "they warn of nothing");
            Zombie zombie = EntityTypes.ZOMBIE.create(field.level, EntitySpawnReason.COMMAND);
            zombie.setNoAi(true);
            zombie.setPos(field.heart.getX() + 3.5, field.heart.getY(), field.heart.getZ() + 0.5);
            field.level.addFreshEntity(zombie);
            field.check(LeafGifts.hunted(field.level, field.heart), "they do not warn of a zombie");
            field.check(!LeafGifts.hunted(field.level, field.heart.offset(20, 0, 0)), "they warn too far away");
            zombie.discard();
        }).start();
    }
}
