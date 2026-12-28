package net.kinggregv.plotarmor.gametest;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;

/** A real game falls with right click held, without lag and with 200 ms of it. Prints "[clutch test] OK". */
public final class ClutchTest implements FabricClientGameTest {
	private static volatile int lag;
	private ClientGameTestContext ctx;
	private TestServerContext server;
	private int x;
	private float health = 20;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		this.ctx = ctx;
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			server = world.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("difficulty normal");
			ctx.waitTicks(80);
			ctx.runOnClient(mc -> addLag(mc.getConnection().getConnection()));
			String me = server.computeOnServer(s -> player(s).getGameProfile().name());

			check(fall("dirt", 60, 90, false) <= 0, "test setup: a fall should be deadly");
			int deaths = 0;
			for (int height = 60; height < 120; height += 10) {
				if (fall("water_bucket", height, 90, true) <= 0) deaths++;
			}
			// the game's own timing is right now and then
			System.out.println("[clutch test] without plot armor " + deaths + " of 6 falls were deadly");
			check(deaths > 0, "no difference without plot armor");
			server.runCommand("plotarmor give " + me);
			for (int ms : new int[]{0, 200}) {
				lag = ms;
				String with = " with " + ms + " ms lag";
				// different heights reach the ground at different points of a tick
				for (int height : new int[]{24, 29, 37, 48, 60, 61, 62, 100, 180}) {
					check(fall("water_bucket", height, 90, true) == 20, "water from " + height + with + " left " + health());
					check(holds("bucket"), "picked the water up again in the same click" + with);
				}
				// a new click does pick it up
				ctx.waitTicks(10);
				ctx.getInput().holdKeyFor(o -> o.keyUse, 2);
				ctx.waitTicks(15);
				check(holds("water_bucket"), "a new click didn't pick the water up" + with);
				check(fall("water_bucket", 60, 80, true) == 20, "water, not looking quite straight down" + with);
				for (String item : new String[]{"slime_block", "cobweb", "powder_snow_bucket", "scaffolding", "axolotl_bucket"}) {
					check(fall(item, 61, 90, true) == 20, item + with + " left " + health());
				}
				float hay = fall("hay_block", 40, 90, true);
				check(hay > 10 && hay < 20, "hay" + with + " left " + hay);
			}
			lag = 0;
			health = 5;
			check(fall("water_bucket", 9, 90, true) == 5, "a short fall that would kill");
			check(holds("bucket"), "picked the water up again after a short fall");
			health = 20;
			int hurt = 0;
			boolean refilled = false;
			for (int height = 10; height < 22; height += 2) {
				if (fall("water_bucket", height, 90, true) < 20) hurt++;
				refilled |= holds("water_bucket");
			}
			check(hurt > 0 && refilled, "helped with falls that don't kill: " + hurt + " hurt, " + refilled);
			check(fall("water_bucket", 60, 90, false) <= 0, "clutched without holding right click");
			check(fall("water_bucket", 60, 0, true) <= 0, "clutched while looking ahead");
			check(fall("dirt", 60, 90, true) <= 0, "clutched with dirt");
		}
		System.out.println("[clutch test] OK");
		System.out.flush();
	}

	/** Falls onto a fresh spot; the health left. */
	private float fall(String item, int height, int pitch, boolean hold) {
		x += 20; // water from the last one flows 7 blocks
		if (ctx.computeOnClient(mc -> mc.player.isDeadOrDying())) {
			ctx.runOnClient(mc -> mc.player.respawn());
			ctx.waitTicks(30);
			ctx.setScreen(() -> null);
			ctx.waitTicks(70);
		}
		server.runCommand("clear @a");
		server.runOnServer(s -> player(s).setHealth(health));
		server.runCommand("item replace entity @a weapon.mainhand with " + item);
		server.runCommand("tp @a " + x + ".5 " + (-60 + height) + " 0.5 0 " + pitch);
		ctx.waitTicks(2);
		if (hold) ctx.getInput().holdKey(o -> o.keyUse);
		// 180 blocks take 5.5 seconds
		ctx.waitTicks(20 + (int) (height < 40 ? height * 1.2 + 15 : height * 0.6 + 25) + lag / 50 * 2);
		ctx.getInput().releaseKey(o -> o.keyUse);
		System.out.println("[clutch test] " + item + " from " + height + ": " + server.computeOnServer(s -> player(s).getHealth()
				+ " health, y " + player(s).getY() + ", holding " + player(s).getMainHandItem() + ", " + player(s).gameMode.getGameModeForPlayer()));
		return health();
	}

	private float health() {
		return server.computeOnServer(s -> player(s).getHealth());
	}

	private boolean holds(String item) {
		return server.computeOnServer(s -> player(s).getMainHandItem().is(item.equals("bucket") ? Items.BUCKET : Items.WATER_BUCKET));
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().get(0);
	}

	/** Everything the server sends arrives late, as on a server far away. */
	private static void addLag(Connection connection) {
		try {
			Field field = Connection.class.getDeclaredField("channel");
			field.setAccessible(true);
			((Channel) field.get(connection)).pipeline().addFirst(new ChannelInboundHandlerAdapter() {
				@Override
				public void channelRead(ChannelHandlerContext c, Object message) {
					if (lag == 0) c.fireChannelRead(message);
					else c.executor().schedule(() -> c.fireChannelRead(message), lag, TimeUnit.MILLISECONDS);
				}
			});
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}

	private static void check(boolean ok, String problem) {
		if (!ok) throw new AssertionError(problem);
	}
}
