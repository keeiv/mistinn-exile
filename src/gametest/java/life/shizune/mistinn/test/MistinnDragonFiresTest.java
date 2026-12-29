package life.shizune.mistinn.test;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.dragon.DragonLamp;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** With its thread it is struck down, without it is struck back: every way a lamp of the white dragon's can go. */
public final class MistinnDragonFiresTest {
	private static int fields;

	/** A dragon on a floor of its own, with somebody before it. */
	private record Field(ServerLevel level, WhiteDragon dragon, ServerPlayer hunter) {
		List<GhostFire> fires(final Predicate<GhostFire> which) {
			return this.level.getEntitiesOfClass(GhostFire.class, this.dragon.getBoundingBox().inflate(60.0), which);
		}

		GhostFire sent() {
			List<GhostFire> all = this.fires(fire -> fire.state() == GhostFire.State.SENT || fire.state() == GhostFire.State.READY);
			return all.isEmpty() ? null : all.getFirst();
		}

		void faces() {
			this.hunter.lookAt(EntityAnchorArgument.Anchor.EYES, this.dragon.where("chest"));
		}
	}

	private static synchronized Field field(final GameTestHelper helper, final int lamps, final double away) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = helper.absolutePos(BlockPos.ZERO).offset(4000 + 160 * fields++, 40, 4000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-34, -1, -34), middle.offset(34, -1, 34))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.teleportTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5 + away);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		dragon.light(lamps);
		Field field = new Field(level, dragon, hunter);
		field.faces();
		return field;
	}

	private static void over(final Field field) {
		field.fires(fire -> true).forEach(GhostFire::discard);
		MockHunter.force(field.level, field.dragon.blockPosition(), 64, false);
		field.dragon.discard();
		field.level.getServer().getPlayerList().remove(field.hunter);
	}

	/** Every bone a move, a lamp or a sound speaks of is there, and every move can be gone through from end to end. */
	@GameTest(maxTicks = 400)
	public void everyMoveRuns(final GameTestHelper helper) {
		Field field = field(helper, 7, 20.0);
		field.hunter.teleportTo(field.dragon.getX() + 30.0, field.dragon.getY(), field.dragon.getZ() - 30.0);
		int[] next = {0};
		helper.onEachTick(() -> {
			// ten ticks into each is as far as its blows and its bones are asked for the first time; the rest are gone through by its own mind
			if (helper.getTick() % 4 == 0 && next[0] < DragonMove.values().length) {
				field.dragon.perform(DragonMove.values()[next[0]++]);
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(next[0] == DragonMove.values().length, "it is not through them yet");
			for (DragonLamp lamp : DragonLamp.values()) {
				Vec3 at = field.dragon.lampTied(lamp);
				helper.assertTrue(at.distanceTo(field.dragon.position()) < 40.0, lamp + " is tied nowhere: " + at);
			}
			over(field);
		});
	}

	/** Left to itself a lamp that is sent finds whoever it was sent to, and costs them something. */
	@GameTest(maxTicks = 300)
	public void itFindsWhoeverStands(final GameTestHelper helper) {
		Field field = field(helper, 5, 26.0);
		helper.runAfterDelay(80, () -> helper.assertTrue(field.dragon.sends(DragonLamp.HORN_LEFT, field.hunter), "there was one to send"));
		helper.runAfterDelay(150, () -> {
			helper.assertTrue(field.hunter.getHealth() < field.hunter.getMaxHealth(), "it did not reach them: " + field.hunter.getHealth());
			helper.assertTrue(field.sent() == null, "it is over with that");
			over(field);
			helper.succeed();
		});
	}

	/** Struck as it comes, it goes back the way it is looked, and the dragon has it. */
	@GameTest(maxTicks = 300)
	public void struckBackItBurns(final GameTestHelper helper) {
		Field field = field(helper, 5, 26.0);
		float[] was = {0.0F};
		boolean[] turned = {false};
		helper.runAfterDelay(80, () -> {
			was[0] = field.dragon.getHealth();
			field.dragon.sends(DragonLamp.HORN_LEFT, field.hunter);
		});
		helper.onEachTick(() -> {
			GhostFire fire = field.sent();
			if (!turned[0] && fire != null && fire.state() == GhostFire.State.SENT && fire.distanceTo(field.hunter) < 4.0) {
				field.faces();
				turned[0] = true;
				fire.hurtServer(field.level, field.level.damageSources().playerAttack(field.hunter), 6.0F);
				helper.assertTrue(fire.state() == GhostFire.State.TURNED, "a blow turns it: " + fire.state());
			}
		});
		helper.runAfterDelay(170, () -> {
			float lost = (was[0] - field.dragon.getHealth()) / field.dragon.getMaxHealth();
			helper.assertTrue(turned[0], "it came");
			helper.assertTrue(lost > 0.02F && lost < 0.03F, "the dragon is burnt by it, by about a fiftieth: " + lost);
			helper.assertTrue(field.hunter.getHealth() == field.hunter.getMaxHealth(), "and they are not");
			over(field);
			helper.succeed();
		});
	}

	/** A guard raised in time sends it back; one that was only up stops it, and it lies before them. */
	@GameTest(maxTicks = 400)
	public void aGuardStopsOrTurnsIt(final GameTestHelper helper) {
		Field field = field(helper, 6, 26.0);
		GhostFire.State[] met = {null, null};
		int[] round = {-1};
		GhostFire[] fire = {null};
		helper.runAfterDelay(80, () -> send(field, round, fire));
		helper.runAfterDelay(200, () -> send(field, round, fire));
		helper.onEachTick(() -> {
			if (round[0] < 0 || fire[0] == null) {
				return;
			}
			field.faces();
			if (fire[0].state() == GhostFire.State.SENT && fire[0].distanceTo(field.hunter) < 2.4 && !ParryService.guarding(field.hunter)) {
				ParryService.forget(field.hunter);
				StaminaService.restore(field.hunter, StaminaService.MAX);
				helper.assertTrue(ParryService.raise(field.hunter), "the guard goes up");
				ParryService.age(field.hunter, round[0] == 0 ? 0 : 7);
			}
			if (met[round[0]] == null && (fire[0].state() == GhostFire.State.TURNED || fire[0].state() == GhostFire.State.LOST || fire[0].state() == GhostFire.State.OUT)) {
				met[round[0]] = fire[0].state();
				ParryService.forget(field.hunter);
			}
		});
		helper.runAfterDelay(300, () -> {
			helper.assertTrue(met[0] == GhostFire.State.TURNED, "a guard in time turns it: " + met[0]);
			helper.assertTrue(met[1] == GhostFire.State.LOST, "a guard that was up stops it: " + met[1]);
			over(field);
			helper.succeed();
		});
	}

	private static void send(final Field field, final int[] round, final GhostFire[] fire) {
		field.hunter.setHealth(field.hunter.getMaxHealth());
		fire[0] = field.fires(each -> each.state() == GhostFire.State.KEPT).getFirst();
		field.dragon.sends(fire[0].lamp(), field.hunter);
		round[0]++;
	}

	/** Enough at one part of it and what hangs there falls; put out where it lies, the dragon is the poorer for it. */
	@GameTest(maxTicks = 300)
	public void struckLooseAndPutOut(final GameTestHelper helper) {
		Field field = field(helper, 7, 20.0);
		float[] was = {0.0F};
		helper.runAfterDelay(80, () -> field.dragon.struckAt(field.level, field.level.damageSources().playerAttack(field.hunter), DragonQuarter.HEAD, field.dragon.getMaxHealth() * 0.025F));
		helper.runAfterDelay(140, () -> {
			List<GhostFire> lies = field.fires(fire -> fire.state() == GhostFire.State.LOST);
			helper.assertTrue(lies.size() == 1, "one fell: " + lies.size());
			int kept = field.fires(fire -> fire.state() == GhostFire.State.KEPT).size();
			helper.assertTrue(kept == 6 && field.dragon.lampsLeft() == 7, "six hang on, and the seventh is not out: " + kept + " of " + field.dragon.lampsLeft());
			helper.assertTrue(lies.getFirst().getY() < field.dragon.getY() + 1.0, "it lies on the ground");
			was[0] = field.dragon.getHealth();
			lies.getFirst().hurtServer(field.level, field.level.damageSources().playerAttack(field.hunter), 3.0F);
		});
		helper.runAfterDelay(170, () -> {
			float lost = (was[0] - field.dragon.getHealth()) / field.dragon.getMaxHealth();
			helper.assertTrue(lost > 0.008F && lost < 0.012F, "a hundredth of it goes with a lamp: " + lost);
			helper.assertTrue(field.fires(fire -> fire.state() == GhostFire.State.LOST).isEmpty(), "and that is out");
			helper.assertTrue(field.dragon.lampsLeft() == 6, "six are left it: " + field.dragon.lampsLeft());
			over(field);
			helper.succeed();
		});
	}
}
