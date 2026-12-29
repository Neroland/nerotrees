package za.co.neroland.nerotrees.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import za.co.neroland.nerotrees.network.ClientSink;
import za.co.neroland.nerotrees.registry.ModDataComponents;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.rings.Reading;

/** A slice of a trunk with all its rings. Using it opens them. */
public class RingSliceItem extends HintItem {

    public RingSliceItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Reading reading) {
        ItemStack stack = new ItemStack(RingContent.RING_SLICE.get());
        ModDataComponents.setReading(stack, reading);
        return stack;
    }

    @Override
    //? if >=1.21.2 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        Reading reading = ModDataComponents.reading(stack);
        if (reading != null && level.isClientSide()) {
            ClientSink.Holder.get().reading(reading, false);
        }
        //? if >=1.21.2 {
        return reading == null ? InteractionResult.PASS : InteractionResult.SUCCESS;
        //?} else {
        /*return reading == null ? net.minecraft.world.InteractionResultHolder.pass(stack)
                : net.minecraft.world.InteractionResultHolder.success(stack);
        *///?}
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        Reading reading = ModDataComponents.reading(stack);
        if (reading == null) {
            lines.accept(Component.translatable("tooltip.nerotrees.slice.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.accept(Component.translatable("tooltip.nerotrees.slice", Component.translatable(
                        "species." + reading.species().getNamespace() + "." + reading.species().getPath()),
                Component.translatable("nerotrees.stage." + reading.stage().id()), reading.lived())
                .withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
