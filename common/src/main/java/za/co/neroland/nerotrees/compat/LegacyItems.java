package za.co.neroland.nerotrees.compat;

// Before 1.20.5 a stack is worn down with a callback and used up by hand; on those lines the build points the newer
// calls here (see the renames in stonecutter.gradle.kts).
//? if <1.20.5 {
/*import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LegacyItems {

    private LegacyItems() {
    }

    public static void hurt(ItemStack worn, int amount, LivingEntity who, EquipmentSlot slot) {
        worn.hurtAndBreak(amount, who, broken -> broken.broadcastBreakEvent(slot));
    }

    public static void consume(ItemStack stack, int amount, LivingEntity who) {
        if (!(who instanceof Player player) || !player.getAbilities().instabuild) {
            stack.shrink(amount);
        }
    }

    public static EquipmentSlot slot(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }
}
*///?}
