package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.ThornChecks;
import life.shizune.mistinn.hunt.ThornPursuit;
import life.shizune.mistinn.hunt.ThornSpoils;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.thorn.ThornHand;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.ThornStake;
import life.shizune.mistinn.thorn.ThornTale;
import life.shizune.mistinn.thorn.Thorncrown;
import life.shizune.mistinn.trap.TrapBlock;
import life.shizune.mistinn.trap.TrapHand;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A thorncrown nobody has sent for, in somebody else's hunt: when it stirs, when it does not, and who has the beast in the end. */
public final class MistinnThornIntrusionTest {
	private static final int SETTLES = 70;
	/** How much of the beast a hunter leaves standing for it to take. */
	private static final float LEFT_FOR_IT = 20.0F;
	/** In how many places beside it a beast is set to see what it does about it. */
	private static final int BESIDES = 8;

	/** One hunt with one of them in it, on ground of its own. */
	static final class Hunt {
		final ServerLevel level;
		final BlockPos middle;
		final GreatBeast prey;
		final ServerPlayer hunter;
		final Thorncrown crown;
		final ThornTale tale;
		private int tick;
		private float hunted;
		/** Whether the beast was down when it was over. */
		private boolean taken;
		/** Whether there was ever anything that a world left just then would have kept. */
		private boolean kept;
		/** The most there ever was on its back. */
		private int load;

		Hunt(final ServerLevel level, final int nth) {
			this(level, nth, 64);
		}

		/** The same with so much ground on every side of it: they do not stay where they began. */
		Hunt(final ServerLevel level, final int nth, final int wide) {
			this.level = level;
			this.middle = new BlockPos(-800 + 200 * nth, 200, -19000);
			MockHunter.force(level, this.middle, wide + 6, true);
			for (BlockPos each : BlockPos.betweenClosed(this.middle.offset(-wide, -1, -wide), this.middle.offset(wide, -1, wide))) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
			level.getEntitiesOfClass(Mob.class, new AABB(this.middle).inflate(90.0)).forEach(Mob::discard);
			this.prey = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.COMMAND);
			this.prey.snapTo(this.middle.getX() + 0.5, this.middle.getY(), this.middle.getZ() + 0.5, 0.0F, 0.0F);
			level.addFreshEntity(this.prey);
			this.hunter = MockHunter.in(level, GameType.SURVIVAL);
			this.puts(0.0, 7.0);
			this.crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
			this.crown.snapTo(this.middle.getX() + 0.5, this.middle.getY(), this.middle.getZ() - 40.0, 0.0F, 0.0F);
			this.crown.errand().after(this.prey, false);
			level.addFreshEntity(this.crown);
			this.tale = new ThornTale(this.crown, this.prey, this.hunter);
		}

		void puts(final double x, final double z) {
			this.hunter.teleportTo(this.level, this.middle.getX() + 0.5 + x, this.middle.getY(), this.middle.getZ() + 0.5 + z, Set.of(), 180.0F, 0.0F, true);
		}

		/** Nothing brings the hunter down: health given back each tick is no help against one blow that takes all of it, and beside somebody who is down it has other things to do. */
		Hunt lasts() {
			this.hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
			return this;
		}

		/** The hunter takes this much off the beast. */
		void cuts(final float much) {
			float had = this.prey.getHealth();
			this.prey.hurtServer(this.level, this.level.damageSources().playerAttack(this.hunter), much);
			this.hunted += had - this.prey.getHealth();
		}

		/** And this much off the thorncrown. */
		void cutsAtIt(final float much) {
			this.crown.hurtServer(this.level, this.level.damageSources().playerAttack(this.hunter), much);
		}

		void step() {
			this.tick++;
			this.tale.step(this.hunted);
			this.hunted = 0.0F;
		}

