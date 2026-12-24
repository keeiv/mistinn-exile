package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.client.work.FoundryScreen;
import life.shizune.mistinn.client.work.WorksPostScreen;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.work.FoundryService;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlock;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** 工樁 as hunters use it: its words fit in every language, a work is chosen and paid for on the screen, and each stage is photographed as it stands. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnWorksScreenTest implements FabricClientGameTest {
	private static final int APART = 40;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (Work work : Work.values()) {
					String key = "work.mistinn." + work.getSerializedName();
					check(language.has(key) && mc.font.width(language.getOrDefault(key)) <= WorksPostScreen.NAME, code + " fits: " + key);
					for (int stage = 1; stage <= Work.STAGES; stage++) {
						String told = language.getOrDefault(key + "." + stage);
						int lines = mc.font.getSplitter().splitLines(FormattedText.of(told), WorksPostScreen.LINE, Style.EMPTY).size();
						check(language.has(key + "." + stage) && lines <= WorksPostScreen.LINES, code + " fits: " + told);
					}
				}
				for (String button : new String[] {"salt", "hides", "innards", "choose"}) {
					check(mc.font.width(language.getOrDefault("gui.mistinn.work." + button)) <= WorksPostScreen.BUTTON - 6, code + " fits its button: " + button);
				}
				for (String button : new String[] {"melt", "recast", "move"}) {
					String words = language.getOrDefault("gui.mistinn.foundry." + button).replace("%s", "3000");
					check(mc.font.width(words) <= FoundryScreen.BUTTON - 6, code + " fits its button: " + words);
				}
				check(mc.font.width(language.getOrDefault("gui.mistinn.work.foundry")) <= WorksPostScreen.USE - 6, code + " fits the way into the foundry");
				check(mc.font.getSplitter().splitLines(FormattedText.of(language.getOrDefault("gui.mistinn.foundry.no_weapon")), FoundryScreen.LINE, Style.EMPTY).size() <= 4,
					code + " fits what the foundry wants");
				String most = language.getOrDefault("gui.mistinn.work.shares_so_far").replace("%s", "60");
				check(mc.font.width(most) <= WorksPostScreen.LINE, code + " fits its bar: " + most);
			}
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 1000");
			for (Work work : Work.values()) {
				this.work(context, world, work);
			}
		}
	}

	private void work(final ClientGameTestContext context, final TestSingleplayerContext world, final Work work) {
		BlockPos post = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(GameType.CREATIVE);
			player.connection.teleport(player.getBlockX() + APART + 0.5, player.getY(), player.getBlockZ() + 0.5, 180.0F, 4.0F);
			BlockPos at = player.blockPosition().offset(0, 0, -3);
			player.level().setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState().setValue(WorksPostBlock.FACING, Direction.SOUTH));
			return at;
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.gui.setScreen(new WorksPostScreen(post)));
		context.waitTicks(5);
		if (work.ordinal() == 0) {
			context.takeScreenshot("mistinn-works-choose");
		}
		act(context, WorkService.Act.CHOOSE, work);
		for (int stage = 1; stage <= Work.STAGES; stage++) {
			act(context, WorkService.Act.SALT, work);
			if (stage == 2) {
				context.takeScreenshot("mistinn-works-" + work.getSerializedName() + "-paying");
			}
			act(context, WorkService.Act.HIDES, work);
			int up = stage;
			check(world.getServer().computeOnServer(server -> ((WorksPostBlockEntity) player(server).level().getBlockEntity(post)).standing()) == up, work + " stage " + stage + " is up");
		}
		context.takeScreenshot("mistinn-works-" + work.getSerializedName() + "-whole");
		if (work == Work.FOUNDRY) {
			this.foundry(context, world, post);
		}
		context.runOnClient(mc -> mc.gui.setScreen(null));
		world.getServer().runOnServer(server -> player(server).setGameMode(GameType.SPECTATOR));
		context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
		int[][] views = {{0, 9, 17, 180}, {-14, 14, 8, 230}, {11, 4, -17, 40}};
		for (int i = 0; i < views.length; i++) {
			int[] view = views[i];
			world.getServer().runOnServer(server -> player(server).connection.teleport(post.getX() + 0.5 + view[0], post.getY() + view[1], post.getZ() + 0.5 + view[2], view[3], 14.0F));
			context.waitTicks(20);
			context.takeScreenshot("mistinn-works-" + work.getSerializedName() + "-view-" + i);
		}
		world.getServer().runOnServer(server -> player(server).connection.teleport(post.getX() + 0.5, post.getY(), post.getZ() + 3.5, 180.0F, 0.0F));
	}

	/** Its own screen: a heart melted, one cast anew, and a weapon's awakening moved. */
	private void foundry(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos post) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = player(server);
			hunter.getInventory().clearContent();
			ItemStack held = new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id("liberated_blade")));
			Awakening.choose(held, Trait.at(1).getFirst());
			hunter.setItemInHand(InteractionHand.MAIN_HAND, held);
			hunter.addItem(new ItemStack(Rageheart.EMBER.item(), 3));
			hunter.addItem(new ItemStack(Rageheart.MIST.item(), 12));
			hunter.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id("liberated_silver_blade"))));
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gui.setScreen(new FoundryScreen(post)));
		context.waitTicks(5);
		context.takeScreenshot("mistinn-works-foundry-use");
		for (FoundryService.Act act : FoundryService.Act.values()) {
			context.runOnClient(mc -> ((FoundryScreen) mc.gui.screen()).act(act));
			context.waitTicks(8);
		}
		check(world.getServer().computeOnServer(server -> Carried.count(player(server), Rageheart.RIME.item()) == 1 && Carried.count(player(server), HuntItems.CORE_SHARD) == FoundryService.MELTED
			&& Awakening.traits(player(server).getMainHandItem()).isEmpty()), "melted, cast and moved from the screen");
		context.takeScreenshot("mistinn-works-foundry-used");
	}

	private static void act(final ClientGameTestContext context, final WorkService.Act act, final Work work) {
		context.runOnClient(mc -> ((WorksPostScreen) mc.gui.screen()).act(act, work));
		context.waitTicks(8);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn works] ok: " + message);
	}
}
