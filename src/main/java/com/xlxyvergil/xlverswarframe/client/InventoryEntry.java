package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.contract.ClientService;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, value = Dist.CLIENT)
public final class InventoryEntry implements ClientService {
    public static final InventoryEntry INSTANCE = new InventoryEntry();
    private static final EntryPosition position = new EntryPosition();
    private static boolean pressed;
    private InventoryEntry() {}
    @Override public void requestOpen() { WarframeNetwork.requestOpen(); }
    @Override public void cancelDrag() { pressed = false; position.cancel(); }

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
                && mc.player != null && mc.player.containerMenu == mc.player.inventoryMenu) INSTANCE.requestOpen();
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
        } else if (hit(position.display(panel), event.getMouseX(), event.getMouseY())) INSTANCE.requestOpen();
    }
    @SubscribeEvent public static void draw(ScreenEvent.Render.Post event) {
        var panel = panel(event.getScreen());
        if (panel == null) return;
        if (!Minecraft.getInstance().isWindowActive()) INSTANCE.cancelDrag();
        var p = position.display(panel);
        var g = event.getGuiGraphics();
        int x = p.x(), y = p.y();
        boolean hover = hit(p, event.getMouseX(), event.getMouseY());
        int accent = position.dragging() ? 0xffffcf61 : hover ? 0xffffffff : 0xff80e4dd;
        g.fill(x, y, x + 16, y + 16, 0xff172d3c);
        g.renderOutline(x, y, 16, 16, accent);
        // Shoulder plates, neck and tapered cuirass.
        g.fill(x + 2, y + 3, x + 6, y + 8, accent);
        g.fill(x + 10, y + 3, x + 14, y + 8, accent);
        g.fill(x + 4, y + 6, x + 12, y + 11, accent);
        g.fill(x + 5, y + 11, x + 11, y + 13, accent);
        g.fill(x + 7, y + 7, x + 9, y + 10, 0xff172d3c);
        if (hover && !position.dragging()) g.renderTooltip(Minecraft.getInstance().font,
                Component.translatable("gui.xlverswarframe.entry"), event.getMouseX(), event.getMouseY());
    }
}
