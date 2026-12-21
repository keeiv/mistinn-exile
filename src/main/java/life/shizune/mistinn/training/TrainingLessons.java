package life.shizune.mistinn.training;

import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.keeper.LampStandBlock;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skill.Stat;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.story.RadioBlock;
import life.shizune.mistinn.story.StoryStep;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import static life.shizune.mistinn.training.TrainingKit.equipment;
import static life.shizune.mistinn.training.TrainingKit.has;
import static life.shizune.mistinn.training.TrainingKit.infirmary;
import static life.shizune.mistinn.training.TrainingKit.supply;
import static life.shizune.mistinn.training.TrainingTargets.dummies;
import static life.shizune.mistinn.training.TrainingTargets.practice;
import static life.shizune.mistinn.training.TrainingTargets.sparring;
import static life.shizune.mistinn.training.TrainingTargets.struck;
import static life.shizune.mistinn.training.TrainingTargets.tagged;
import static life.shizune.mistinn.training.TrainingTargets.target;
import static life.shizune.mistinn.training.TrainingPod.move;

/** What each lesson of the training asks of the hunter while they stand at it, kept apart from {@link TrainingService} only for length. */
final class TrainingLessons {
	private TrainingLessons() {
	}

	static void run(final ServerPlayer player, final ServerLevel level, final TrainingLesson lesson) {
		switch (lesson) {
			case ARRIVAL -> {
				if (TrainingService.near(player, lesson.target, 2.5)) {
					TrainingService.announce(player, TrainingLesson.QUARTERMASTER);
				}
			}
			case QUARTERMASTER -> {
				// completed by hearing the quartermaster out
			}
			case GEAR, PACK -> equipment(player, level, lesson);
			case HEAVY -> {
				supply(player, MistinnItems.ANCHOR_BLADE, 1);
				dummies(level, lesson.target, "training.mistinn.dummy");
				if (struck(level, lesson.target) >= TrainingService.DUMMIES.length) {
					TrainingService.announce(player, TrainingLesson.SPRINT);
				}
			}
			case SLIDE -> {
				// the slide is lent for the lesson and taken back at the drop
				if (!SkillService.get(player).has(SkillTree.ROOT)) {
					SkillService.set(player, SkillService.get(player).with(SkillTree.ROOT));
				}
				if (SlideService.sliding(player)) {
					TrainingService.announce(player, TrainingLesson.STRIKE);
				}
			}
			case WINDUP -> {
				sparring(level, lesson.target);
				// learned when the husk lets its blow go while the hunter is mid-roll, in reach or not
				for (Mob husk : tagged(level, lesson.target, TrainingService.SPARRING)) {
					boolean now = life.shizune.mistinn.enemy.WindupService.winding(husk);
					Boolean was = TrainingService.WINDING.put(husk.getId(), now);
					if (Boolean.TRUE.equals(was) && !now && RollService.dodging(player)) {
						TrainingService.announce(player, TrainingLesson.SNEAK);
						break;
					}
				}
			}
			case SNEAK -> listen(player, level);
			case BELT, TOW, SILK, SNARE -> {
				supply(player, MistinnItems.SKYTOW_CASE, 1);
				if (lesson == TrainingLesson.BELT && GridService.get(player).belt().is(MistinnItems.SKYTOW_CASE)) {
					TrainingService.announce(player, TrainingLesson.TOW);
				} else if (lesson == TrainingLesson.SILK) {
					supply(player, MistinnItems.ANCHOR_BLADE, 1);
					dummies(level, lesson.target, "training.mistinn.silk_dummy");
				}
			}
			case SKILLS -> {
				supply(player, MistinnItems.HUNTER_GUIDE, 1);
				if (SkillService.get(player).minorCount() > 0) {
					TrainingService.announce(player, TrainingLesson.BELL);
				} else if (SaltService.get(player) < SkillService.price(player, Stat.STRENGTH.id + "_1")) {
					SaltService.set(player, Math.max(TrainingService.PRACTICE_SKILL_SALT, SaltService.get(player)));
				}
			}
			case SPRINT -> {
				if (player.isSprinting()) {
					TrainingService.announce(player, TrainingLesson.ROLL);
				}
			}
			case ROLL -> {
				if (RollService.dodging(player)) {
					TrainingService.announce(player, TrainingLesson.SLIDE);
				}
			}
			case STRIKE -> {
				supply(player, MistinnItems.ANCHOR_BLADE, 1);
				target(level, lesson.target, TrainingService.STRIKE_TARGET, false);
			}
			case SALT -> {
				if (SaltService.get(player) >= TrainingService.PRACTICE_SALT) {
					TrainingService.announce(player, TrainingLesson.WINDUP);
				} else {
					supply(player, MistinnItems.SALT, 1);
				}
			}
			case TOURNIQUET, SPLINT, PAINKILLER, SURGERY, INJECTOR, REPAIR -> infirmary(player, lesson);
			case CRAFT -> {
				if (has(player, MistinnItems.ORE_BELL, 1)) {
					TrainingService.announce(player, TrainingLesson.SNARE);
				} else if (player.containerMenu == player.inventoryMenu) {
					supply(player, Items.RAW_GOLD, 5);
					supply(player, Items.IRON_CHAIN, 1);
				}
			}
			case BELL -> {
				GlobalPos bell = player.getAttached(MistinnAttachments.BELL);
				if (bell != null && bell.pos().equals(lesson.target)) {
					TrainingService.announce(player, TrainingLesson.FALL);
				}
			}
			case FALL -> {
				if (TrainingService.near(player, lesson.target, 0.8)) {
					SaltService.set(player, Math.max(TrainingService.PRACTICE_SALT, SaltService.get(player)));
					player.kill(level);
				}
			}
			case RECOVER -> {
				if (!player.hasAttached(MistinnAttachments.DEATH_MARK)) {
					TrainingService.announce(player, TrainingLesson.RADIO);
				}
			}
			case RADIO -> {
				net.minecraft.world.level.block.state.BlockState radio = level.getBlockState(lesson.target);
				if (radio.is(MistinnBlocks.RADIO) && radio.getValue(RadioBlock.LIT)) {
					TrainingService.announce(player, TrainingLesson.LAMPS);
				} else {
					supply(player, Items.REDSTONE, StoryStep.RADIO_PARTS);
				}
			}
			case LAMPS -> {
				if (allLampsLit(level)) {
					TrainingService.announce(player, TrainingLesson.KEEPER);
				}
			}
			case KEEPER -> {
				supply(player, MistinnItems.ANCHOR_BLADE, 1);
				target(level, lesson.target, TrainingService.KEEPER_TARGET, true);
			}
			case REPORT -> supply(player, MistinnItems.RUST_GOD_SALT, 1);
			case BOARD, DEPLOY -> {
			}
		}
	}

