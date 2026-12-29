package za.co.neroland.nerotrees.graft;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** A cut branch of one species, to tie to another tree. */
public class GraftItem extends Item {

    private final String species;

    public GraftItem(Properties properties, String species) {
        super(properties);
        this.species = species;
    }

    public Identifier species() {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, species);
    }

    /** Whether it brings the next food to a Larder Tree. */
    public boolean larder() {
        return species.equals("larder_tree");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.nerotrees.graft",
                Component.translatable("species.nerotrees." + species)).withStyle(ChatFormatting.GRAY));
        if (larder()) {
            lines.accept(Component.translatable("tooltip.nerotrees.graft_larder").withStyle(ChatFormatting.GRAY));
        }
    }
}
