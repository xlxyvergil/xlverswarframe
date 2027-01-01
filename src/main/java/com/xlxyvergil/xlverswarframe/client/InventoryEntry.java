package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Toggle button shown on the survival inventory screen, the creative inventory screen and the
 * Warframe inventory screen. Clicking it opens the Warframe inventory menu
 * (a real container with a real Warframe slot); clicking it there returns to the vanilla
 * inventory screen.
 */
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, value = Dist.CLIENT)
public final class InventoryEntry {
    private static final ResourceLocation BUTTON_14 =
            new ResourceLocation(Xlverswarframe.MODID, "textures/gui/entry_button_14.png");
    private static final ResourceLocation BUTTON_10 =
            new ResourceLocation(Xlverswarframe.MODID, "textures/gui/entry_button_10.png");
    private static final EntryPosition position = new EntryPosition();
    private static boolean pressed;

    private InventoryEntry() {
    }

    private static boolean isButtonScreen(Screen screen) {
        // Only the vanilla inventory/creative screens (not modded subclasses or other
        // container screens) and our own Warframe screen may show the button.
        return screen != null && (screen.getClass() == InventoryScreen.class
                || screen.getClass() == CreativeModeInventoryScreen.class
                || screen instanceof WarframeScreen);
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (isButtonScreen(event.getScreen())) {
            pressed = false;
            position.load(EntryConfig.read());
        }
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        pressed = false;
        position.cancel();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        var mc = Minecraft.getInstance();
        if (!mc.isWindowActive() || !isButtonScreen(mc.screen)) {
            pressed = false;
        }
        boolean open = false;
        while (WarframeClientBootstrap.OPEN.consumeClick()) {
            open = true;
        }
        if (open && mc.isWindowActive() && mc.screen == null && mc.getOverlay() == null
                && mc.player != null && mc.player.containerMenu == mc.player.inventoryMenu) {
            WarframeNetwork.requestOpen();
        }
    }

    private static EntryPosition.Panel panel(Screen screen) {
        if (!isButtonScreen(screen)) {
            return null;
        }
        if (screen instanceof InventoryScreen inv && inv.width < 379 && inv.getRecipeBookComponent().isVisible()) {
            return null;
        }
        // Creative item tabs hide the button; only the survival inventory tab keeps it visible.
        if (screen instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen()) {
            return null;
        }
        if (!(screen instanceof AbstractContainerScreen<?> container)) {
            return null;
        }
        int size = screen instanceof CreativeModeInventoryScreen ? 10 : EntryPosition.SIZE;
        return new EntryPosition.Panel(container.getGuiLeft(), container.getGuiTop(), container.width, container.height,
                size, screen instanceof CreativeModeInventoryScreen);
    }

    private static boolean hit(EntryPosition.Point p, double x, double y, int size) {
        return x >= p.x() && x < p.x() + size && y >= p.y() && y < p.y() + size;
    }

    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        var panel = panel(event.getScreen());
        if (panel == null || event.getButton() != 0 || !Minecraft.getInstance().isWindowActive()
                || !hit(position.display(panel), event.getMouseX(), event.getMouseY(), panel.size())) {
            return;
        }
        event.setCanceled(true);
        pressed = true;
        if (!panel.fixed() && Screen.hasAltDown()) {
            position.begin(panel, (int) event.getMouseX(), (int) event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (!pressed || event.getMouseButton() != 0) {
            return;
        }
        event.setCanceled(true);
        var panel = panel(event.getScreen());
        if (panel == null || !Minecraft.getInstance().isWindowActive()) {
            cancelDrag();
        } else {
            position.move(panel, (int) event.getMouseX(), (int) event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!pressed || event.getButton() != 0) {
            return;
        }
        event.setCanceled(true);
        pressed = false;
        var panel = panel(event.getScreen());
        if (panel == null || !Minecraft.getInstance().isWindowActive()) {
            cancelDrag();
        } else if (position.dragging()) {
            var offset = position.release(panel, (int) event.getMouseX(), (int) event.getMouseY());
            if (!EntryConfig.save(offset)) {
                position.load(EntryConfig.read());
            }
        } else if (hit(position.display(panel), event.getMouseX(), event.getMouseY(), panel.size())) {
            toggle(event.getScreen());
        }
    }

    private static void cancelDrag() {
        pressed = false;
        position.cancel();
    }

    private static void toggle(Screen screen) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) {
            return;
        }
        if (screen instanceof WarframeScreen) {
            // Switch back to the vanilla inventory screen immediately and ask the server to move
            // its menu back to the inventory menu, keeping the carried stack.
            ItemStack carried = player.containerMenu.getCarried();
            player.containerMenu.setCarried(ItemStack.EMPTY);
            player.containerMenu = player.inventoryMenu;
            player.inventoryMenu.setCarried(carried.copy());
            mc.setScreen(new InventoryScreen(player));
            WarframeNetwork.requestClose();
        } else {
            WarframeNetwork.requestOpen();
        }
    }

    @SubscribeEvent
    public static void draw(ScreenEvent.Render.Post event) {
        var panel = panel(event.getScreen());
        if (panel == null) {
            return;
        }
        if (!Minecraft.getInstance().isWindowActive()) {
            cancelDrag();
        }
        var p = position.display(panel);
        var g = event.getGuiGraphics();
        int x = p.x();
        int y = p.y();
        boolean hover = hit(p, event.getMouseX(), event.getMouseY(), panel.size());
        boolean dragging = position.dragging();
        int size = panel.size();
        ResourceLocation texture = size == 10 ? BUTTON_10 : BUTTON_14;
        // Each texture stacks the normal frame above the hovered frame (14x28 / 10x20).
        float vOffset = hover && !dragging ? (float) size : 0.0F;
        g.blit(texture, x, y, 0.0F, vOffset, size, size, size, size * 2);
    }
}
