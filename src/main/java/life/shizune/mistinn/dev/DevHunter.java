package life.shizune.mistinn.dev;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.medical.StarterKit;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.Trials;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;

/** The hunter's own state, set as wanted: body and wounds, salt, kit, skills, achievements, and how hard the world is. */
final class DevHunter {
	private DevHunter() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.HUNTER, DevHunter::hunter);
		DevCatalog.page(DevCatalog.SKILLS, DevHunter::skills);
		DevCatalog.page(DevCatalog.DEEDS, DevHunter::deeds);
	}

	/** The body, the packs and the stamina are a survivor's: whoever tries one of them out in creative is put down among the living first. */
	private static DevCatalog.Action mortal(final DevCatalog.Action action) {
		return (player, count) -> {
			if (!BodyService.applies(player)) {
				player.setGameMode(GameType.SURVIVAL);
				player.sendSystemMessage(DevCatalog.said("mortal"));
			}
			return action.run(player, count);
		};
	}

	private static void hunter(final MinecraftServer server, final DevCatalog.Page page) {
		page.turn("survival", player -> !player.isCreative() && !player.isSpectator(), (player, count) -> {
			player.setGameMode(BodyService.applies(player) ? GameType.CREATIVE : GameType.SURVIVAL);
			return null;
		});
		page.add("heal", (player, count) -> {
			for (BodyPart part : BodyPart.values()) {
				WoundService.treat(player, part);
			}
			player.removeAttached(LostLimbs.LOST);
			WoundService.clearAll(player);
			BodyService.restoreAll(player);
			StaminaService.restore(player, StaminaService.max(player));
			player.getFoodData().eat(20, 1.0F);
			player.removeAllEffects();
			player.clearFire();
			return null;
		});
		page.add("starter_kit", mortal((player, count) -> {
			StarterKit.kit().forEach(stack -> DevContent.give(player, stack.copy()));
			return null;
		}));
		page.add("duel_kit", mortal((player, count) -> {
			DuelKit.equip(player);
			return null;
		}));
		page.add("empty", (player, count) -> {
			player.getInventory().clearContent();
			GridService.set(player, GridInventory.EMPTY);
			return null;
		});
		page.add("salt", (player, count) -> {
			SaltService.add(player, 1000 * count);
			return null;
		});
		page.add("salt_none", (player, count) -> {
			SaltService.set(player, 0);
			return null;
		});
		page.add("winded", mortal((player, count) -> {
			StaminaService.spend(player, StaminaService.get(player));
			return null;
		}));
		for (BodyPart part : BodyPart.values()) {
			page.add("break_" + part.id, Component.translatable("dev.mistinn.break", WoundService.partName(part)), mortal((player, count) -> {
				BodyService.set(player, BodyService.get(player).with(part, 0.0F));
				return null;
			}));
			page.add("wound_" + part.id, Component.translatable("dev.mistinn.wound", WoundService.partName(part)), mortal((player, count) -> {
				WoundService.inflict(player, part, true, true);
				return null;
			}));
			if (part != BodyPart.HEAD && part != BodyPart.TORSO) {
				page.add("lose_" + part.id, Component.translatable("dev.mistinn.lose", WoundService.partName(part)), mortal((player, count) -> {
					LostLimbs.lose(player, part);
					return null;
				}));
			}
		}
		for (Hardship hardship : Hardship.values()) {
			page.turn("hardship_" + hardship.id, Component.translatable("dev.mistinn.hardship", Component.translatable("hardship.mistinn." + hardship.id)),
				player -> Hardship.of(server) == hardship, (player, count) -> {
					Hardship.change(server, hardship);
					return null;
				});
		}
	}

	private static void skills(final MinecraftServer server, final DevCatalog.Page page) {
		page.add("skills_all", (player, count) -> {
			SkillService.set(player, new Skills(SkillTree.NODES.stream().map(SkillTree.Node::id).collect(Collectors.toSet())));
			return null;
		});
		page.add("skills_none", (player, count) -> {
			SkillService.set(player, Skills.EMPTY);
			return null;
		});
		for (SkillTree.Node node : SkillTree.NODES) {
			page.turn("skill_" + node.id(), Component.translatableWithFallback("skill.mistinn." + node.id(), node.id()), player -> SkillService.get(player).has(node.id()),
				(player, count) -> {
					Set<String> learnt = new HashSet<>(SkillService.get(player).unlocked());
					if (!learnt.remove(node.id())) {
						learnt.add(node.id());
					}
					SkillService.set(player, new Skills(learnt));
					return null;
				});
		}
	}

	private static void deeds(final MinecraftServer server, final DevCatalog.Page page) {
		page.add("deeds_none", (player, count) -> {
			AchievementService.clear(player);
			return null;
		});
		for (Achievement deed : Achievement.values()) {
			page.turn("deed_" + deed.id, Component.translatable(deed.key()), player -> AchievementService.has(player, deed), (player, count) -> {
				AchievementService.grant(player, deed);
				return null;
			});
		}
		for (Trial trial : Trial.values()) {
			page.turn(trial.advancement(), Component.translatable(trial.key()), player -> Trials.has(player, trial), (player, count) -> {
				Trials.give(player, trial, true);
				return null;
			});
		}
	}
}
