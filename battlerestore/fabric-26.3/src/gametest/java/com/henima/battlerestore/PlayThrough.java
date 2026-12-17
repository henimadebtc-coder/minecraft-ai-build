package com.henima.battlerestore;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;

/** Plays the mod the way a person would, with mouse and keyboard, and takes screenshots on the way. */
public class PlayThrough implements FabricClientGameTest {
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT, RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

	private ClientGameTestContext c;
	private TestSingleplayerContext world;
	private int g;

	@Override
	public void runTest(ClientGameTestContext context) {
		c = context;
		c.getInput().resizeWindow(1280, 720);
		java.util.concurrent.CompletableFuture<?> reload = c.computeOnClient(mc -> {
			mc.options.guiScale().set(3);
			mc.options.languageCode = "zh_cn";
			mc.getLanguageManager().setSelected("zh_cn");
			return mc.reloadResourcePacks();
		});
		c.waitFor(mc -> reload.isDone(), 2400);
		c.waitTicks(40);
		try (TestSingleplayerContext w = c.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE)).create()) {
			world = w;
			w.getConnection().waitForChunksRender();
			play();
		}
	}

	private void play() {
		g = c.computeOnClient(mc -> mc.player.getBlockY());
		run("gamerule send_command_feedback false");
		run("time set 5000");
		run("tp @p 0.5 %d 0.5 0 0".formatted(g));
		town();
		run("give @p battlerestore:restore_core");
		run("give @p battlerestore:zone_marker");
		c.waitTicks(40);

		// place the core
		BlockPos core = new BlockPos(0, g, 3);
		c.getInput().lookAt(0f, 28.4f); // the ground three blocks ahead
		c.waitTicks(3);
		use();
		c.waitFor(mc -> mc.level.getBlockState(core).getBlock() == Content.core(), 100);
		c.waitTicks(20);
		c.takeScreenshot("01_core");

		// its menu, nothing chosen yet
		openMenu(core);
		hover(12);
		c.takeScreenshot("02_choose");
		c.setScreen(() -> null);

		// mark a rectangle from afar
		run("tp @p 0.5 %d 0.5 0 0".formatted(g + 6));
		run("setblock 0 %d 0 glass".formatted(g + 5));
		c.getInput().pressKey(o -> o.keyHotbarSlots[1]);
		c.waitTicks(10);
		c.getInput().lookAt(new BlockPos(-24, g - 1, 8));
		c.waitTicks(3);
		use();
		c.waitTicks(10);
		c.takeScreenshot("03_first_corner");
		c.getInput().lookAt(new BlockPos(24, g - 1, 2));
		c.waitTicks(3);
		use();
		c.waitTicks(25);
		c.takeScreenshot("04_second_corner");

		// the real zone needs the far side too: 9×9 chunks around the core
		run("tp @p 0.5 %d 0.5 0 0".formatted(g));
		run("setblock 0 %d 0 air".formatted(g + 5));
		c.waitTicks(10);
		openMenu(core);
		hover(21);
		c.takeScreenshot("05_choose_marked");
		click(14, LEFT);
		c.waitFor(mc -> mc.level.getBlockState(core).getValue(RestoreCoreBlock.MODE) == 1, 100);
		server(() -> zone().status == Zone.Status.READY, 1200);
		c.waitTicks(30);
		hover(4);
		c.takeScreenshot("06_ready");
		click(10, LEFT);
		server(() -> zone().delaySeconds == 600, 40);
		for (int i = 0; i < 4; i++) click(10, RIGHT);
		server(() -> zone().delaySeconds == 30, 40);
		c.waitTicks(25);
		c.takeScreenshot("07_delay");
		click(23, LEFT);
		c.waitTicks(25);
		c.takeScreenshot("08_delete_asks");
		c.setScreen(() -> null);
		c.waitTicks(120);

		// the battle
		view();
		c.takeScreenshot("10_before");
		for (int i = 0; i < 26; i++) run("summon tnt %d %d %d {fuse:%d}".formatted(-20 + i * 37 % 41, g + 1 + i * 5 % 14, 13 + i * 23 % 26, 20 + i * 2));
		c.waitTicks(140);
		c.takeScreenshot("11_after_battle");
		run("tp @p 0.5 %d 0.5 0 0".formatted(g));
		c.waitTicks(5);
		openMenu(core);
		c.waitTicks(25);
		hover(4);
		c.takeScreenshot("12_menu_damaged");
		c.setScreen(() -> null);
		view();
		int[] total = new int[1];
		server(() -> {
			total[0] = zone().damage();
			return true;
		}, 1);
		server(() -> zone().damage() < total[0] * 0.8, 2400);
		c.takeScreenshot("13_rebuilding_a");
		server(() -> zone().damage() < total[0] * 0.4, 4800);
		c.takeScreenshot("14_rebuilding_b");
		server(() -> zone().damage() <= 1, 4800); // the block we stand on stays until we leave
		c.waitTicks(5);
		c.takeScreenshot("15_done");

		// borders while holding the marker, and the creative tab's items in hand
		run("tp @p -70.5 %d 10.5 -90 10".formatted(g + 4));
		c.getInput().pressKey(o -> o.keyHotbarSlots[1]);
		c.waitTicks(40);
		c.takeScreenshot("16_border");
		c.getInput().pressKey(o -> o.keyInventory);
		c.waitTicks(10);
		c.takeScreenshot("17_inventory");
		c.setScreen(() -> null);
	}

	/** Clicks "use" once. */
	private void use() {
		c.getInput().pressKey(o -> o.keyUse);
		c.waitTicks(5);
	}

	private void openMenu(BlockPos core) {
		c.getInput().lookAt(core);
		c.waitTicks(3);
		use();
		c.waitForScreen(ContainerScreen.class);
		c.waitTicks(5);
	}

	private void hover(int slot) {
		double[] p = c.computeOnClient(mc -> {
			double s = mc.getWindow().getGuiScale();
			int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2, top = (mc.getWindow().getGuiScaledHeight() - 168) / 2;
			return new double[] {(left + 16 + slot % 9 * 18) * s, (top + 26 + slot / 9 * 18) * s};
		});
		c.getInput().setCursorPos(p[0], p[1]);
		c.waitTicks(3);
	}

	private void click(int slot, int button) {
		hover(slot);
		c.getInput().pressMouse(button);
		c.waitTicks(5);
	}

	private void view() {
		c.getInput().pressKey(o -> o.keyHotbarSlots[4]);
		run("tp @p -34.5 %d -6.5 -42 24".formatted(g + 22));
		run("setblock -35 %d -7 barrier".formatted(g + 21));
		c.waitTicks(40);
	}

	private Zone zone() {
		return ZoneManager.get().zone(1);
	}

	private void server(java.util.function.BooleanSupplier done, int timeout) {
		world.getServer().waitFor(s -> done.getAsBoolean(), timeout);
	}

	private void run(String command) {
		world.getServer().runCommand(command);
	}

	private void fill(int x0, int y0, int z0, int x1, int y1, int z1, String block) {
		run("fill %d %d %d %d %d %d %s".formatted(x0, g + y0, z0, x1, g + y1, z1, block));
	}

	private void town() {
		fill(-24, -1, 8, 24, -1, 42, "smooth_stone");
		fill(-24, -1, 22, 24, -1, 27, "gray_concrete");
		fill(-2, -1, 8, 3, -1, 42, "gray_concrete");
		tower(-22, 10, 9, 9, 16, "white_concrete", "light_blue_stained_glass");
		tower(6, 10, 10, 9, 11, "bricks", "glass");
		tower(-20, 30, 13, 10, 8, "quartz_bricks", "gray_stained_glass");
		tower(7, 30, 14, 10, 13, "light_gray_concrete", "cyan_stained_glass");
		for (int x = -21; x <= 21; x += 6) if (x < -3 || x > 4) {
			fill(x, 0, 21, x, 3, 21, "iron_bars");
			fill(x, 4, 21, x, 4, 21, "sea_lantern");
		}
	}

	private void tower(int x, int z, int w, int d, int h, String wall, String glass) {
		fill(x, 0, z, x + w, h, z + d, wall + " hollow");
		for (int y = 1; y < h; y += 3) {
			fill(x + 1, y, z, x + w - 1, y + 1, z, glass);
			fill(x + 1, y, z + d, x + w - 1, y + 1, z + d, glass);
			fill(x, y, z + 1, x, y + 1, z + d - 1, glass);
			fill(x + w, y, z + 1, x + w, y + 1, z + d - 1, glass);
			if (y > 1) fill(x + 1, y - 1, z + 1, x + w - 1, y - 1, z + d - 1, "oak_planks");
		}
		fill(x + w / 2, 0, z, x + w / 2 + 1, 1, z, "air");
	}
}
