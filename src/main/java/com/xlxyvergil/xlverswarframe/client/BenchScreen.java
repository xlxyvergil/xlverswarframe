package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import com.xlxyvergil.xlverswarframe.workbench.BenchMenu;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter.Status;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** No client-side inventory prediction. Internal icons are drawn only from the synchronized host. */
final class BenchScreen extends AbstractContainerScreen<BenchMenu> {
    private static final int GOLD = 0xffefcc84, TEXT = 0xffaddae1, ALERT = 0xffffa484;
    private ItemStack last;
    private CandidateAdapter.Snapshot layout;
    private List<ItemStack> cards = List.of();
    private boolean unsupported;

    BenchScreen(BenchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 240;
        imageHeight = 232;
    }
    private static Component text(String key, Object... args) {
        return Component.translatable("bench.xlverswarframe." + key, args);
    }
    private static Component group(int slot) {
        return text(slot == 9 ? "aura" : slot == 10 ? "special" : "normal");
    }
    private void send(int slot, int op) {
        unsupported = false;
        WarframeNetwork.bench(menu, slot, op);
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) { unsupported = true; return true; }
        if (isHovering(164, 4, 70, 16, x, y)) send(-1, BenchMenu.BACK);
        else for (Slot slot : menu.slots) if (isHovering(slot.x, slot.y, 16, 16, x, y)) {
            send(slot.index, hasShiftDown() ? BenchMenu.SHIFT : BenchMenu.PICK);
            break;
        }
        return true;
    }
    @Override public boolean mouseDragged(double x, double y, int b, double dx, double dy) { return true; }
    @Override public boolean mouseReleased(double x, double y, int b) { return true; }
    @Override protected void slotClicked(Slot slot, int id, int button, ClickType type) {
        if (type == ClickType.SWAP && button >= 0 && button < 9 && slot != null) send(slot.index, BenchMenu.HOTBAR + button);
        else unsupported = true;
    }
    private boolean usable() { return layout != null && layout.status() == Status.OK; }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        ItemStack frame = menu.getSlot(0).getItem();
        if (last != frame) {
            last = frame;
            layout = frame.isEmpty() ? null : CandidateAdapter.read(frame);
            cards = usable() ? layout.cards() : List.of();
        }
        renderBackground(g);
        super.render(g, x, y, partial);
        if (hoveredSlot != null && hoveredSlot.index > 0 && hoveredSlot.index < BenchMenu.INVENTORY) {
            int i = hoveredSlot.index - 1;
            List<Component> lines = new ArrayList<>();
            lines.add(group(i + 1));
            if (usable()) {
                lines.add(Component.translatable(layout.polarities().get(i).translationKey()));
                if ((layout.unlockedMask() & 1 << i) == 0) lines.add(Component.literal("LOCKED"));
                ItemStack card = cards.get(i);
                if (!card.isEmpty()) {
                    lines.addAll(getTooltipFromContainerItem(card));
                    lines.add(Component.literal("Lv. " + card.getTag().getInt("xlvlib_fusion_level")));
                }
            } else lines.add(text(layout == null ? "empty" : "readonly"));
            g.renderComponentTooltip(font, lines, x, y);
        } else renderTooltip(g, x, y);
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff10202c);
        g.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff508592);
        g.fill(leftPos + 164, topPos + 4, leftPos + 234, topPos + 20,
                isHovering(164, 4, 70, 16, mx, my) ? 0xff406276 : 0xff254051);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x, y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xff09151f);
            g.renderOutline(x - 1, y - 1, 18, 18, slot.index < BenchMenu.INVENTORY ? GOLD : 0xff405968);
            if (usable() && slot.index > 0 && slot.index < BenchMenu.INVENTORY)
                g.renderItem(cards.get(slot.index - 1), x, y);
        }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 10, 8, GOLD);
        g.drawString(font, text("back"), 173, 8, TEXT);
        if (layout == null) g.drawString(font, text("empty"), 36, 31, TEXT);
        else if (!usable()) {
            g.drawString(font, text("readonly"), 36, 25, ALERT);
            g.drawString(font, layout.status().name(), 36, 36, ALERT);
        } else {
            g.drawString(font, text("capacity", layout.used(), layout.capacity()), 36, 25, TEXT);
            g.drawString(font, Component.translatable("gui.xlverswarframe.cards", layout.contributions().size()), 36, 36, TEXT);
        }
        for (int i = 0; i < 10; i++) {
            Slot s = menu.getSlot(i + 1);
            if (i == 0 || i == 4) g.drawString(font, group(i + 1), 6, s.y + 3, GOLD);
            if (i >= 8) g.drawString(font, group(i + 1), 185 - font.width(group(i + 1)) / 2, s.y + 3, GOLD);
            if (!usable()) continue;
            String polarity = (layout.unlockedMask() & 1 << i) == 0 ? "LOCK" : layout.polarities().get(i).id();
            polarity = font.plainSubstrByWidth(polarity, 37);
            g.drawString(font, polarity, s.x + 8 - font.width(polarity) / 2, s.y + 20, TEXT);
        }
        if (unsupported || menu.status() != Status.OK)
            g.drawString(font, text("rejected", unsupported ? "CLICK" : menu.status().name()), 8, 120, ALERT);
        g.drawString(font, text("hint"), 8, 134, TEXT);
    }
}
