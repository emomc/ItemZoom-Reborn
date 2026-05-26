package mezz.itemzoom.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "keybinds"));

    public final KeyMapping toggle;
    public final KeyMapping hold;
    public final KeyMapping zoomIn;
    public final KeyMapping zoomOut;

    public KeyBindings() {
        InputConstants.Key zKey = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Z);
        InputConstants.Key none = InputConstants.UNKNOWN;

        toggle = new KeyMapping("key.itemzoom.toggle", KeyConflictContext.GUI, KeyModifier.SHIFT, zKey, CATEGORY);
        hold = new KeyMapping("key.itemzoom.hold", KeyConflictContext.GUI, KeyModifier.NONE, none, CATEGORY);
        zoomIn = new KeyMapping("key.itemzoom.zoom.in", KeyConflictContext.GUI, KeyModifier.NONE, none, CATEGORY);
        zoomOut = new KeyMapping("key.itemzoom.zoom.out", KeyConflictContext.GUI, KeyModifier.NONE, none, CATEGORY);
    }

    public void register(RegisterKeyMappingsEvent event) {
        event.register(toggle);
        event.register(hold);
        event.register(zoomIn);
        event.register(zoomOut);
    }
}
