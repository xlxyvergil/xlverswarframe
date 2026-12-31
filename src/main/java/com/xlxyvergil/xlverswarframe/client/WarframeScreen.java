package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WarframeScreen extends AbstractContainerScreen<WarframeMenu> {
    private final List<Component> details = new ArrayList<>();
    private ItemStack last;
    private Object frames, mods;
    private boolean locked, warning;
    private int count;
    private String name, base, cards;

    public WarframeScreen(WarframeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        // The server transfers its own stack; never leave a ghost cursor in the hidden local inventory.
        inventory.player.inventoryMenu.setCarried(ItemStack.EMPTY);
    }
    @Override protected void init() {
        super.init();
        addRenderableWidget(Button.builder(text("back"), b -> back()).bounds(leftPos + 109, topPos + 3, 63, 16).build());
    }
    private void back() {
        var player = minecraft.player;
        if (player == null || player.containerMenu != menu) return;
        WarframeNetwork.requestBack(menu.containerId);
        // Local prediction only. The server sends inventory contents including carried after validating the ID.
        player.inventoryMenu.setCarried(menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        player.containerMenu = player.inventoryMenu;
        minecraft.setScreen(new InventoryScreen(player));
    }
    private static Component text(String key, Object... args) {
        return Component.translatable("gui.xlverswarframe." + key, args);
    }
    private static String modifier(StaticAttributeModifiers.Resolved value) {
        var def = value.declaration();
        var attribute = ForgeRegistries.ATTRIBUTES.getValue(def.attributeId());
        String label = attribute == null ? def.attributeId().toString() : Component.translatable(attribute.getDescriptionId()).getString();
        double amount = value.amount();
        return label + " " + switch (def.operation()) {
            case ADD_VALUE -> String.format(Locale.ROOT, "%+.2f", amount);
            case ADD_MULTIPLIED_BASE -> String.format(Locale.ROOT, "%+.2f%%", 100 * amount);
            case ADD_MULTIPLIED_TOTAL -> String.format(Locale.ROOT, "×%.3f", 1 + amount);
        };
    }
    private void summary() {
        ItemStack stack = menu.getSlot(0).getItem();
        if (stack == last && count == stack.getCount() && locked == menu.locked()
                && frames == WarframeVariants.FRAMES.variants() && mods == WarframeVariants.MODS.variants()) return;
        last = stack;
        count = stack.getCount();
        locked = menu.locked();
        frames = WarframeVariants.FRAMES.variants();
        mods = WarframeVariants.MODS.variants();
        details.clear();
        warning = locked;
        name = text(locked ? "locked" : "empty").getString();
        base = cards = "";
        if (stack.isEmpty() || locked) return;
        var frame = WarframeVariants.frame(stack);
        if (frame == null) {
            warning = true;
            name = text("unknown").getString();
            cards = text("remove").getString();
            return;
        }
        name = Component.translatable(frame.translationKey()).getString();
        details.add(Component.literal(name));
        var attributes = StaticAttributeModifiers.resolveFromJson(frame.id(), WarframeVariants.FRAMES.rawJson(frame.id()), null);
        base = text("base", attributes.isAbsent() ? "—" : "!").getString();
        if (!attributes.isValid() && !attributes.isAbsent()) warning = true;
        for (var value : attributes.modifiers()) {
            String line = text("base", modifier(value)).getString();
            if (details.size() == 1) base = line;
            details.add(Component.literal(line));
        }
        var installed = CandidateAdapter.read(stack);
        if (installed.status() != CandidateAdapter.Status.OK) {
            warning = true;
            cards = text("invalid").getString();
            details.add(text("invalid"));
            details.add(Component.literal(installed.status().name()));
            details.add(text("remove"));
            return;
        }
        cards = text("cards", installed.contributions().size()).getString();
        details.add(Component.literal(cards));
        var items = installed.cards();
        for (var entry : installed.contributions()) {
            var card = items.get(entry.slot());
            var definition = WarframeVariants.mod(card);
            if (definition == null) continue;
            String label = Component.translatable(definition.translationKey()).getString();
            details.add(Component.literal((entry.slot() + 1) + ". " + label + "  Lv." + card.getTag().getInt("xlvlib_fusion_level")));
            for (var value : entry.attributes().modifiers()) details.add(Component.literal("  " + modifier(value)));
        }
    }
    private String fit(String line) {
        return font.width(line) <= 105 ? line : font.plainSubstrByWidth(line, 95) + "...";
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        summary();
        g.drawString(font, title, 7, 7, 0xff91e5dd);
        g.drawString(font, fit(name), 64, 23, warning ? 0xffffab83 : 0xffffffff);
        g.drawString(font, fit(base), 64, 35, 0xffbfdae4);
        g.drawString(font, fit(cards), 64, 47, warning ? 0xffffab83 : 0xff9fe6c0);
        if (menu.total() > 0) g.drawString(font, fit(text("set", menu.pieces(), menu.total()).getString()), 64, 59, 0xff93aebd);
        else if (!details.isEmpty()) g.drawString(font, text("details"), 64, 59, 0xff93aebd);
        g.drawString(font, playerInventoryTitle, 8, 72, 0xffbfdae4);
    }
    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff192e3d);
        g.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff528b94);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x - 1, y = topPos + slot.y - 1;
            g.fill(x, y, x + 18, y + 18, 0xff0c1923);
            g.renderOutline(x, y, 18, 18, slot == menu.getSlot(0) ? 0xff93e6d4 : 0xff405968);
        }
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, leftPos + 22, topPos + 66, 21,
                leftPos + 22 - mouseX, topPos + 35 - mouseY, minecraft.player);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partialTick) {
        renderBackground(g);
        super.render(g, x, y, partialTick);
        renderTooltip(g, x, y);
        if (!details.isEmpty() && x >= leftPos + 63 && x < leftPos + 171 && y >= topPos + 21 && y < topPos + 70)
            g.renderComponentTooltip(font, details, x, y);
    }
}
