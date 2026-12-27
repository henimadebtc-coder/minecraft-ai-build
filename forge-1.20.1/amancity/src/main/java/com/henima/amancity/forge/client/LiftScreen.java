package com.henima.amancity.forge.client;

import com.henima.amancity.forge.LiftCar;
import com.henima.amancity.forge.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The floor buttons inside a lift: highest floor on top, the entrance floor marked. */
public class LiftScreen extends Screen {
    private final LiftCar car; private int x0, y0, w, h;
    private final java.util.List<String> names; private int page = -1;
    private LiftScreen(LiftCar car, java.util.List<String> names) { super(Component.translatable("amancity.lift.title")); this.car = car; this.names = names; }
    private static java.util.List<String> last = java.util.List.of();
    public static void open(int id) { open(id, last); }
    public static void open(int id, java.util.List<String> names) { last = names; Minecraft m = Minecraft.getInstance(); if (m.level != null && m.level.getEntity(id) instanceof LiftCar c && (m.screen == null || m.screen instanceof LiftScreen)) m.setScreen(new LiftScreen(c, names)); }
    @Override protected void init() {
        int n = names.size(), longest = 0; for (String q : names) longest = Math.max(longest, font.width(q)); int bw = Math.max(n > 60 ? 26 : 34, longest + 10), maxRows = Math.max(4, (height - 110) / 22), maxCols = Math.max(1, Math.min(14, (width - 40) / (bw + 4)));
        int per = Math.min(Math.max(1, n), maxRows * maxCols), pages = Math.max(1, (n + per - 1) / per), rows = Math.min(per, maxRows), cols = (per + rows - 1) / rows; if (cols > 1) rows = (per + cols - 1) / cols; if (page < 0) page = Math.min(pages - 1, car.floor() / per); page = Math.min(page, pages - 1);
        w = Math.max(cols * (bw + 4) + 20, 130); h = rows * 22 + 62 + (pages > 1 ? 24 : 0); x0 = (width - w) / 2; y0 = (height - h) / 2; int left = (width - cols * (bw + 4) + 4) / 2;
        for (int i = page * per; i < Math.min(n, (page + 1) * per); i++) { int f = i, k = i - page * per, r = rows - 1 - k / cols, c = k % cols; boolean here = i == car.floor() && !car.isMoving();
            addRenderableWidget(Button.builder(Component.literal(names.get(i)).withStyle(s -> s.withColor(here ? 0xFFD84A : names.get(f).equals("1") ? 0x8CF0A0 : 0xFFFFFF)), q -> { Net.choose(car.getId(), f); onClose(); }).bounds(left + c * (bw + 4), y0 + 26 + r * 22, bw, 20).build()); }
        if (pages > 1) { addRenderableWidget(Button.builder(Component.literal("▼"), q -> { page = Math.max(0, page - 1); rebuildWidgets(); }).bounds(x0 + 8, y0 + h - 52, w / 2 - 12, 20).build()); addRenderableWidget(Button.builder(Component.literal("▲"), q -> { page = Math.min(pages - 1, page + 1); rebuildWidgets(); }).bounds(x0 + w / 2 + 4, y0 + h - 52, w / 2 - 12, 20).build()); }
        addRenderableWidget(Button.builder(Component.translatable("amancity.lift.open"), q -> { Net.choose(car.getId(), car.floor()); onClose(); }).bounds(x0 + 8, y0 + h - 28, w / 2 - 12, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("amancity.lift.close"), q -> { Net.choose(car.getId(), Net.CLOSE); onClose(); }).bounds(x0 + w / 2 + 4, y0 + h - 28, w / 2 - 12, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, 0xFF20242A); g.fillGradient(x0, y0, x0 + w, y0 + h, 0xF0A9B0B8, 0xF07C848E); g.fill(x0 + 8, y0 + 6, x0 + w - 8, y0 + 21, 0xFF101216);
        String s = car.isMoving() || car.floor() >= names.size() ? "..." : names.get(car.floor()); g.drawCenteredString(font, Component.translatable("amancity.lift.at", s), width / 2, y0 + 10, 0xFF8A3C); super.render(g, mx, my, t);
    }
    @Override public void tick() { if (!car.isAlive() || minecraft == null || minecraft.player == null || minecraft.player.distanceToSqr(car) > 16) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