		void over(final String name) {
			this.taken = !this.prey.isAlive();
			Mistinn.LOGGER.info(this.tale.told(name));
			ThornHand.stakes(this.crown).forEach(ThornStake::discard);
			this.crown.discard();
			this.prey.discard();
			this.level.getServer().getPlayerList().remove(this.hunter);
		}
	}

	/** It lies and looks on while there is a good deal left of the beast, hurts nobody, and has it as soon as one series of its will do. What there was to be had for it goes with it. */
	@GameTest(maxTicks = 2400)
	public void itHasTheBeastAndThePay(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 0).lasts();
		helper.onEachTick(() -> {
			hunt.step();
			hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			// the last of it is left to whoever comes for that: a hunter may be the quicker of the two. Never less than the
			// twenty it is to have taken: now and then there were eighteen left, and it was blamed for taking no more
			if (hunt.tick > SETTLES && hunt.tick % 20 == 0 && hunt.prey.getHealth() > LEFT_FOR_IT + 12.0F) {
				hunt.cuts(12.0F);
			}
			hunt.load = Math.max(hunt.load, ThornHand.load(hunt.crown));
			hunt.kept |= !hunt.crown.isRemoved() && ThornHand.stays(hunt.crown);
			if (hunt.crown.isRemoved() || hunt.tick == 2300) {
				boolean held = !ThornSpoils.held(hunt.hunter).isEmpty();
				int hung = ThornHand.load(hunt.crown);
				boolean back = ThornChecks.returns(hunt.hunter);
				hunt.over("the whole of it");
				helper.assertTrue(hunt.taken && hunt.tale.took() > LEFT_FOR_IT, "it does not have the beast: " + hunt.tale.took() + " taken, " + (hunt.taken ? "dead" : "alive"));
				helper.assertTrue(held, "it does not have the pay");
				helper.assertTrue(hunt.load > 0, "it does not show what it has");
				helper.assertFalse(hunt.kept, "some of it would be saved");
				helper.assertTrue(back, "they do not have it back");
				helper.assertTrue(hung == 0, "what it carried is still there without it: " + hung);
				helper.assertTrue(hunt.crown.isRemoved(), "it does not go");
				helper.succeed();
			}
		});
	}

	/** Struck once it only moves over; struck again and again it turns round and answers, and then goes back to looking on. The beast is left alone all the while. */
	@GameTest(maxTicks = 1100)
	public void itAnswersTheThirdBlowAndNotTheFirst(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 1).lasts();
		boolean[] answered = new boolean[2];
		helper.onEachTick(() -> {
			hunt.step();
			hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			if (hunt.tick == 200 || hunt.tick == 240 || hunt.tick == 280) {
				answered[0] |= ThornHand.about(hunt.crown).equals("MINDS_THEM");
				Vec3 at = hunt.crown.position().subtract(Vec3.atBottomCenterOf(hunt.middle));
				hunt.puts(at.x, at.z + 6.0);
				hunt.cutsAtIt(5.0F);
			}
			answered[1] |= hunt.tick > 280 && ThornHand.about(hunt.crown).equals("MINDS_THEM");
			if (hunt.tick == 1000) {
				hunt.over("struck three times");
				helper.assertTrue(!answered[0], "it is put out by one blow");
				helper.assertTrue(answered[1], "it never answers");
				helper.assertTrue(!ThornHand.about(hunt.crown).equals("MINDS_THEM"), "it does not let them be again");
				helper.succeed();
			}
		});
	}

	/** A trap laid for the beast is trodden on before the beast comes near it. */
	@GameTest(maxTicks = 900)
	public void itTreadsOnWhatIsSetForTheBeast(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 2).lasts();
		BlockPos trap = hunt.middle.offset(12, 0, 3);
		helper.onEachTick(() -> {
			hunt.step();
			hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			if (hunt.tick == 90) {
				hunt.level.setBlock(trap, GearBlocks.SINKSTAKE.defaultBlockState(), 3);
				TrapHand.sets(hunt.hunter, Trap.SINKSTAKE, trap);
			}
			boolean gone = hunt.tick > 95 && !(hunt.level.getBlockState(trap).getBlock() instanceof TrapBlock);
			if (gone || hunt.tick == 800) {
				hunt.over("a trap");
				helper.assertTrue(gone, "the trap still lies there");
				helper.assertTrue(hunt.prey.getHealth() > hunt.prey.getMaxHealth() * 0.9F, "it was the beast that was in it");
				helper.succeed();
			}
		});
	}

	/** Once the hunters are all down it sets a thorn beside them, and has the beast before their eyes. */
	@GameTest(maxTicks = 2000)
	public void itBuriesThemBesideTheirOwnBeast(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 3, 112);
		double[] nearest = {99.0};
		helper.onEachTick(() -> {
			hunt.step();
			if (hunt.tick < 120) {
				hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			} else if (hunt.tick == 120) {
				hunt.hunter.kill(hunt.level);
				// half gone already, so that a few strokes gone wide still leave it time enough
				hunt.prey.setHealth(hunt.prey.getMaxHealth() * 0.5F);
			}
			ThornHand.stakes(hunt.crown).forEach(each -> nearest[0] = Math.min(nearest[0], each.distanceTo(hunt.hunter)));
			if (hunt.crown.isRemoved() || hunt.tick == 1900) {
				hunt.over("all of them down");
				helper.assertTrue(nearest[0] < 7.0, "nothing is set beside them: " + nearest[0]);
				helper.assertTrue(hunt.taken, "it leaves the beast");
				helper.succeed();
			}
		});
	}

	/**
	 * With a beast to finish and nobody in its way it gets on with it: a blow gone wide is not struck again and again from
	 * where it stands. The beast stands still, out to the side of it, a little farther round in each of them.
	 */
	@GameTest(maxTicks = 1700)
	public void itDoesNotGoOnMissing(final GameTestHelper helper) {
		List<Hunt> hunts = new ArrayList<>();
		List<Blows> blows = new ArrayList<>();
		for (int i = 0; i < BESIDES; i++) {
			hunts.add(new Hunt(helper.getLevel(), 8 + i, 48));
			blows.add(new Blows());
		}
		boolean[] set = new boolean[BESIDES];
		helper.onEachTick(() -> {
			for (int i = 0; i < BESIDES; i++) {
				Hunt hunt = hunts.get(i);
				hunt.step();
				if (hunt.tick < 120) {
					hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
				} else if (hunt.tick == 120) {
					hunt.hunter.kill(hunt.level);
				}
				if (!set[i] && ThornHand.about(hunt.crown).equals("REAPS")) {
					set[i] = true;
					double round = Math.toRadians(hunt.crown.getYRot() + 40.0 + i * 280.0 / (BESIDES - 1));
					hunt.prey.setNoAi(true);
					hunt.prey.snapTo(hunt.crown.getX() - Math.sin(round) * 14.0, hunt.middle.getY(), hunt.crown.getZ() + Math.cos(round) * 14.0, 0.0F, 0.0F);
				}
				blows.get(i).look(hunt);
			}
			if (hunts.getFirst().tick == 1600) {
				String most = blows.stream().map(each -> String.valueOf(each.most)).toList().toString();
				Mistinn.LOGGER.info("[thorn tale] the same blow gone wide, one after another: {}, left of each {}", most, hunts.stream().map(hunt -> Math.round(hunt.prey.getHealth())).toList());
				hunts.forEach(hunt -> hunt.over("one of them"));
				helper.assertTrue(blows.stream().allMatch(each -> each.most <= 3), "it goes on striking at nothing: " + most);
				helper.succeed();
			}
		});
	}

	/** How often it has struck the same blow from the same place, from whichever side, with nothing off the beast in between. */
	private static final class Blows {
		private @Nullable ThornMove last;
		private ThornMove was = ThornMove.NONE;
		private float since;
		private float had;
		private Vec3 stood = Vec3.ZERO;
		private int same;
		private int most;
		private @Nullable ThornMove what;

		void look(final Hunt hunt) {
			if (hunt.crown.isRemoved() || !hunt.prey.isAlive() || !ThornHand.about(hunt.crown).equals("REAPS")) {
				this.last = null;
				return;
			}
			ThornMove now = hunt.crown.doing();
			boolean begun = now.strikes() && (now != this.was || hunt.crown.moment() < this.since);
			this.was = now;
			this.since = hunt.crown.moment();
			if (!begun) {
				return;
			}
			// both of a kind count as one: what goes wide from the one side goes wide from the other
			boolean again = this.last != null && now.side(true) == this.last.side(true) && hunt.prey.getHealth() >= this.had && hunt.crown.position().closerThan(this.stood, 2.0);
			this.same = again ? this.same + 1 : 0;
			if (this.same > this.most) {
				this.most = this.same;
				this.what = now;
			}
			this.last = now;
			this.stood = hunt.crown.position();
			this.had = hunt.prey.getHealth();
		}
	}

	/** Hurt in earnest it is seen to leave, with a good deal of itself left; that is not what it is. */
	@GameTest(maxTicks = 900)
	public void itLetsOnThatItIsLeaving(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 4);
		helper.onEachTick(() -> {
			hunt.step();
			hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			if (hunt.tick > 150 && hunt.tick % 12 == 0 && !hunt.crown.isRemoved()) {
				hunt.cutsAtIt(20.0F);
			}
			if (hunt.crown.isRemoved() || hunt.tick == 800) {
				hunt.over("let on");
				helper.assertTrue(hunt.crown.isRemoved(), "it is still there");
				helper.assertTrue(hunt.crown.errand().shams(), "it means it");
				helper.assertTrue(!hunt.crown.repulsed(), "it was driven off");
				helper.assertTrue(hunt.crown.getHealth() > hunt.crown.getMaxHealth() * 0.7F, "it had to: " + hunt.crown.getHealth());
				helper.succeed();
			}
		});
	}

	/** What is played because of it does not go with a hunter into another world, and is there again when they are back. */
	@GameTest(maxTicks = 300)
	public void itIsNotHeardInAnotherWorld(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 6);
		boolean[] heard = new boolean[3];
		helper.onEachTick(() -> {
			hunt.step();
			if (hunt.tick == 40) {
				heard[0] = hunt.hunter.hasAttached(ThornPursuit.PURSUIT);
				ServerLevel other = hunt.level.getServer().getLevel(Level.NETHER);
				hunt.hunter.teleportTo(other, 0.5, 100.0, 0.5, Set.of(), 0.0F, 0.0F, true);
			}
			if (hunt.tick == 60) {
				heard[1] = hunt.hunter.level() == hunt.level || hunt.hunter.hasAttached(ThornPursuit.PURSUIT);
				hunt.puts(0.0, 7.0);
			}
			if (hunt.tick == 90) {
				heard[2] = hunt.hunter.hasAttached(ThornPursuit.PURSUIT);
				hunt.over("another world");
				helper.assertTrue(heard[0], "it is not heard at all");
				helper.assertFalse(heard[1], "it goes with them");
				helper.assertTrue(heard[2], "it is not heard again");
				helper.succeed();
			}
		});
	}

	/** One that was sent for waits with its head down inside a ring of its own thorns, and gets up for whoever comes. */
	@GameTest(maxTicks = 900)
	public void itGetsUpForWhoeverSentForIt(final GameTestHelper helper) {
		Hunt hunt = new Hunt(helper.getLevel(), 5);
		hunt.prey.discard();
		hunt.crown.errand().mourns();
		hunt.crown.commission(List.of(hunt.hunter));
		boolean[] seen = new boolean[3];
		helper.onEachTick(() -> {
			hunt.step();
			hunt.hunter.setHealth(hunt.hunter.getMaxHealth());
			seen[0] |= hunt.tick < 200 && hunt.crown.doing().name().equals("MOURN") && ThornHand.stakes(hunt.crown).size() >= 7;
			seen[1] |= hunt.tick < 200 && hunt.crown.doing().name().equals("RISE_UP");
			seen[2] |= hunt.tick >= 200 && hunt.crown.doing().name().equals("ROAR");
			if (hunt.tick == 200) {
				Vec3 at = hunt.crown.position().subtract(Vec3.atBottomCenterOf(hunt.middle));
				hunt.puts(at.x, at.z + 20.0);
			}
			if (hunt.tick == 700) {
				hunt.over("sent for");
				helper.assertTrue(seen[0], "it does not wait among its thorns");
				helper.assertTrue(!seen[1], "it gets up for nobody");
				helper.assertTrue(seen[2], "it does not get up");
				helper.succeed();
			}
		});
	}
}
