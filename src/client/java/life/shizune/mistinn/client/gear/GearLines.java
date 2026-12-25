package life.shizune.mistinn.client.gear;

import net.minecraft.client.model.geom.builders.CubeListBuilder;

/**
 * The worn shapes of the light and heavy lines' backpacks and the heavy chest rigs, written by the
 * gear lines' catalogue (box by box, each on its own sheet in the vanilla box layout); index 0 is the
 * first piece after the standard issue in {@code Gear.BACKPACKS} or {@code Gear.RIGS}.
 */
final class GearLines {
	private GearLines() {
	}

	/** The new backpacks' shapes: the light line N to VI, then the heavy line. */
	static CubeListBuilder backpack(final int index) {
		return switch (index) {
			// 拾荒腰包 (backpack_light_n)
			case 0 -> CubeListBuilder.create()
				// pouch
				.texOffs(0, 0).addBox(-2.5F, 8.0F, 2.5F, 5, 3, 2)
				// cup
				.texOffs(14, 0).addBox(2.5F, 7.5F, 2.5F, 2, 2, 2);
			// 漁夫斜背包 (backpack_light_1)
			case 1 -> CubeListBuilder.create()
				// bag
				.texOffs(0, 0).addBox(-2.0F, 4.0F, 2.5F, 5, 5, 2)
				// flap
				.texOffs(14, 0).addBox(-2.0F, 3.0F, 2.5F, 5, 1, 3)
				// float
				.texOffs(30, 0).addBox(3.0F, 3.5F, 3.0F, 2, 2, 1);
			// 斥潮快取包 (backpack_light_2)
			case 2 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-3.0F, 2.0F, 2.5F, 6, 7, 2)
				// top_left
				.texOffs(24, 0).addBox(-3.0F, 1.0F, 2.5F, 3, 1, 2)
				// top_right
				.texOffs(34, 0).addBox(0.0F, 1.0F, 2.5F, 3, 1, 2)
				// bottle
				.texOffs(16, 0).addBox(3.0F, 4.5F, 2.5F, 2, 4, 2);
			// 錨衛突擊包 (backpack_light_3)
			case 3 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-3.5F, 1.5F, 2.5F, 7, 8, 3)
				// front
				.texOffs(20, 0).addBox(-2.5F, 4.5F, 5.5F, 5, 4, 1)
				// handle
				.texOffs(32, 0).addBox(-1.0F, 0.5F, 3.0F, 2, 1, 2);
			// 霧隱輕裝包 (backpack_light_4)
			case 4 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-3.5F, 1.0F, 2.5F, 7, 9, 2)
				// top_left
				.texOffs(18, 0).addBox(-3.5F, 0.0F, 2.5F, 2, 1, 2)
				// top_middle
				.texOffs(26, 0).addBox(-1.0F, 0.0F, 2.5F, 2, 1, 2)
				// top_right
				.texOffs(34, 0).addBox(1.5F, 0.0F, 2.5F, 2, 1, 2);
			// 鐘聲傳令包 (backpack_light_5)
			case 5 -> CubeListBuilder.create()
				// satchel
				.texOffs(8, 0).addBox(-4.0F, 3.0F, 2.5F, 8, 7, 3)
				// tube
				.texOffs(0, 0).addBox(3.5F, -1.0F, 3.0F, 2, 9, 2)
				// bell
				.texOffs(30, 0).addBox(-1.0F, 10.0F, 5.5F, 2, 2, 1);
			// 鏽羽骸囊 (backpack_light_6)
			case 6 -> CubeListBuilder.create()
				// pouch
				.texOffs(0, 0).addBox(-3.5F, 2.0F, 2.5F, 7, 8, 2)
				// feather_left
				.texOffs(22, 0).addBox(-4.5F, -3.0F, 3.0F, 1, 8, 1)
				// feather_middle
				.texOffs(18, 0).addBox(-0.5F, -4.0F, 3.0F, 1, 9, 1)
				// feather_right
				.texOffs(26, 0).addBox(3.5F, -3.0F, 3.0F, 1, 8, 1);
			// 廢鐵貨架 (backpack_heavy_n)
			case 7 -> CubeListBuilder.create()
				// frame
				.texOffs(0, 0).addBox(-4.0F, -1.0F, 2.5F, 8, 13, 1)
				// load
				.texOffs(18, 0).addBox(-3.5F, 0.0F, 3.5F, 7, 9, 4)
				// pipe
				.texOffs(40, 0).addBox(3.5F, -3.0F, 4.0F, 1, 6, 1);
			// 裝卸工大麻袋 (backpack_heavy_1)
			case 8 -> CubeListBuilder.create()
				// sack
				.texOffs(0, 0).addBox(-4.5F, -1.0F, 2.5F, 9, 12, 5)
				// tie
				.texOffs(32, 0).addBox(-1.5F, -2.0F, 4.0F, 3, 1, 2)
				// hook
				.texOffs(28, 0).addBox(4.5F, 2.0F, 4.5F, 1, 3, 1);
			// 堤防補給包 (backpack_heavy_2)
			case 9 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-4.5F, -0.5F, 2.5F, 9, 11, 4)
				// bedroll
				.texOffs(34, 0).addBox(-4.0F, -2.5F, 3.0F, 8, 2, 3)
				// can
				.texOffs(26, 0).addBox(4.5F, 3.0F, 3.0F, 2, 5, 2);
			// 錨衛攻城包 (backpack_heavy_3)
			case 10 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-4.5F, -1.0F, 2.5F, 9, 12, 5)
				// side_left
				.texOffs(28, 0).addBox(-6.5F, 3.0F, 3.5F, 2, 5, 3)
				// side_right
				.texOffs(38, 0).addBox(4.5F, 3.0F, 3.5F, 2, 5, 3)
				// lid
				.texOffs(0, 17).addBox(-4.0F, -2.0F, 3.0F, 8, 1, 4);
			// 霧牆遠征包 (backpack_heavy_4)
			case 11 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-5.0F, -2.0F, 2.5F, 10, 13, 5)
				// bedroll
				.texOffs(30, 0).addBox(-4.5F, -4.0F, 3.0F, 9, 2, 3)
				// lamp
				.texOffs(54, 0).addBox(-1.0F, 4.0F, 7.5F, 2, 3, 1);
			// 鐘樓負重架 (backpack_heavy_5)
			case 12 -> CubeListBuilder.create()
				// rail_left
				.texOffs(0, 0).addBox(-5.0F, -4.0F, 2.5F, 1, 17, 1)
				// rail_right
				.texOffs(4, 0).addBox(4.0F, -4.0F, 2.5F, 1, 17, 1)
				// bar
				.texOffs(0, 18).addBox(-5.0F, -5.0F, 2.5F, 10, 1, 1)
				// load
				.texOffs(8, 0).addBox(-4.0F, -2.0F, 3.5F, 8, 11, 5)
				// bell
				.texOffs(34, 0).addBox(-1.5F, 9.5F, 8.5F, 3, 3, 2);
			// 鏽棺 (backpack_heavy_6)
			case 13 -> CubeListBuilder.create()
				// coffin
				.texOffs(0, 0).addBox(-4.5F, -4.0F, 2.5F, 9, 17, 4)
				// lid
				.texOffs(26, 0).addBox(-4.0F, -3.5F, 6.5F, 8, 16, 1)
				// chain
				.texOffs(44, 0).addBox(4.5F, 2.0F, 3.0F, 1, 6, 1);
			// 予願背包 (mellow_wish_backpack)
			case 14 -> CubeListBuilder.create()
				// main
				.texOffs(0, 0).addBox(-4.5F, -0.5F, 2.5F, 9, 12, 4)
				// lid
				.texOffs(26, 0).addBox(-5.0F, -1.0F, 2.25F, 10, 2, 5)
				// pocket
				.texOffs(26, 7).addBox(-3.5F, 5.0F, 6.25F, 7, 5, 1)
				// tube_r
				.texOffs(42, 7).addBox(-6.25F, 0.5F, 3.5F, 2, 9, 2)
				// player_l
				.texOffs(50, 7).addBox(4.25F, 4.0F, 3.25F, 1, 3, 3)
				// pouch_l
				.texOffs(0, 16).addBox(4.0F, 8.0F, 3.25F, 2, 3, 3)
				// roll
				.texOffs(10, 16).addBox(-4.0F, 11.25F, 3.25F, 8, 2, 2)
				// strap_r
				.texOffs(26, 13).addBox(-2.75F, 0.75F, 6.6F, 1, 5, 1)
				// strap_l
				.texOffs(30, 13).addBox(1.75F, 0.75F, 6.6F, 1, 5, 1)
				// tag
				.texOffs(34, 13).addBox(-4.0F, 1.75F, 6.1F, 1, 3, 1);
			default -> CubeListBuilder.create();
		};
	}
}
