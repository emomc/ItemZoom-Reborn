package mezz.itemzoom;

import mezz.itemzoom.client.Constants;
import mezz.itemzoom.client.ItemZoomOverlay;
import mezz.itemzoom.client.KeyBindings;
import mezz.itemzoom.client.config.Config;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Constants.MOD_ID)
public class ItemZoom {
    public ItemZoom(IEventBus modEventBus, ModContainer modContainer) {
        Config config = new Config();
        modContainer.registerConfig(ModConfig.Type.CLIENT, config.getConfigSpec());

        KeyBindings keyBindings = new KeyBindings();
        ItemZoomOverlay overlay = new ItemZoomOverlay(config, keyBindings);

        modEventBus.addListener((RegisterKeyMappingsEvent event) -> keyBindings.register(event));
        NeoForge.EVENT_BUS.register(overlay);
    }
}