	private static boolean allLampsLit(final ServerLevel level) {
		for (BlockPos pos : TrainingLesson.LAMP_POSITIONS) {
			net.minecraft.world.level.block.state.BlockState lamp = level.getBlockState(pos);
			if (!lamp.is(MistinnBlocks.LAMP_STAND) || !lamp.getValue(LampStandBlock.LIT)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * The listening pen: a husk in each cage that cannot see, only hear. If one hears the hunter, the
	 * hunter goes back to the pen's door and they all forget.
	 */
	private static void listen(final ServerPlayer player, final ServerLevel level) {
		java.util.List<Mob> caged = tagged(level, TrainingLesson.SNEAK.target, TrainingService.CAGED);
		if (caged.isEmpty()) {
			for (BlockPos cage : TrainingService.CAGES) {
				practice(level, cage.getX() + 0.5, cage.getY(), cage.getZ() + 0.5, TrainingService.CAGED, "training.mistinn.caged", true);
			}
			return;
		}
		boolean heard = false;
		for (Mob mob : caged) {
			// blind: no hunting by sight, only the noise service's investigating
			((life.shizune.mistinn.mixin.MobTargetsAccessor) mob).mistinn$targetSelector().removeAllGoals(goal -> true);
			mob.setTarget(null);
			heard |= life.shizune.mistinn.enemy.NoiseService.heard(mob) != null;
		}
		if (heard) {
			for (Mob mob : caged) {
				life.shizune.mistinn.enemy.NoiseService.forget(mob);
				mob.getNavigation().stop();
			}
			move(player, level, TrainingGround.SNEAK_START);
			player.sendSystemMessage(Component.translatable("training.mistinn.sneak.heard"), true);
			level.playSound(null, TrainingGround.SNEAK_START, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 0.8F, 0.6F);
		}
	}
}
