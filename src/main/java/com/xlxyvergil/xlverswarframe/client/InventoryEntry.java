package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, value = Dist.CLIENT)
public final class InventoryEntry {
    public static final InventoryEntry INSTANCE = new InventoryEntry();
    private static final EntryPosition position = new EntryPosition();
    private static boolean pressed;
    private InventoryEntry() {}

    public static void togglePanel() { WarframePanel.toggle(); }
    public void cancelDrag() { pressed = false; position.cancel(); }

    @SubscribeEvent public static void init(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen) {
            INSTANCE.cancelDrag();
            position.load(EntryConfig.read());
        }
    }
    @SubscribeEvent public static void close(ScreenEvent.Closing event) { INSTANCE.cancelDrag(); }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!mc.isWindowActive() || !(mc.screen instanceof InventoryScreen)) INSTANCE.cancelDrag();
        boolean open = false;
        while (WarframeClientBootstrap.OPEN.consumeClick()) open = true;
        if (open && mc.isWindowActive() && mc.screen == null && mc.getOverlay() == null
                && mc.player != null && mc.player.containerMenu == mc.player.inventoryMenu) {
            mc.setScreen(new InventoryScreen(mc.player));
            WarframePanel.setOpen(true);
        }
    }
    private static EntryPosition.Panel panel(Screen screen) {
        if (!(screen instanceof InventoryScreen inv) || (inv.width < 379 && inv.getRecipeBookComponent().isVisible())) return null;
        return new EntryPosition.Panel(inv.getGuiLeft(), inv.getGuiTop(), inv.width, inv.height);
    }
    private static boolean hit(EntryPosition.Point p, double x, double y) {
        return x >= p.x() && x < p.x() + EntryPosition.SIZE && y >= p.y() && y < p.y() + EntryPosition.SIZE;
    }
    @SubscribeEvent public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        var panel = panel(event.getScreen());
        if (panel == null || event.getButton() != 0 || !Minecraft.getInstance().isWindowActive()
                || !hit(position.display(panel), event.getMouseX(), event.getMouseY())) return;
        event.setCanceled(true);
        pressed = true;
        if (Screen.hasAltDown()) position.begin(panel, (int) event.getMouseX(), (int) event.getMouseY());
    }
    @SubscribeEvent public static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (!pressed || event.getMouseButton() != 0) return;
        event.setCanceled(true);
        var panel = panel(event.getScreen());
        if (panel == null || !Minecraft.getInstance().isWindowActive()) INSTANCE.cancelDrag();
        else position.move(panel, (int) event.getMouseX(), (int) event.getMouseY());
    }
    @SubscribeEvent public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!pressed || event.getButton() != 0) return;
        event.setCanceled(true);
        pressed = false;
        var panel = panel(event.getScreen());
        if (panel == null || !Minecraft.getInstance().isWindowActive()) INSTANCE.cancelDrag();
        else if (position.dragging()) {
            var offset = position.release(panel, (int) event.getMouseX(), (int) event.getMouseY());
            if (!EntryConfig.save(offset)) position.load(EntryConfig.read());
        } else if (hit(position.display(panel), event.getMouseX(), event.getMouseY())) togglePanel();
    }
    @SubscribeEvent public static void draw(ScreenEvent.Render.Post event) {
        var panel = panel(event.getScreen());
        if (panel == null) return;
        if (!Minecraft.getInstance().isWindowActive()) INSTANCE.cancelDrag();
        var p = position.display(panel);
        var g = event.getGuiGraphics();
        int x = p.x(), y = p.y();
        boolean hover = hit(p, event.getMouseX(), event.getMouseY());
        int accent = position.dragging() ? 0xffffcf61 : hover ? 0xffd4af37 : 0xffc9a24b;
        // Smaller accessory-like icon centered inside the unchanged 16px hit area; no hover tooltip.
        int bx = x + 2, by = y + 2;
        g.fill(bx, by, bx + 12, by + 12, 0xfff8f2e2);
        g.renderOutline(bx, by, 12, 12, accent);
        int glyph = 0xff1e3a4c;
        g.fill(bx + 2, by + 2, bx + 5, by + 5, glyph);
        g.fill(bx + 7, by + 2, bx + 10, by + 5, glyph);
        g.fill(bx + 3, by + 5, bx + 9, by + 8, glyph);
        g.fill(bx + 4, by + 8, bx + 8, by + 10, glyph);
        g.fill(bx + 5, by + 5, bx + 7, by + 7, 0xfff8f2e2);
    }
}
