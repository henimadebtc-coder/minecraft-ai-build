package com.henima.amancity.forge.client;

import com.henima.amancity.forge.Net;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Departure board of a conductor: a click takes you there. */
public class TravelScreen extends Screen {
    private final int id; private final List<String> names; private int page, x0, y0, w, h;
    private TravelScreen(int id, List<String> names) { super(Component.literal("磁悬浮")); this.id = id; this.names = names; }
    public static void open(int id, List<String> names) { Minecraft.getInstance().setScreen(new TravelScreen(id, names)); }
    @Override protected void init() {
        int cols = names.size() > 6 ? width > 420 ? 3 : 2 : 1, bw = Math.min(150, (width - 40) / cols - 4), rows = Math.max(1, Math.min((names.size() + cols - 1) / cols, (height - 80) / 22)), per = rows * cols, pages = (names.size() + per - 1) / per; w = cols * (bw + 4) + 16; h = rows * 22 + (pages > 1 ? 58 : 34); x0 = (width - w) / 2; y0 = (height - h) / 2; if (page >= pages) page = 0;
        for (int i = page * per; i < Math.min(names.size(), (page + 1) * per); i++) { int k = i, j = i - page * per; addRenderableWidget(Button.builder(Component.literal(names.get(i)), b -> { Net.travel(id, k); onClose(); }).bounds(x0 + 10 + j / rows * (bw + 4), y0 + 26 + j % rows * 22, bw, 20).build()); }
        if (pages > 1) addRenderableWidget(Button.builder(Component.literal("更多 " + (page + 1) + "/" + pages), b -> { page = (page + 1) % pages; rebuildWidgets(); }).bounds(x0 + w / 2 - 50, y0 + h - 26, 100, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) { g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, 0xFF0C1524); g.fillGradient(x0, y0, x0 + w, y0 + h, 0xF01B2C48, 0xF0101B30); g.drawCenteredString(font, "磁悬浮 · 去哪里？", width / 2, y0 + 9, 0xFFC857); super.render(g, mx, my, t); }
    @Override public boolean isPauseScreen() { return false; }
}
