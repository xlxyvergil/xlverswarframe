package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlvlib.fusion.FusionUpgradeUtil;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.equipment.EquipmentClientView;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlverswarframe.workbench.WarframePage;
import com.xlxyvergil.xlvlib.client.workbench.WeaponModStats;
import com.xlxyvergil.xlvlib.workbench.menu.NativeHostAdapter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Warframe inventory screen: the vanilla inventory (rendered from the same {@link InventoryMenu}
 * layout) plus a side panel on the left holding the real Warframe slot.
 * All slot interactions are ordinary vanilla slot clicks, so pickup / place / swap / shift /
 * number keys / drop behave exactly like any other container slot.
 */
public final class WarframeScreen extends EffectRenderingInventoryScreen<WarframeMenu> {

    private static final ResourceLocation INVENTORY_LOCATION = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");

    private static final int PANEL_W = WarframeMenu.PANEL_WIDTH;
    private static final int PANEL_H = WarframeMenu.PANEL_HEIGHT;
    private static final int STATS_TOP = 86;
    private static final int STATS_ROW_H = 12;
    private static final int STATS_ROWS = 5;
    private static final int SET_LINE_H = 10;
    private static final int MAX_SET_ROWS = 2;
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

    private float xMouse;
    private float yMouse;
    private int scroll;
    private boolean dragging;
    private double dragOffset;
    private int dragTrackY;
    private int dragTrackH;
    private int dragThumbH;
    private int dragMaxScroll;
    private ItemStack lastStack = ItemStack.EMPTY;

    public WarframeScreen(WarframeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.titleLabelX = 97;
    }

