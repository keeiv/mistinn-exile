package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.Set;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.path.ThoughtClient;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.path.Thought;
import life.shizune.mistinn.path.ThoughtPayload;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Developer mode: nothing of 3412．鏽錨使徒's mind is sent while it is off; on, every tick of it comes, with what they see, what they
 * weigh and what they do, and it is shown as code or in plain words.
 */
public final class MistinnThoughtTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(mc -> ThoughtClient.set(false));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("time set noon");
			context.waitTicks(10);
			world.getServer().runOnServer(MistinnThoughtTest::sparring);
			for (int i = 0; i < 80; i++) {
				world.getServer().runOnServer(MistinnThoughtTest::step);
				context.waitTick();
			}
			check(context.computeOnClient(mc -> ThoughtClient.last() == null), "nothing is heard of them while it is off");
			context.runOnClient(mc -> {
				ThoughtClient.set(true);
				ClientSettings.set(ClientSettings.PLAIN_WORDS, false);
			});
			Set<Thought> thought = EnumSet.noneOf(Thought.class);
			long first = -1;
			long last = -1;
			int heard = 0;
			boolean weighed = false;
			boolean answered = false;
			boolean moved = false;
			for (int i = 0; i < 900; i++) {
				world.getServer().runOnServer(MistinnThoughtTest::step);
				context.waitTick();
				ThoughtPayload now = context.computeOnClient(mc -> ThoughtClient.last());
				if (now != null && now.time() != last) {
					first = first < 0 ? now.time() : first;
					last = now.time();
					heard++;
					thought.add(now.thought());
					weighed |= now.blows().size() >= 2 && Math.abs(now.blows().stream().mapToDouble(ThoughtPayload.Option::odds).sum() - 1.0) < 0.01;
					answered |= now.answers().size() >= 2;
					moved |= now.move() != null && now.tick() > 2;
				}
				if (i == 300 || i == 420 || i == 480) {
					picture(context, "thought_code_" + i);
				}
				if (i == 500) {
					context.runOnClient(mc -> ClientSettings.set(ClientSettings.PLAIN_WORDS, true));
				}
				if (i == 600 || i == 720 || i == 860) {
					picture(context, "thought_plain_" + i);
				}
			}
			System.out.println("[mistinn thought] heard " + heard + " ticks of " + (last - first + 1) + ": " + thought);
			check(heard > 700, "every tick of their mind comes: " + heard);
			check(thought.contains(Thought.BLOW) && thought.contains(Thought.WAIT) && thought.contains(Thought.MOVING), "choosing, waiting and carrying out");
			check(weighed, "with what each blow was worth, adding up to one");
			check(answered, "and each answer to a swing");
			check(moved, "and how far into a move they are");
			context.runOnClient(mc -> ThoughtClient.set(false));
			context.waitTicks(5);
			check(context.computeOnClient(mc -> ThoughtClient.last() == null), "switched off again, nothing more is sent");
		} finally {
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.PLAIN_WORDS, false));
		}
	}

	private static void picture(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos", "thought")));
	}

	/** The hunter turned to them, walking up, with a swing now and then. */
	private static void step(final MinecraftServer server) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		RustApostle apostle = server.overworld().getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(64.0)).getFirst();
		Vec3 to = apostle.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
		float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
		Vec3 at = to.length() > 3.2 ? player.position().add(to.normalize().scale(0.2)) : player.position();
		at = new Vec3(Math.clamp(at.x, -20.0, 20.0), at.y, Math.clamp(at.z, -20.0, 20.0));
		player.teleportTo(server.overworld(), at.x, 200.0, at.z, Set.of(), yaw, 0.0F, true);
		if (server.overworld().getGameTime() % 17 == 0) {
			player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		}
		player.setHealth(player.getMaxHealth());
		apostle.setHealth(apostle.getMaxHealth());
	}

	private static void sparring(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		for (BlockPos stone : BlockPos.betweenClosed(new BlockPos(-30, 199, -30), new BlockPos(30, 199, 30))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, 0.5, 200.0, 0.5, Set.of(), 0.0F, 0.0F, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
		BodyService.restoreAll(player);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(0.5, 200.0, 7.5, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn thought] ok: " + what);
	}
}
