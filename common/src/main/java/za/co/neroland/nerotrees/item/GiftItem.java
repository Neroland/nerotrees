package za.co.neroland.nerotrees.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
//? if >=1.20.5
import net.minecraft.core.Holder;
//? if >=1.21.2 {
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;
//?}

/** What a tree bore, once it is picked: its grey line, and what it does to who eats it. */
public class GiftItem extends Item {

    private final String tooltip;

    /** @param tooltip the key of its grey line */
    public GiftItem(Properties properties, String tooltip) {
        super(properties);
        this.tooltip = tooltip;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable(tooltip).withStyle(ChatFormatting.GRAY));
    }

    /** Food for {@code hunger} half drumsticks. */
    public static Properties food(Properties properties, int hunger, float saturation) {
        return properties.food(new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation).build());
    }

    /** Food that takes poison away. */
    public static Properties antidote(Properties properties, int hunger, float saturation) {
        FoodProperties food = always(hunger, saturation);
        //? if >=1.21.2 {
        return properties.food(food, Consumables.defaultFood()
                .onConsume(new RemoveStatusEffectsConsumeEffect(MobEffects.POISON)).build());
        //?} else {
        /*return properties.food(food);
        *///?}
    }

    /** Food that brings an effect for {@code seconds}. */
    //? if >=1.20.5 {
    public static Properties food(Properties properties, int hunger, float saturation, Holder<MobEffect> effect,
            int seconds) {
    //?} else {
    /*public static Properties food(Properties properties, int hunger, float saturation, MobEffect effect, int seconds) {
    *///?}
        //? if >=1.21.2 {
        Consumable eaten = Consumables.defaultFood()
                .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(effect, seconds * 20))).build();
        return properties.food(always(hunger, saturation), eaten);
        //?} else if >=1.20.5 {
        /*return properties.food(new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation)
                .alwaysEdible().effect(new MobEffectInstance(effect, seconds * 20), 1).build());
        *///?} else {
        /*return properties.food(new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation).alwaysEat()
                .effect(new MobEffectInstance(effect, seconds * 20), 1).build());
        *///?}
    }

    private static FoodProperties always(int hunger, float saturation) {
        return new FoodProperties.Builder().nutrition(hunger).saturationModifier(saturation).alwaysEdible().build();
    }

    // Before 1.21.2 food cannot take an effect away by itself.
    //? if <1.21.2 {
    /*@Override
    public ItemStack finishUsingItem(ItemStack stack, net.minecraft.world.level.Level level,
            net.minecraft.world.entity.LivingEntity eater) {
        if (!level.isClientSide() && tooltip.endsWith("honeycomb_pod.tooltip")) {
            eater.removeEffect(MobEffects.POISON);
        }
        return super.finishUsingItem(stack, level, eater);
    }
    *///?}
}