    @Override
    protected void init() {
        super.init();
        // Keep the vanilla centring when there is room for the side panel; otherwise shift right.
        this.leftPos = Math.max(PANEL_W, (this.width - this.imageWidth) / 2);
        this.topPos = Math.max(0, (this.height - this.imageHeight) / 2);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack stack = this.menu.equipmentSlot().getItem();
        if (!ItemStack.matches(stack, this.lastStack)) {
            this.lastStack = stack.copy();
            this.scroll = 0;
            this.dragging = false;
        }
        this.scroll = Math.max(0, Math.min(maxScroll(statRows(stack).size()), this.scroll));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        drawPanelBackground(g, x - PANEL_W, y);
        g.blit(INVENTORY_LOCATION, x, y, 0, 0, this.imageWidth, this.imageHeight);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, 51, 75, 30, 0.0625F,
                (float) (x + 51) - this.xMouse, (float) (y + 75 - 50) - this.yMouse, this.minecraft.player);
    }

    private static void drawPanelBackground(GuiGraphics g, int left, int top) {
        g.fill(left, top, left + PANEL_W, top + PANEL_H, COLOR_PANEL_FRAME);
        g.fillGradient(left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, COLOR_PANEL_TOP, COLOR_PANEL_BOTTOM);
        g.fill(left + 1, top + 1, left + PANEL_W - 1, top + 2, COLOR_ACCENT_GOLD);
        int sx = left + (PANEL_W - 18) / 2;
        int sy = top + 20;
        g.fill(sx, sy, sx + 18, sy + 18, COLOR_SLOT_BORDER);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, COLOR_SLOT_BG);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
        int left = -PANEL_W;
        ItemStack stack = this.menu.equipmentSlot().getItem();
        var font = this.font;
        g.drawCenteredString(font, Component.translatable("menu.xlverswarframe.equipment"), left + PANEL_W / 2, 7, COLOR_PRICE);
        int textX = left + 6;
        int maxW = PANEL_W - 12;
        if (EquipmentClientView.locked()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.locked").getString(), maxW),
                    textX, 44, COLOR_BAD, false);
        } else if (stack.isEmpty()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.empty").getString(), maxW),
                    textX, 44, COLOR_TEXT_DIM, false);
        } else {
            String name = stack.getHoverName().getString();
            if (WarframeVariants.frame(stack) == null) {
                name = Component.translatable("gui.xlverswarframe.unknown").getString();
            }
            g.drawString(font, font.plainSubstrByWidth(name, maxW), textX, 44, COLOR_TEXT, false);
            var installed = CandidateAdapter.read(stack);
            int count = installed.status() == CandidateAdapter.Status.OK ? installed.contributions().size() : 0;
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.xlverswarframe.cards", count).getString(), maxW),
                    textX, 56, COLOR_STAT_GOOD, false);
        }
        // Every set that uses the warframe slot and currently has a non-zero piece count is listed,
        // even when the equipped warframe itself carries none of that set's cards.
        List<EquipmentClientView.SetRow> sets = EquipmentClientView.sets();
        int setY = hasCardsLine(stack) ? 68 : 56;
        for (int i = 0; i < sets.size() && i < MAX_SET_ROWS; i++) {
            EquipmentClientView.SetRow row = sets.get(i);
            String line = Component.translatable("gui.xlverswarframe.set",
                    Component.translatable(row.translationKey()), row.pieces(), row.total()).getString();
            g.drawString(font, font.plainSubstrByWidth(line, maxW), textX, setY + i * SET_LINE_H, COLOR_TEXT_DIM, false);
        }
        renderPanelStats(g, stack, left, textX, panelStatsTitleY(stack));
    }

    private boolean hasCardsLine(ItemStack stack) {
        return !EquipmentClientView.locked() && !stack.isEmpty();
    }

    /** Relative y of the stats block title; shifted down only when set rows would collide with it. */
    private int panelStatsTitleY(ItemStack stack) {
        int rows = Math.min(EquipmentClientView.sets().size(), MAX_SET_ROWS);
        if (rows <= 0) {
            return STATS_TOP;
        }
        int startY = hasCardsLine(stack) ? 68 : 56;
        return Math.max(STATS_TOP, startY + rows * SET_LINE_H + 4);
    }

    private int panelStatsListY() {
        return panelStatsTitleY(this.menu.equipmentSlot().getItem()) + 13;
    }

    private void renderPanelStats(GuiGraphics g, ItemStack stack, int left, int textX, int titleY) {
        var font = this.font;
        g.drawString(font, Component.translatable("xlvlib.modding.native.stats_title"), textX, titleY, COLOR_PRICE, false);
        g.fill(textX, titleY + 10, left + PANEL_W - 6, titleY + 11, COLOR_ACCENT_GOLD);
        if (!hasCardsLine(stack)) {
            return;
        }
        List<StatRow> rows = statRows(stack);
        int maxScroll = maxScroll(rows.size());
        int listX = left + 6;
        int listY = titleY + 13;
        int listW = PANEL_W - 12;
        int end = Math.min(rows.size(), this.scroll + STATS_ROWS);
        int contentRight = maxScroll > 0 ? listX + listW - 5 : listX + listW;
        int localWidth = Math.max(12, contentRight - listX);
        for (int i = this.scroll; i < end; i++) {
            StatRow row = rows.get(i);
            int y = listY + (i - this.scroll) * STATS_ROW_H;
            int valueW = font.width(row.value());
            String label = font.plainSubstrByWidth(row.name(), Math.max(12, localWidth - valueW - 4));
            g.drawString(font, label, listX, y, COLOR_TEXT, false);
            int color = row.amount() > 0 ? COLOR_STAT_GOOD : row.amount() < 0 ? COLOR_BAD : COLOR_TEXT_DIM;
            g.drawString(font, row.value(), listX + localWidth - valueW, y, color, false);
            g.fill(listX, y + 9, listX + localWidth, y + 10, COLOR_STAT_RULE);
        }
        if (maxScroll > 0) {
            int trackX = left + PANEL_W - 5;
            int trackY = listY;
            int trackH = STATS_ROWS * STATS_ROW_H;
            int visible = Math.min(rows.size(), STATS_ROWS);
            int thumbH = rows.isEmpty() ? trackH : Math.max(6, Math.round(trackH * (float) visible / rows.size()));
            int thumbY = trackY + Math.round((trackH - thumbH) * (float) this.scroll / maxScroll);
            g.fill(trackX, trackY, trackX + 2, trackY + trackH, COLOR_SCROLL_TRACK);
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, COLOR_SCROLL_THUMB);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
        this.renderPanelHeaderTooltip(g, mouseX, mouseY);
        this.xMouse = mouseX;
        this.yMouse = mouseY;
    }

    private void renderPanelHeaderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        int absLeft = this.leftPos - PANEL_W;
        int absTop = this.topPos;
        if (inside(mouseX, mouseY, absLeft, absTop, PANEL_W, 20)) {
            List<Component> details = details(this.menu.equipmentSlot().getItem());
            if (!details.isEmpty()) {
                g.renderComponentTooltip(this.font, details, mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int total = statRows(this.menu.equipmentSlot().getItem()).size();
        int maxScroll = maxScroll(total);
        int trackX = this.leftPos - 5;
        int trackY = this.topPos + panelStatsListY();
        int trackH = STATS_ROWS * STATS_ROW_H;
        if (maxScroll > 0 && button == 0 && inside(mouseX, mouseY, trackX - 3, trackY, 8, trackH)) {
            int visible = Math.min(total, STATS_ROWS);
            int thumbH = total <= 0 ? trackH : Math.max(6, Math.round(trackH * (float) visible / total));
            int thumbY = trackY + Math.round((trackH - thumbH) * (float) this.scroll / maxScroll);
            this.dragging = true;
            boolean onThumb = mouseY >= thumbY && mouseY < thumbY + thumbH;
            this.dragOffset = onThumb ? mouseY - thumbY : thumbH / 2.0D;
            this.dragTrackY = trackY;
            this.dragTrackH = trackH;
            this.dragThumbH = thumbH;
            this.dragMaxScroll = maxScroll;
            updateDrag(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging && button == 0) {
            updateDrag(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.dragging && button == 0) {
            this.dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int absLeft = this.leftPos - PANEL_W;
        int absTop = this.topPos;
        if (inside(mouseX, mouseY, absLeft, absTop, PANEL_W, PANEL_H)) {
            int maxScroll = maxScroll(statRows(this.menu.equipmentSlot().getItem()).size());
            if (maxScroll > 0) {
                this.scroll = (int) Math.max(0, Math.min(maxScroll, this.scroll - Math.signum(scrollY)));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void updateDrag(double mouseY) {
        if (!this.dragging || this.dragMaxScroll <= 0) {
            return;
        }
        double span = Math.max(1.0D, this.dragTrackH - this.dragThumbH);
        double ratio = (mouseY - this.dragOffset - this.dragTrackY) / span;
        this.scroll = (int) Math.round(Math.max(0.0D, Math.min(1.0D, ratio)) * this.dragMaxScroll);
    }

    private static int maxScroll(int total) {
        return Math.max(0, total - STATS_ROWS);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private record StatRow(String name, double amount, String value) {
    }

    private static List<StatRow> statRows(ItemStack stack) {
        List<StatRow> rows = new ArrayList<>();
        if (stack.isEmpty()) {
            return rows;
        }
        for (NativeHostAdapter.Stat stat : WarframePage.INSTANCE.stats(stack)) {
            double amount = stat.amount();
            if (!Double.isFinite(amount) || amount == 0.0D) {
                continue;
            }
            String name = Component.translatable(stat.attribute().value().getDescriptionId()).getString();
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
            if (definition == null) {
                continue;
            }
            String label = Component.translatable(definition.translationKey()).getString();
            lines.add(Component.literal((entry.slot() + 1) + ". " + label + "  Lv."
                    + FusionUpgradeUtil.getLevel(card)));
        }
        return lines;
    }
}
