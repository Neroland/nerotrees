package za.co.neroland.nerotrees.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** What the great Heart gives: it grows into the Ancestor's own species again, with its body and face. */
public class AncestorSeedItem extends Item {

    public AncestorSeedItem(Properties properties) {
        super(properties);
    }

    private static @Nullable Identifier species(ItemStack stack) {
        return SeedTraits.of(stack).species().filter(id -> SpeciesContent.of(id.getPath()) != null).orElse(null);
    }

    /** The seed of its species does the planting. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Identifier species = species(context.getItemInHand());
        Item plain = SpeciesContent.of(species == null ? "heartoak" : species.getPath()).seed().get();
        return plain.useOn(context);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.nerotrees.ancestor_seed.tooltip").withStyle(ChatFormatting.GRAY));
        Identifier species = species(stack);
        if (species != null) {
            lines.accept(Component.translatable("tooltip.nerotrees.ancestor", TreeBlockItem.name(species))
                    .withStyle(ChatFormatting.AQUA));
        }
        SeedTraits traits = SeedTraits.of(stack);
        if (traits.gift().isPresent() && !traits.gift().equals(traits.species())) {
            lines.accept(Component.translatable("tooltip.nerotrees.ancestor_gift", TreeBlockItem.name(traits.gift().get()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
