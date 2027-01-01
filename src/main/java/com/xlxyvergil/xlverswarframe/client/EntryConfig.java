package com.xlxyvergil.xlverswarframe.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.loading.FMLPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

final class EntryConfig extends Screen {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("xlverswarframe-client.properties");
    private final Screen parent;
    private Component status = Component.literal(FILE.getFileName().toString());

    EntryConfig(Screen parent) {
        super(Component.translatable("menu.xlverswarframe.equipment"));
        this.parent = parent;
    }

    static EntryPosition.Point read() {
        if (!Files.isRegularFile(FILE)) return EntryPosition.DEFAULT;
        Properties values = new Properties();
        try (var reader = Files.newBufferedReader(FILE)) {
            values.load(reader);
            return new EntryPosition.Point(EntryPosition.parse(values.getProperty("buttonOffsetX")),
                    EntryPosition.parse(values.getProperty("buttonOffsetY")));
        } catch (IOException | IllegalArgumentException invalid) {
            return EntryPosition.DEFAULT;
        }
    }

    static boolean save(EntryPosition.Point offset) {
        try {
            var tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            Files.writeString(tmp, "buttonOffsetX=" + offset.x() + "\nbuttonOffsetY=" + offset.y() + "\n");
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException failed) {
            System.getLogger("xlverswarframe").log(System.Logger.Level.WARNING, "Cannot save " + FILE, failed);
            return false;
        }
    }

    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.xlverswarframe.reset"), b -> {
            boolean ok = save(EntryPosition.DEFAULT);
            status = Component.translatable(ok ? "gui.xlverswarframe.saved" : "gui.xlverswarframe.failed");
        }).bounds(width / 2 - 100, height / 2 - 12, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(width / 2 - 100, height / 2 + 14, 200, 20).build());
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void render(GuiGraphics g, int x, int y, float tick) {
        renderBackground(g, x, y, tick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 50, 0xffffff);
        g.drawCenteredString(font, status, width / 2, height / 2 - 30, 0xaadbdc);
        super.render(g, x, y, tick);
    }
}
