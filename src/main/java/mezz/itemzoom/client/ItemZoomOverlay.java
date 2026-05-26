package mezz.itemzoom.client;

import com.mojang.blaze3d.platform.InputConstants;
import mezz.itemzoom.client.compat.JeiCompat;
import mezz.itemzoom.client.config.Config;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

public class ItemZoomOverlay {
    private final Config config;
    private final KeyBindings keyBindings;
    private boolean enableKeyHeld;

    public ItemZoomOverlay(Config config, KeyBindings keyBindings) {
        this.config = config;
        this.keyBindings = keyBindings;
    }

    @SubscribeEvent
    public void onKeyPressed(ScreenEvent.KeyPressed.Post event) {
        InputConstants.Key input = InputConstants.Type.KEYSYM.getOrCreate(event.getKeyCode());
        if (handleInput(input)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onKeyReleased(ScreenEvent.KeyReleased.Post event) {
        InputConstants.Key input = InputConstants.Type.KEYSYM.getOrCreate(event.getKeyCode());
        if (handleInputReleased(input)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        InputConstants.Key input = InputConstants.Type.MOUSE.getOrCreate(event.getButton());
        if (handleInput(input)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        InputConstants.Key input = InputConstants.Type.MOUSE.getOrCreate(event.getButton());
        if (handleInputReleased(input)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onContainerForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!config.isToggledEnabled() && !enableKeyHeld) {
            return;
        }

        AbstractContainerScreen<?> screen = event.getContainerScreen();
        int hoverX = event.getMouseX();
        int hoverY = event.getMouseY();

        ItemStack jeiStack = JeiCompat.getStackUnderMouse();
        boolean hoveringJeiStack = !jeiStack.isEmpty();
        ItemStack itemStack = jeiStack;

        Slot hoveredSlot = screen.getHoveredSlot();
        if (!hoveringJeiStack) {
            if (hoveredSlot == null || !hoveredSlot.hasItem() || config.isJeiOnly()) {
                return;
            }

            itemStack = hoveredSlot.getItem();
            hoverX = screen.getGuiLeft() + hoveredSlot.x + 8;
            hoverY = screen.getGuiTop() + hoveredSlot.y + 8;
        }

        Rect2i renderArea = getRenderingArea(screen, hoverX);
        if (renderArea.contains(hoverX, hoverY)) {
            return;
        }

        Rect2i localRenderArea = toContainerLocalArea(screen, renderArea);
        if (renderZoomedStack(event.getGuiGraphics(), itemStack, localRenderArea, Minecraft.getInstance())) {
            JeiCompat.rendering = renderArea;
        }
    }

    @SubscribeEvent
    public void onScreenRendered(ScreenEvent.Render.Post event) {
        JeiCompat.rendering = null;
    }

    private boolean handleInput(InputConstants.Key input) {
        if (keyBindings.toggle.isActiveAndMatches(input)) {
            config.toggleEnabled();
            return true;
        }
        if (keyBindings.zoomIn.isActiveAndMatches(input)) {
            config.increaseZoom();
            return true;
        }
        if (keyBindings.zoomOut.isActiveAndMatches(input)) {
            config.decreaseZoom();
            return true;
        }
        if (keyBindings.hold.isActiveAndMatches(input)) {
            enableKeyHeld = true;
            return true;
        }
        return false;
    }

    private boolean handleInputReleased(InputConstants.Key input) {
        if (keyBindings.hold.isActiveAndMatches(input)) {
            enableKeyHeld = false;
            return true;
        }
        return false;
    }

    private Rect2i getRenderingArea(AbstractContainerScreen<?> screen, int mouseX) {
        Minecraft minecraft = Minecraft.getInstance();
        int guiRight = screen.getGuiLeft() + screen.getXSize();
        int spaceOnLeft = screen.getGuiLeft();
        int spaceOnRight = minecraft.getWindow().getGuiScaledWidth() - guiRight;

        boolean renderLeft;
        if (mouseX < screen.getGuiLeft()) {
            renderLeft = false;
        } else if (mouseX > guiRight) {
            renderLeft = true;
        } else {
            renderLeft = (spaceOnLeft * 1.1) >= spaceOnRight;
        }

        int y = screen.getGuiTop();
        int height = screen.getYSize();
        if (renderLeft) {
            return new Rect2i(0, y, spaceOnLeft, height);
        }
        return new Rect2i(guiRight, y, spaceOnRight, height);
    }

    private Rect2i toContainerLocalArea(AbstractContainerScreen<?> screen, Rect2i screenArea) {
        return new Rect2i(
                screenArea.getX() - screen.getGuiLeft(),
                screenArea.getY() - screen.getGuiTop(),
                screenArea.getWidth(),
                screenArea.getHeight()
        );
    }

    private boolean renderZoomedStack(
            GuiGraphicsExtractor guiGraphics,
            ItemStack itemStack,
            Rect2i availableArea,
            Minecraft minecraft
    ) {
        int availableAreaX = availableArea.getX();
        int availableAreaY = availableArea.getY();
        int availableAreaWidth = availableArea.getWidth();
        int availableAreaHeight = availableArea.getHeight();

        float requestedScale = config.getZoomAmount() / 100f * availableAreaWidth / 17f;
        float scale = requestedScale;
        if (config.crispScaling()) {
            scale = Math.max(1, (int) Math.floor(requestedScale));
        }
        if (scale <= 2.0f) {
            return false;
        }

        int renderWidth = Math.round(scale * 16);
        int renderHeight = Math.round(scale * 16);
        float xPosition = availableAreaX + ((availableAreaWidth - renderWidth) / 2f);
        float yPosition = availableAreaY + ((availableAreaHeight - renderHeight) / 2f);
        if (config.crispScaling()) {
            xPosition = (int) Math.floor(xPosition);
            yPosition = (int) Math.floor(yPosition);
        }

        Matrix3x2fStack pose = guiGraphics.pose();
        pose.pushMatrix();
        pose.translate(xPosition, yPosition);
        renderHighResolutionItem(guiGraphics, itemStack, renderWidth, renderHeight, scale, minecraft);
        pose.popMatrix();

        pose.pushMatrix();
        pose.translate(xPosition, yPosition);
        pose.scale(scale, scale);
        renderItemOverlay(guiGraphics, itemStack, minecraft);
        pose.popMatrix();

        if (config.showHelpText()) {
            drawHelpText(guiGraphics, availableArea, scale, minecraft);
        }
        return true;
    }

    private void renderHighResolutionItem(
            GuiGraphicsExtractor guiGraphics,
            ItemStack itemStack,
            int renderWidth,
            int renderHeight,
            float scale,
            Minecraft minecraft
    ) {
        ZoomedItemStackRenderState renderState = new ZoomedItemStackRenderState(scale, renderWidth, renderHeight);
        minecraft.getItemModelResolver().updateForTopItem(
                renderState,
                itemStack,
                ItemDisplayContext.GUI,
                minecraft.level,
                minecraft.player,
                0
        );
        renderState.appendModelIdentityElement("itemzoom");
        renderState.appendModelIdentityElement(renderWidth + "x" + renderHeight);

        int slotX = Math.round((renderWidth / 2.0f) - 8.0f);
        int slotY = Math.round((renderHeight / 2.0f) - 8.0f);
        GuiItemRenderState itemRenderState = new GuiItemRenderState(
                new Matrix3x2f(guiGraphics.pose()),
                renderState,
                slotX,
                slotY,
                guiGraphics.peekScissorStack()
        );
        guiGraphics.guiRenderState.addItem(itemRenderState);
    }

    private void renderItemOverlay(GuiGraphicsExtractor guiGraphics, ItemStack itemStack, Minecraft minecraft) {
        Font font = minecraft.font;

        if (config.showStackSize() && itemStack.getCount() != 1) {
            guiGraphics.itemDecorations(font, itemStack, 0, 0);
        }

        if (config.showDurabilityBar() && itemStack.isBarVisible()) {
            int width = itemStack.getBarWidth();
            int color = itemStack.getBarColor();
            guiGraphics.fill(2, 13, 15, 15, -0xFFFFFF);
            guiGraphics.fill(2, 13, 2 + width, 14, color | -0xFFFFFF);
        }

        if (config.showCooldown()) {
            LocalPlayer player = minecraft.player;
            if (player != null) {
                ItemCooldowns cooldowns = player.getCooldowns();
                float partialTicks = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
                float cooldownPercent = cooldowns.getCooldownPercent(itemStack, partialTicks);
                if (cooldownPercent > 0.0F) {
                    int y0 = Mth.floor(16.0F * (1.0F - cooldownPercent));
                    int y1 = y0 + Mth.ceil(16.0F * cooldownPercent);
                    guiGraphics.fill(0, y0, 16, y1, Integer.MAX_VALUE);
                }
            }
        }
    }

    private void drawHelpText(GuiGraphicsExtractor guiGraphics, Rect2i availableArea, float scale, Minecraft minecraft) {
        int y = availableArea.getY() + ((availableArea.getHeight() + Math.round(19 * scale)) / 2);
        Font font = minecraft.font;

        String modName = Constants.MOD_NAME;
        int stringWidth = font.width(modName);
        if (stringWidth < availableArea.getWidth()) {
            int x = availableArea.getX() + ((availableArea.getWidth() - stringWidth) / 2);
            guiGraphics.text(font, modName, x, y, 4210752, false);
            y += font.lineHeight;
        }

        if (config.isToggledEnabled()) {
            Component displayName = keyBindings.toggle.getTranslatedKeyMessage();
            stringWidth = font.width(displayName);
            if (stringWidth < availableArea.getWidth()) {
                int x = availableArea.getX() + ((availableArea.getWidth() - stringWidth) / 2);
                guiGraphics.text(font, displayName, x, y, 4210752, false);
            }
        }
    }

    private static final class ZoomedItemStackRenderState extends TrackingItemStackRenderState {
        private final float scale;
        private final AABB bounds;

        private ZoomedItemStackRenderState(float scale, int renderWidth, int renderHeight) {
            this.scale = scale;
            double halfWidth = renderWidth / 32.0;
            double halfHeight = renderHeight / 32.0;
            this.bounds = new AABB(-halfWidth, -halfHeight, -0.5, halfWidth, halfHeight, 0.5);
        }

        @Override
        public boolean isOversizedInGui() {
            return true;
        }

        @Override
        public AABB getModelBoundingBox() {
            return bounds;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, int depth) {
            poseStack.pushPose();
            poseStack.scale(scale, scale, scale);
            super.submit(poseStack, submitNodeCollector, lightCoords, overlayCoords, depth);
            poseStack.popPose();
        }
    }
}
