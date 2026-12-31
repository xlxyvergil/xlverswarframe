package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.equipment.EquipmentClientView;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlverswarframe.workbench.WarframePage;
import com.xlxyvergil.xlvlib.client.workbench.WeaponModStats;
import com.xlxyvergil.xlvlib.workbench.menu.NativeHostAdapter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Curios-style side panel expanded to the left of the vanilla player inventory screen. */
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, value = Dist.CLIENT)
public final class WarframePanel {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 166;
    private static final int STATS_TOP = 86;
    private static final int STATS_ROWS_TOP = 99;
    private static final int STATS_ROW_H = 12;
    private static final int STATS_ROWS = 5;
    private static final int COLOR_PANEL_TOP = 0xFFF8F2E2;
    private static final int COLOR_PANEL_BOTTOM = 0xFFEFE6CF;
    private static final int COLOR_PANEL_FRAME = 0xFFC9A24B;
    private static final int COLOR_ACCENT_GOLD = 0xFFD4AF37;
    private static final int COLOR_STAT_RULE = 0x78B8860B;
    private static final int COLOR_TEXT = 0xFF1E3A4C;
    private static final int COLOR_TEXT_DIM = 0xFF5C7080;
    private static final int COLOR_PRICE = 0xFF9C7210;
    private static final int COLOR_BAD = 0xFFB3261E;
    private static final int COLOR_STAT_GOOD = 0xFF2E7D32;
    private static final int COLOR_SLOT_BORDER = 0xFFB08D45;
    private static final int COLOR_SLOT_BG = 0xFFF1E9D6;
    private static final int COLOR_SCROLL_TRACK = 0xFFE5DCC4;
    private static final int COLOR_SCROLL_THUMB = 0xFFC9A24B;
    private static boolean open;
    private static int scroll;
    private static boolean dragging;
    private static double dragOffset;
    private static int dragTrackY, dragTrackH, dragThumbH, dragMaxScroll;
    private static ItemStack lastStack = ItemStack.EMPTY;

    private WarframePanel() {
    }

    public static boolean isOpen() {
        return open;
    }

    public static void toggle() {
        open = !open;
        scroll = 0;
        dragging = false;
    }

    public static void setOpen(boolean value) {
        open = value;
        if (!open) dragging = false;
    }

