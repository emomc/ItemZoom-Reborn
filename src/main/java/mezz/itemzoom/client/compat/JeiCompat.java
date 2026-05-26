package mezz.itemzoom.client.compat;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IBookmarkOverlay;
import mezz.jei.api.runtime.IIngredientListOverlay;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class JeiCompat {
    public static Optional<IIngredientListOverlay> ingredientListOverlay = Optional.empty();
    public static Optional<IBookmarkOverlay> bookmarkOverlay = Optional.empty();
    public static Rect2i rendering;

    private JeiCompat() {
    }

    public static ItemStack getStackUnderMouse() {
        ItemStack ingredientStack = ingredientListOverlay
                .map(overlay -> overlay.getIngredientUnderMouse(VanillaTypes.ITEM_STACK))
                .orElse(ItemStack.EMPTY);
        if (!ingredientStack.isEmpty()) {
            return ingredientStack;
        }

        return bookmarkOverlay
                .map(overlay -> overlay.getIngredientUnderMouse(VanillaTypes.ITEM_STACK))
                .orElse(ItemStack.EMPTY);
    }

    public static boolean isLoaded() {
        return ingredientListOverlay.isPresent() || bookmarkOverlay.isPresent();
    }
}
