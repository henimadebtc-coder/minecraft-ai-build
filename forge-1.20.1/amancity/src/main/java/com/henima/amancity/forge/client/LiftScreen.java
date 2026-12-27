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
    private LiftScreen(LiftCar car) { super(Component.translatable("amancity.lift.title")); this.car = car; }
    public static void open(int id) { Minecraft m = Minecraft.getInstance(); if (m.level != null && m.level.getEntity(id) instanceof LiftCar c && (m.screen == null || m.screen instanceof LiftScreen)) m.setScreen(new LiftScreen(c)); }
    @Override protected void init() {
        int n = Math.max(1, car.count()), rows = Math.max(1, Math.min(n, Math.max(4, (height - 96) / 22))), cols = (n + rows - 1) / rows; if (cols > 1) rows = (n + cols - 1) / cols;
        int bw = cols > 10 ? 26 : 34; w = Math.max(cols * (bw + 4) + 20, 130); h = rows * 22 + 62; x0 = (width - w) / 2; y0 = (height - h) / 2; int left = (width - cols * (bw + 4) + 4) / 2;
        for (int i = 0; i < n; i++) { int f = i, r = rows - 1 - i / cols, c = i % cols; boolean here = i == car.floor() && !car.isMoving();
            Button b = Button.builder(Component.literal(car.label(i)).withStyle(s -> s.withColor(here ? 0xFFD84A : car.label(f).equals("1") ? 0x8CF0A0 : 0xFFFFFF)), q -> { Net.choose(car.getId(), f); onClose(); }).bounds(left + c * (bw + 4), y0 + 26 + r * 22, bw, 20).build(); addRenderableWidget(b); }
        addRenderableWidget(Button.builder(Component.translatable("amancity.lift.open"), q -> { Net.choose(car.getId(), car.floor()); onClose(); }).bounds(x0 + 8, y0 + h - 28, w / 2 - 12, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("amancity.lift.close"), q -> { Net.choose(car.getId(), Net.CLOSE); onClose(); }).bounds(x0 + w / 2 + 4, y0 + h - 28, w / 2 - 12, 20).build());
    }
    @Override public void render(GuiGraphics g, int mx, int my, float t) {
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, 0xFF20242A); g.fillGradient(x0, y0, x0 + w, y0 + h, 0xF0A9B0B8, 0xF07C848E); g.fill(x0 + 8, y0 + 6, x0 + w - 8, y0 + 21, 0xFF101216);
        String s = car.isMoving() ? "..." : car.label(car.floor()); g.drawCenteredString(font, Component.translatable("amancity.lift.at", s), width / 2, y0 + 10, 0xFF8A3C); super.render(g, mx, my, t);
    }
    @Override public void tick() { if (!car.isAlive() || minecraft == null || minecraft.player == null || minecraft.player.distanceToSqr(car) > 16) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
