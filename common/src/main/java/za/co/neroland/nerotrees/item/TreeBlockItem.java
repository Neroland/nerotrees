package za.co.neroland.nerotrees.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** The item of a NeroTrees block. A seed also says what it inherited. */
public class TreeBlockItem extends BlockItem {

    private final String tooltip;

    public TreeBlockItem(Block block, Properties properties) {
        this(block, properties, "");
    }

    /** @param tooltip the key of its grey line, or empty for none */
    public TreeBlockItem(Block block, Properties properties, String tooltip) {
        super(block, properties);
        this.tooltip = tooltip;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        if (!tooltip.isEmpty()) {
            lines.accept(Component.translatable(tooltip).withStyle(ChatFormatting.GRAY));
        }
        SeedTraits traits = SeedTraits.of(stack);
        traits.leaves().ifPresent(id -> lines.accept(Component.translatable("tooltip.nerotrees.cross",
                name(id), name(traits.gift().orElse(id))).withStyle(ChatFormatting.LIGHT_PURPLE)));
        traits.seed().ifPresent(seed -> lines.accept(
                Component.translatable("tooltip.nerotrees.same").withStyle(ChatFormatting.LIGHT_PURPLE)));
    }

    private static Component name(net.minecraft.resources.Identifier species) {
        return Component.translatable("species." + species.getNamespace() + "." + species.getPath());
    }
}
