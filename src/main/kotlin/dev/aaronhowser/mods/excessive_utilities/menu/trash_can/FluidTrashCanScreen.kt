package dev.aaronhowser.mods.excessive_utilities.menu.trash_can

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class FluidTrashCanScreen(
	menu: FluidTrashCanMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<FluidTrashCanMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND
	override val titleLabelSprite: ResourceLocation = BLUE_LABEL

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/single_slot.png"), 176, 166)
	}

}