    private static int left(InventoryScreen inv) {
        return Math.max(2, inv.getGuiLeft() - WIDTH);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private record StatRow(String name, double amount, String value) {
    }

    private static List<StatRow> statRows(ItemStack stack) {
        List<StatRow> rows = new ArrayList<>();
        if (stack.isEmpty()) return rows;
        for (NativeHostAdapter.Stat stat : WarframePage.INSTANCE.stats(stack)) {
            double amount = stat.amount();
            if (!Double.isFinite(amount) || amount == 0.0D) continue;
            String name = Component.translatable(stat.attribute().getDescriptionId()).getString();
            String value = switch (stat.format()) {
                case FLAT -> Math.abs(amount - Math.rint(amount)) < 1.0e-6
                        ? String.format(Locale.ROOT, "%+.0f", amount)
                        : String.format(Locale.ROOT, "%+.2f", amount);
                case PERCENT -> WeaponModStats.formatValue(stat.attribute(), amount);
            };
            rows.add(new StatRow(name, amount, value));
        }
        return rows;
    }

    private record Geometry(int left, int top, int slotX, int slotY, int listX, int listY, int listW,
                            int trackX, int trackY, int trackH, int thumbY, int thumbH, int maxScroll, int total) {
    }

    private static Geometry geometry(InventoryScreen inv, int total) {
        int left = left(inv), top = inv.getGuiTop();
        int listX = left + 6, listY = top + STATS_ROWS_TOP;
        int listW = WIDTH - 12;
        int trackX = left + WIDTH - 5, trackY = listY, trackH = STATS_ROWS * STATS_ROW_H;
        int maxScroll = Math.max(0, total - STATS_ROWS);
        int visible = Math.min(total, STATS_ROWS);
        int thumbH = total <= 0 ? trackH : Math.max(6, Math.round(trackH * (float) visible / total));
        int thumbY = maxScroll <= 0 ? trackY : trackY + Math.round((trackH - thumbH) * (float) scroll / maxScroll);
        return new Geometry(left, top, left + (WIDTH - 18) / 2, top + 20, listX, listY, listW,
                trackX, trackY, trackH, thumbY, thumbH, maxScroll, total);
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen inv) || !open) {
            return;
        }
        ItemStack stack = EquipmentClientView.stack();
        List<StatRow> rows = statRows(stack);
        Geometry geo = geometry(inv, rows.size());
        double mouseX = event.getMouseX(), mouseY = event.getMouseY();
        if (geo.maxScroll() > 0 && event.getButton() == 0 && inside(mouseX, mouseY, geo.trackX() - 3, geo.trackY(), 8, geo.trackH())) {
            dragging = true;
            boolean onThumb = mouseY >= geo.thumbY() && mouseY < geo.thumbY() + geo.thumbH();
            dragOffset = onThumb ? mouseY - geo.thumbY() : geo.thumbH() / 2.0D;
            dragTrackY = geo.trackY();
            dragTrackH = geo.trackH();
            dragThumbH = geo.thumbH();
            dragMaxScroll = geo.maxScroll();
            updateDrag(mouseY);
            event.setCanceled(true);
            return;
        }
        if (!dragging && geo.maxScroll() > 0 && event.getButton() == 0 && mouseY < geo.trackY()) {
            scroll = 0;
        }
        if (inside(mouseX, mouseY, geo.left(), geo.top(), WIDTH, HEIGHT)) {
            event.setCanceled(true);
            if (event.getButton() == 0 && inside(mouseX, mouseY, geo.slotX(), geo.slotY(), 18, 18) && !EquipmentClientView.locked()) {
                WarframeNetwork.requestTransfer(Screen.hasShiftDown() ? 1 : 0, 0);
            }
            return;
        }
        if (event.getButton() == 0 && Screen.hasShiftDown()) {
            var player = Minecraft.getInstance().player;
            if (player == null) return;
            for (var slot : inv.getMenu().slots) {
                if (slot.container != player.getInventory() || slot.getItem().getItem() != WarframeItems.WARFRAME.get()) continue;
                int sx = inv.getGuiLeft() + slot.x, sy = geo.top() + slot.y;
                if (!inside(mouseX, mouseY, sx, sy, 16, 16)) continue;
                int index = slot.getContainerSlot();
                if (index < 0 || index >= 36) continue;
                event.setCanceled(true);
                WarframeNetwork.requestTransfer(2, index);
                return;
            }
        }
    }

    private static void updateDrag(double mouseY) {
        if (!dragging || dragMaxScroll <= 0) return;
        double span = Math.max(1.0D, dragTrackH - dragThumbH);
        double ratio = (mouseY - dragOffset - dragTrackY) / span;
        scroll = (int) Math.round(Math.max(0.0D, Math.min(1.0D, ratio)) * dragMaxScroll);
    }

    @SubscribeEvent
    public static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (!dragging || event.getMouseButton() != 0) return;
        event.setCanceled(true);
        updateDrag(event.getMouseY());
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!dragging || event.getButton() != 0) return;
        dragging = false;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!open || !(event.getScreen() instanceof InventoryScreen inv)) {
            return;
        }
        int left = left(inv), top = inv.getGuiTop();
        if (!inside(event.getMouseX(), event.getMouseY(), left, top, WIDTH, HEIGHT)) {
            return;
        }
        int total = statRows(EquipmentClientView.stack()).size();
        int maxScroll = Math.max(0, total - STATS_ROWS);
        if (maxScroll > 0) {
            scroll = (int) Math.max(0, Math.min(maxScroll, scroll - Math.signum(event.getScrollDelta())));
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!open || !(event.getScreen() instanceof InventoryScreen inv)) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        ItemStack stack = EquipmentClientView.stack();
        if (!ItemStack.matches(stack, lastStack)) {
            lastStack = stack.copy();
            scroll = 0;
            dragging = false;
        }
        List<StatRow> rows = statRows(stack);
        Geometry geo = geometry(inv, rows.size());
        scroll = Math.max(0, Math.min(geo.maxScroll(), scroll));
        int left = geo.left(), top = geo.top();
        double mouseX = event.getMouseX(), mouseY = event.getMouseY();
        g.fill(left, top, left + WIDTH, top + HEIGHT, COLOR_PANEL_FRAME);
        g.fillGradient(left + 1, top + 1, left + WIDTH - 1, top + HEIGHT - 1, COLOR_PANEL_TOP, COLOR_PANEL_BOTTOM);
        g.fill(left + 1, top + 1, left + WIDTH - 1, top + 2, COLOR_ACCENT_GOLD);
        g.drawCenteredString(font, Component.translatable("menu.xlverswarframe.equipment"), left + WIDTH / 2, top + 7, COLOR_PRICE);
        int sx = geo.slotX(), sy = geo.slotY();
        g.fill(sx, sy, sx + 18, sy + 18, COLOR_SLOT_BORDER);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, COLOR_SLOT_BG);
        if (!stack.isEmpty()) {
            g.renderItem(stack, sx + 1, sy + 1);
            g.renderItemDecorations(font, stack, sx + 1, sy + 1);
        }
        int textX = left + 6, maxW = WIDTH - 12;
        if (EquipmentClientView.locked()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.locked").getString(), maxW),
                    textX, top + 44, COLOR_BAD, false);
        } else if (stack.isEmpty()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.empty").getString(), maxW),
                    textX, top + 44, COLOR_TEXT_DIM, false);
        } else {
            String name = stack.getHoverName().getString();
            if (WarframeVariants.frame(stack) == null) name = Component.translatable("gui.xlverswarframe.unknown").getString();
            g.drawString(font, font.plainSubstrByWidth(name, maxW), textX, top + 44, COLOR_TEXT, false);
            var installed = CandidateAdapter.read(stack);
            int count = installed.status() == CandidateAdapter.Status.OK ? installed.contributions().size() : 0;
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.cards", count).getString(), maxW),
                    textX, top + 56, COLOR_STAT_GOOD, false);
            if (EquipmentClientView.total() > 0) {
                g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.set",
                        EquipmentClientView.pieces(), EquipmentClientView.total()).getString(), maxW),
                        textX, top + 68, COLOR_TEXT_DIM, false);
            }
        }
        // Scrollable merged bonuses, same source/formatting as the Teshin weapon/native stats column.
        g.drawString(font, Component.translatable("xlvlib.modding.native.stats_title"), left + 6, top + STATS_TOP, COLOR_PRICE, false);
        g.fill(left + 6, top + STATS_TOP + 10, left + WIDTH - 6, top + STATS_TOP + 11, COLOR_ACCENT_GOLD);
        if (!EquipmentClientView.locked() && !stack.isEmpty()) {
            int end = Math.min(rows.size(), scroll + STATS_ROWS);
            int contentRight = geo.maxScroll() > 0 ? geo.listX() + geo.listW() - 5 : geo.listX() + geo.listW();
            int localWidth = Math.max(12, contentRight - geo.listX());
            for (int i = scroll; i < end; i++) {
                StatRow row = rows.get(i);
                int y = geo.listY() + (i - scroll) * STATS_ROW_H;
                int valueW = font.width(row.value());
                String label = font.plainSubstrByWidth(row.name(), Math.max(12, localWidth - valueW - 4));
                g.drawString(font, label, geo.listX(), y, COLOR_TEXT, false);
                int color = row.amount() > 0 ? COLOR_STAT_GOOD : row.amount() < 0 ? COLOR_BAD : COLOR_TEXT_DIM;
                g.drawString(font, row.value(), geo.listX() + localWidth - valueW, y, color, false);
                g.fill(geo.listX(), y + 9, geo.listX() + localWidth, y + 10, COLOR_STAT_RULE);
            }
            if (geo.maxScroll() > 0) {
                g.fill(geo.trackX(), geo.trackY(), geo.trackX() + 2, geo.trackY() + geo.trackH(), COLOR_SCROLL_TRACK);
                g.fill(geo.trackX(), geo.thumbY(), geo.trackX() + 2, geo.thumbY() + geo.thumbH(), COLOR_SCROLL_THUMB);
            }
        }
        if (inside(mouseX, mouseY, sx, sy, 18, 18) || inside(mouseX, mouseY, left, top, WIDTH, 20)) {
            List<Component> details = details(stack);
            if (!details.isEmpty()) g.renderComponentTooltip(font, details, (int) mouseX, (int) mouseY);
        }
    }

    private static List<Component> details(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        if (EquipmentClientView.locked()) {
            lines.add(Component.translatable("gui.xlverswarframe.locked"));
            return lines;
        }
        if (stack.isEmpty()) {
            lines.add(Component.translatable("gui.xlverswarframe.empty"));
            return lines;
        }
        var frame = WarframeVariants.frame(stack);
        if (frame == null) {
            lines.add(Component.translatable("gui.xlverswarframe.unknown"));
            lines.add(Component.translatable("gui.xlverswarframe.remove"));
            return lines;
        }
        lines.add(Component.literal(Component.translatable(frame.translationKey()).getString()));
        var installed = CandidateAdapter.read(stack);
        if (installed.status() != CandidateAdapter.Status.OK) {
            lines.add(Component.translatable("gui.xlverswarframe.invalid"));
            lines.add(Component.literal(installed.status().name()));
            lines.add(Component.translatable("gui.xlverswarframe.remove"));
            return lines;
        }
        lines.add(Component.translatable("gui.xlverswarframe.cards", installed.contributions().size()));
        var items = installed.cards();
        for (var entry : installed.contributions()) {
            var card = items.get(entry.slot());
            var definition = WarframeVariants.mod(card);
            if (definition == null) continue;
            String label = Component.translatable(definition.translationKey()).getString();
            lines.add(Component.literal((entry.slot() + 1) + ". " + label + "  Lv."
                    + card.getTag().getInt("xlvlib_fusion_level")));
        }
        return lines;
    }
}
