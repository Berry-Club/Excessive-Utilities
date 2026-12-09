package dev.aaronhowser.mods.excessive_utilities.menu.trash_can

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class TrashCanScreen(
	menu: TrashCanMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<TrashCanMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = if (menu.isChest) CHEST_BACKGROUND else CAN_BACKGROUND
	override val titleLabelSprite: ResourceLocation = RED_LABEL
	override val maxTitleWidth: Int = 144

	companion object {
		val CAN_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/trash_can.png"), 176, 166)
		val CHEST_BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/trash_chest.png"), 176, 190)
	}

}
