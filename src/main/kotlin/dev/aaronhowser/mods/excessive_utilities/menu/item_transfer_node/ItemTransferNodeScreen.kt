package dev.aaronhowser.mods.excessive_utilities.menu.item_transfer_node

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class ItemTransferNodeScreen(
	menu: ItemTransferNodeMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<ItemTransferNodeMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND
	override val titleLabelSprite: ResourceLocation = RED_LABEL
	override val maxTitleWidth: Int = 144

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)

		guiGraphics.drawString(font, Component.literal("Ping:"), 8, 25, LABEL_TEXT_COLOR, false)
		val coords = "${menu.getPingX()}, ${menu.getPingY()}, ${menu.getPingZ()}"
		guiGraphics.drawString(font, Component.literal(coords), 8, 35, LABEL_TEXT_COLOR, false)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/item_transfer_node.png"), 176, 173)
	}

}