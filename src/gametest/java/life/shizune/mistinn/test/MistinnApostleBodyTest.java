package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleHurt;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/**
 * 3412's body in a fight between equals. A hunter's blow falls where their eyes are set and takes the same from the
 * body as from the bar; a part that gives out changes what they can do, not how long they last; they fall when the
 * whole is spent and not before; health given back by anything is given to the body too; and sent for the thing, or
 * as the Helm, they keep no such body at all.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleBodyTest implements FabricClientGameTest {
	private static final float PER_HEALTH = BodyPart.MAX * 6.0F / 400.0F;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			world.getServer().runOnServer(MistinnApostleBodyTest::blowsFallWhereTheEyesAreSet);
			world.getServer().runOnServer(MistinnApostleBodyTest::aPartGoneChangesWhatTheyCanDo);
			int id = world.getServer().computeOnServer(MistinnApostleBodyTest::healthGivenBackBegins);
			context.waitTicks(4);
			world.getServer().runOnServer(server -> healthGivenBackIsTheBodys(server, id));
			world.getServer().runOnServer(MistinnApostleBodyTest::theyFallWhenTheWholeIsSpent);
			world.getServer().runOnServer(MistinnApostleBodyTest::sentForTheThingTheyKeepNone);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** One of them on a flat floor, three blocks in front of the hunter and facing them, in a fight between equals. */
	private static RustApostle sparring(final MinecraftServer server, final boolean still) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		BlockPos floor = player.blockPosition().above(20);
		for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-6, -1, -6), floor.offset(6, -1, 6))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		for (RustApostle old : level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(32.0))) {
			old.discard();
		}
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 3.5, 180.0F, 0.0F);
		apostle.yBodyRot = 180.0F;
		level.addFreshEntity(apostle);
		apostle.setNoAi(still);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
		return apostle;
	}

	private static BodyPart strike(final MinecraftServer server, final RustApostle apostle, final float pitch, final float amount) {
		ServerPlayer player = player(server);
		player.setXRot(pitch);
		Body before = apostle.flesh.body();
		float health = apostle.getHealth();
		apostle.damageCooldownTime = 0;
		check(apostle.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player), amount), "the blow lands");
		float lost = health - apostle.getHealth();
		float fromBody = before.total() - apostle.flesh.body().total();
		check(lost > 0.0F && Math.abs(fromBody - lost * PER_HEALTH) < 0.05F, "a blow takes the same from the body as from the bar: " + lost + " and " + fromBody);
		check(Math.abs(apostle.flesh.body().total() - apostle.getHealth() * PER_HEALTH) < 0.6F, "and the two agree after it: " + apostle.flesh.body().total() + " against "
			+ apostle.getHealth());
		return apostle.flesh.last();
	}

	private static void blowsFallWhereTheEyesAreSet(final MinecraftServer server) {
		RustApostle apostle = sparring(server, true);
		check(apostle.flesh.awake() && apostle.flesh.body().equals(Body.FULL) && apostle.flesh.hurt() == ApostleHurt.WHOLE, "a fight between equals begins whole");
		int head = 0;
		int legs = 0;
		int middle = 0;
		// many light blows rather than a few heavy ones: the same hurt in all, and a stray blade or two cannot decide it
		for (int i = 0; i < 30; i++) {
			head += strike(server, apostle, -3.0F, 1.0F) == BodyPart.HEAD ? 1 : 0;
			legs += strike(server, apostle, 24.0F, 1.0F).isLeg() ? 1 : 0;
			BodyPart level = strike(server, apostle, 9.0F, 1.0F);
			middle += level == BodyPart.TORSO || level.isArm() ? 1 : 0;
		}
		// a blade strays a little: nearly every one, not every one
		check(head >= 21, "eyes on the head, the head: " + head + " of 30");
		check(legs >= 21, "eyes on the legs, a leg: " + legs + " of 30");
		check(middle >= 18, "eyes on the body, the body or an arm: " + middle + " of 30");
		check(apostle.flesh.body().get(BodyPart.HEAD) < BodyPart.MAX, "and the head has been hurt by it: " + apostle.flesh.body().health());
		apostle.discard();
	}

	private static void aPartGoneChangesWhatTheyCanDo(final MinecraftServer server) {
		RustApostle apostle = sparring(server, true);
		double pace = apostle.getAttributeValue(Attributes.MOVEMENT_SPEED);
		for (int i = 0; i < 40 && apostle.flesh.body().destroyedCount() == 0; i++) {
			strike(server, apostle, 24.0F, 12.0F);
		}
		Body body = apostle.flesh.body();
		check(body.destroyed(BodyPart.LEFT_LEG) || body.destroyed(BodyPart.RIGHT_LEG), "blows on the legs take a leg: " + body.health());
		check(apostle.isAlive() && apostle.getHealth() > 200.0F, "which does not end them: " + apostle.getHealth());
		check(!apostle.flesh.hurt().springs(), "but on one leg nothing is crossed in a bound");
		check(apostle.getAttributeValue(Attributes.MOVEMENT_SPEED) < pace * 0.8, "and they are slower for it: " + apostle.getAttributeValue(Attributes.MOVEMENT_SPEED));
		float health = apostle.getHealth();
		strike(server, apostle, 24.0F, 12.0F);
		check(Math.abs(health - apostle.getHealth() - 12.0F) < 0.01F, "a blow on a leg that has gone takes from the rest what it would have: " + (health - apostle.getHealth()));
		apostle.discard();
	}

	private static int healthGivenBackBegins(final MinecraftServer server) {
		RustApostle apostle = sparring(server, false);
		apostle.flesh.set(apostle, BodyPart.RIGHT_ARM, 20.0F);
		apostle.flesh.set(apostle, BodyPart.TORSO, 30.0F);
		check(Math.abs(apostle.getHealth() - (480.0F - 110.0F) / PER_HEALTH) < 0.05F, "the bar follows the body: " + apostle.getHealth());
		apostle.setHealth(apostle.getHealth() + 50.0F);
		return apostle.getId();
	}

	private static void healthGivenBackIsTheBodys(final MinecraftServer server, final int id) {
		RustApostle apostle = (RustApostle) server.overworld().getEntity(id);
		check(apostle != null && apostle.isAlive(), "they are still there");
		Body body = apostle.flesh.body();
		check(Math.abs(body.total() - apostle.getHealth() * PER_HEALTH) < 0.6F, "health given back is given to the body: " + body.total() + " against " + apostle.getHealth());
		check(body.get(BodyPart.RIGHT_ARM) > 20.0F, "the most hurt part first: " + body.health());
		apostle.discard();
	}

	private static void theyFallWhenTheWholeIsSpent(final MinecraftServer server) {
		RustApostle apostle = sparring(server, true);
		int blows = 0;
		while (apostle.isAlive() && blows < 60) {
			apostle.damageCooldownTime = 0;
			player(server).setXRot(5.0F);
			apostle.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 20.0F);
			blows++;
			check(!apostle.isAlive() || apostle.flesh.body().total() > 0.0F, "they stand while anything of them is left");
		}
		// twenty for the four hundred of health, and one for the shell the armour gives back under a quarter of it
		check(blows == 21, "twenty blows of twenty wherever they fall, and one more for the shell: " + blows);
		check(apostle.flesh.body().total() <= 0.5F, "and they fall with nothing left: " + apostle.flesh.body().health());
		apostle.discard();
	}

	private static void sentForTheThingTheyKeepNone(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		RustApostle sent = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(sent != null, "one of them can be made");
		sent.snapTo(player.getX(), player.getY(), player.getZ() + 3.0, 180.0F, 0.0F);
		level.addFreshEntity(sent);
		sent.setNoAi(true);
		sent.hunt(player);
		sent.hurtServer(level, level.damageSources().playerAttack(player), 20.0F);
		check(!sent.flesh.awake() && sent.flesh.body().equals(Body.FULL) && sent.flesh.hurt() == ApostleHurt.WHOLE, "sent for the thing, they are struck as they always were");
		sent.discard();
		RustApostle helm = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(helm != null, "nor can the Helm not be made");
		helm.snapTo(player.getX(), player.getY(), player.getZ() + 3.0, 180.0F, 0.0F);
		level.addFreshEntity(helm);
		helm.setNoAi(true);
		helm.becomeHelm();
		helm.hurtServer(level, level.damageSources().playerAttack(player), 20.0F);
		check(!helm.flesh.awake() && helm.flesh.body().equals(Body.FULL), "and the Helm keeps its own terms");
		helm.discard();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn apostle body] ok: " + what.split(":")[0]);
	}
}
