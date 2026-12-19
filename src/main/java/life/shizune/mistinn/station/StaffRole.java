package life.shizune.mistinn.station;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** Who a member of Rust Anchor's staff is: the skin they wear and the lines they speak. */
public enum StaffRole {
	ROOMMATE("roommate", "hunter_3411", false),
	QUARTERMASTER("quartermaster", "quartermaster", false),
	COOK("cook", "cook", false),
	SMITH("smith", "smith", false),
	INSTRUCTOR("instructor", "instructor", false),
	SCOUT("scout", "scout", true),
	DOCTOR("doctor", "doctor", true),
	ARCHIVIST("archivist", "archivist", true),
	BELL_KEEPER("bell_keeper", "bell_keeper", true),
	RADIO_OPERATOR("radio_operator", "radio_operator", true),
	CRANE_OPERATOR("crane_operator", "crane_operator", false),
	DOCK_WORKER_1("dock_worker_1", "dock_worker_1", false),
	DOCK_WORKER_2("dock_worker_2", "dock_worker_2", false),
	DOCK_WORKER_3("dock_worker_3", "dock_worker_3", false),
	DOCK_WORKER_4("dock_worker_4", "dock_worker_4", false),
	// the people of the Mist Inn and of Udasru, met in the epic
	INNKEEPER("innkeeper", "udasru/innkeeper", false),
	XIAOLING("xiaoling", "udasru/xiaoling_3409", true),
	ACHAO("achao", "udasru/achao_3401", false),
	ASHA("asha", "udasru/asha_3388", false),
	INN_GRANNY("inn_granny", "staff/bell_keeper", true),
	INN_3411("inn_3411", "staff/hunter_3411", false),
	TOWER_KEEPER("tower_keeper", "udasru/tower_keeper", false),
	CHRONICLER("chronicler", "udasru/chronicler", false),
	REGENT("regent", "udasru/regent", true),
	CAPITAL_GUARD("capital_guard", "udasru/capital_guard", false),
	TOWNSMAN("townsman", "udasru/townsman", false),
	TOWNSWOMAN("townswoman", "udasru/townswoman", true),
	SALT_WORKER("salt_worker", "udasru/salt_worker", false),
	WOODSMAN("woodsman", "udasru/woodsman", false),
	FROST_GUARD("frost_guard", "udasru/frost_guard", false),
	FORGE_SMITH("forge_smith", "udasru/forge_smith", false),
	// the people of 神火村, met between head-on fights
	GODFIRE_HEAD("godfire_head", "godfire/drummer", false),
	GODFIRE_QUEST("godfire_quest", "godfire/quest_maiden", true),
	GODFIRE_HALL("godfire_hall", "godfire/board_keeper", true),
	GODFIRE_SMITH("godfire_smith", "godfire/old_smith", false),
	GODFIRE_ARMOURER("godfire_armourer", "godfire/village_smith", false),
	GODFIRE_TEA("godfire_tea", "godfire/tea_girl", true),
	GODFIRE_MERCHANT("godfire_merchant", "godfire/merchant", false),
	GODFIRE_PORTER("godfire_porter", "godfire/porter", true),
	GODFIRE_GUIDE("godfire_guide", "godfire/guide", false),
	GODFIRE_WARDEN("godfire_warden", "godfire/fire_warden", false),
	GODFIRE_BELLOWS_MAN("godfire_bellows_man", "godfire/bellows_man", false),
	GODFIRE_BELLOWS_WOMAN("godfire_bellows_woman", "godfire/bellows_woman", true),
	GODFIRE_CHARCOAL("godfire_charcoal", "godfire/charcoal_burner", false),
	GODFIRE_WATCHMAN("godfire_watchman", "godfire/watchman", false),
	GODFIRE_APPRENTICE("godfire_apprentice", "godfire/apprentice", true),
	GODFIRE_ANGLER("godfire_angler", "godfire/tea_keeper", false),
	GODFIRE_FISHERWOMAN("godfire_fisherwoman", "godfire/fisherwoman", false),
	GODFIRE_WEAVER("godfire_weaver", "godfire/weaver", true),
	GODFIRE_LAMPLIGHTER("godfire_lamplighter", "godfire/lamplighter", true),
	GODFIRE_TRAINEE("godfire_trainee", "godfire/young_hunter", false),
	// the village's crowd: eight faces, one name and one set of lines between them
	GODFIRE_FOLK_1("godfire_folk_1", "godfire/folk_1", false),
	GODFIRE_FOLK_2("godfire_folk_2", "godfire/folk_2", true),
	GODFIRE_FOLK_3("godfire_folk_3", "godfire/folk_3", false),
	GODFIRE_FOLK_4("godfire_folk_4", "godfire/folk_4", true),
	GODFIRE_FOLK_5("godfire_folk_5", "godfire/folk_5", false),
	GODFIRE_FOLK_6("godfire_folk_6", "godfire/folk_6", true),
	GODFIRE_FOLK_7("godfire_folk_7", "godfire/folk_7", false),
	GODFIRE_FOLK_8("godfire_folk_8", "godfire/folk_8", true);

	public static final StreamCodec<ByteBuf, StaffRole> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(StaffRole::byIndex, StaffRole::ordinal);

	public final String id;
	public final boolean slim;
	private final Identifier texture;

	StaffRole(final String id, final String skin, final boolean slim) {
		this.id = id;
		this.slim = slim;
		this.texture = Mistinn.id("textures/entity/" + (skin.contains("/") ? skin : "staff/" + skin) + ".png");
	}

	/** The 64 by 64 player skin this member wears. */
	public Identifier texture() {
		return this.texture;
	}

	/** Whether this is one of the village's crowd, who share one name and one set of lines. */
	public boolean crowd() {
		return this.id.startsWith("godfire_folk_");
	}

	/** The translation prefix of this member's name and lines. */
	public String key() {
		return "staff.mistinn." + (this.crowd() ? "godfire_folk" : this.id);
	}

	public static StaffRole byIndex(final int index) {
		StaffRole[] roles = values();
		return index >= 0 && index < roles.length ? roles[index] : DOCK_WORKER_1;
	}

	public static StaffRole byId(final String id) {
		for (StaffRole role : values()) {
			if (role.id.equals(id)) {
				return role;
			}
		}
		return DOCK_WORKER_1;
	}
}
