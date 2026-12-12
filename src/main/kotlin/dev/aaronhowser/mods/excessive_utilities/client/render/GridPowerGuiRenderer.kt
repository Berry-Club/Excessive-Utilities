package dev.aaronhowser.mods.excessive_utilities.client.render

import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import net.minecraft.ChatFormatting
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

object GridPowerGuiRenderer {

	val LAYER_NAME: ResourceLocation = ExcessiveUtilities.modResource("grid_power_gui_layer")

	fun render(guiGraphics: GuiGraphics, deltaTracker: DeltaTracker) {
		val player = AaronClientUtil.localPlayer ?: return

		if (!player.isHolding { it.isItem(ModItemTagsProvider.RENDER_GP_WHILE_HOLDING) }) {
			val lookingAt = Minecraft.getInstance().hitResult as? BlockHitResult ?: return
			if (lookingAt.type != HitResult.Type.BLOCK) return

			val isTag = player.level()
				.getBlockState(lookingAt.blockPos)
				.isBlock(ModBlockTagsProvider.RENDER_GP_WHILE_LOOKING_AT)

			if (!isTag) return
		}

		val usage = ClientGridPower.format(ClientGridPower.usage)
		val capacity = ClientGridPower.format(ClientGridPower.capacity)

		val component = ModMenuLang.GP_WITH_CAPACITY.toComponent(usage, capacity)
		if (ClientGridPower.isOverloaded) {
			component.withStyle(ChatFormatting.RED)
		}

		guiGraphics.drawString(
			Minecraft.getInstance().font,
			component,
			guiGraphics.guiWidth() / 2 + 5,
			guiGraphics.guiHeight() / 2 + 5,
			0xFFFFFF
		)
	}

}