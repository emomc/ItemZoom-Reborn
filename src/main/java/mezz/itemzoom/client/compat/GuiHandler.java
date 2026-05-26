package mezz.itemzoom.client.compat;

import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import net.minecraft.client.renderer.Rect2i;

import java.util.Collection;
import java.util.Collections;

public class GuiHandler implements IGlobalGuiHandler {
    @Override
    public Collection<Rect2i> getGuiExtraAreas() {
        if (JeiCompat.rendering != null) {
            return Collections.singleton(JeiCompat.rendering);
        }
        return Collections.emptySet();
    }
}
