package com.henima.battlerestore;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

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
		weather();
		guard();
	}

	/** A weather station over a little wood, east of the town. */
	private void weather() {
		int fx = 120;
		c.getInput().pressKey(o -> o.keyHotbarSlots[4]);
		look(fx - 22.5, g + 14, -32.5, -40, 24);
		c.waitTicks(100);
		run("weather clear");
		run("time set 4000");
		String[] trees = {"oak", "fancy_oak", "birch", "dark_oak", "oak", "birch", "spruce", "fancy_oak"};
		for (int i = 0; i < 5; i++)
			for (int j = 0; j < 5; j++) run("place feature minecraft:%s %d %d %d".formatted(trees[(i * 5 + j) % trees.length], fx - 12 + i * 6 + j % 2 * 2, g, -12 + j * 6));
		run("setblock %d %d %d battlerestore:weather_station".formatted(fx, g, -18));
		world.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos at = new BlockPos(fx, g, -18);
			ZoneManager.get().weather().create(null, level, Bounds.chunks(at, 5, Integer.MAX_VALUE, level.getMinY(), level.getMaxY()), at);
		});
		station(z -> z.everyoneMayEdit = true);
		look(fx - 19.5, g + 4, -30.5, -36, 4);
		c.waitTicks(80);
		c.takeScreenshot("20_summer");

		station(z -> {
			z.pickSeason(2);
			z.changeRate *= 20;
		});
		world.getServer().waitFor(s -> !zone2().changing(), 1200);
		c.waitTicks(140);
		c.takeScreenshot("21_autumn");
		look(fx - 3.5, g + 2, -16.5, -15, -12);
		c.waitTicks(60);
		c.takeScreenshot("21b_autumn_close");
		look(fx + 2.5, g + 1, -8.5, 160, -10);
		c.waitTicks(60);
		c.takeScreenshot("22_autumn_under_trees");

		station(z -> {
			z.pickSeason(3);
			z.changeRate *= 20;
			z.weather = WeatherZone.Weather.SNOW;
		});
		look(fx - 19.5, g + 4, -30.5, -36, 4);
		world.getServer().waitFor(s -> !zone2().changing(), 1200);
		c.waitTicks(500);
		c.takeScreenshot("23_winter_snow");

		station(z -> {
			z.pickSeason(1);
			z.changeRate *= 20;
			z.weather = WeatherZone.Weather.RAIN;
		});
		int edge = world.getServer().computeOnServer(s -> zone2().bounds.maxX());
		look(edge + 5.5, g + 1, -6.5, 90, 2);
		c.waitTicks(200);
		c.takeScreenshot("24_rain_border");
		station(z -> z.weather = WeatherZone.Weather.FOG);
		look(fx - 6.5, g + 2, -20.5, -20, 5);
		c.waitTicks(160);
		c.takeScreenshot("25_fog");
		station(z -> z.weather = WeatherZone.Weather.SANDSTORM);
		c.waitTicks(160);
		c.takeScreenshot("26_sandstorm");
		station(z -> z.weather = WeatherZone.Weather.CLEAR);

		// the station's menu, opened with the mouse
		look(fx + 0.5, g, -15.5, 180, 30);
		c.waitTicks(30);
		openMenu(new BlockPos(fx, g, -18));
		hover(21);
		c.takeScreenshot("27_station_menu");
		c.setScreen(() -> null);
	}

	/** A spawn guard with the player 40 blocks away: natural spawning and a spawner, then its menu. */
	private void guard() {
		int px = -160, pz = 60;
		BlockPos a = new BlockPos(px + 40, g, pz), b = new BlockPos(px - 40, g, pz), device = new BlockPos(px + 40, g, pz - 10);
		look(px + 0.5, g + 1, pz + 0.5, -90, 10);
		c.waitTicks(80);
		run("difficulty normal");
		world.getServer().runOnServer(s -> {
			SelfTest.darkRoom(s.overworld(), a, 7);
			SelfTest.darkRoom(s.overworld(), b, 7);
		});
		run("setblock %d %d %d battlerestore:spawn_guard".formatted(device.getX(), device.getY(), device.getZ()));
		world.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			ZoneManager.get().guards().create(null, level, Bounds.chunks(device, 3, Integer.MAX_VALUE, level.getMinY(), level.getMaxY()), device);
			guardZone().everyoneMayEdit = true;
			expect(!guardZone().contains(px, pz) && guardZone().contains(a.getX() - 8, a.getZ() - 8) && guardZone().contains(a.getX() + 8, a.getZ() + 8), "the rooms are not where they should be");
		});
		c.waitTicks(100);
		int[] n = world.getServer().computeOnServer(s -> {
			ServerLevel level = s.overworld();
			RandomSource r = RandomSource.create(7);
			return new int[] {SelfTest.naturalSpawns(level, a, 7, 80, r), SelfTest.naturalSpawns(level, b, 7, 80, r), SelfTest.monstersAround(level, a, 7)};
		});
		System.out.println("[playthrough] natural spawning with the player 40 blocks away: " + n[0] + " inside the guard, " + n[1] + " outside");
		expect(n[0] == 0 && n[2] == 0, "monsters spawned inside the guard: " + n[0] + " " + n[2]);
		expect(n[1] > 0, "no monster spawned outside the guard either");
		guardSet(z -> z.monsters = false);
		c.waitTicks(3);
		int off = world.getServer().computeOnServer(s -> SelfTest.naturalSpawns(s.overworld(), a, 7, 80, RandomSource.create(8)));
		System.out.println("[playthrough] with the guard off: " + off);
		expect(off > 0, "with the guard off nothing spawns in its room either");
		guardSet(z -> {
			z.monsters = true;
			ZoneManager.get().guards().clear(z);
		});
		run("setblock %d %d %d minecraft:spawner{SpawnData:{entity:{id:\"minecraft:zombie\"}},MaxNearbyEntities:6s,RequiredPlayerRange:64s,Delay:10s}".formatted(a.getX(), a.getY(), a.getZ()));
		c.waitTicks(200);
		int still = world.getServer().computeOnServer(s -> SelfTest.monstersAround(s.overworld(), a, 7));
		expect(still == 0, "the spawner inside the guard spawned " + still);
		guardSet(z -> z.spawners = false);
		world.getServer().waitFor(s -> SelfTest.monstersAround(s.overworld(), a, 7) > 0, 800);
		System.out.println("[playthrough] the spawner works again when allowed");
		run("setblock %d %d %d air".formatted(a.getX(), a.getY(), a.getZ()));
		guardSet(z -> {
			z.spawners = true;
			ZoneManager.get().guards().clear(z);
		});

		look(device.getX() + 2.5, g + 1, device.getZ() - 6.5, 21, 20);
		c.waitTicks(60);
		c.takeScreenshot("28_guard");
		look(device.getX() + 0.5, g, device.getZ() - 2.5, 0, 35);
		c.waitTicks(30);
		openMenu(device);
		hover(10);
		c.takeScreenshot("29_guard_menu");
		c.setScreen(() -> null);
	}

	private static GuardZone guardZone() {
		return ZoneManager.get().guards().zone(1);
	}

	private void guardSet(java.util.function.Consumer<GuardZone> change) {
		world.getServer().runOnServer(s -> {
			change.accept(guardZone());
			ZoneManager.get().guards().changed();
		});
	}

	private static void expect(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	private static WeatherZone zone2() {
		return ZoneManager.get().weather().zone(1);
	}

	private void station(java.util.function.Consumer<WeatherZone> change) {
		world.getServer().runOnServer(s -> {
			change.accept(zone2());
			ZoneManager.get().weather().changed();
		});
	}

	private void look(double x, double y, double z, float yaw, float pitch) {
		run("tp @p %.1f %.1f %.1f %.1f %.1f".formatted(x, y, z, yaw, pitch));
		c.waitTicks(5);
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
