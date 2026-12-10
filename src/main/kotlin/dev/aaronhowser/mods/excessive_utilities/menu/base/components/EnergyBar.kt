package dev.aaronhowser.mods.excessive_utilities.menu.base.components

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import java.util.function.IntSupplier

class EnergyBar(
	x: Int,
	y: Int,
	val maxGetter: IntSupplier,
	val currentGetter: IntSupplier,
	val font: Font,
	val isSmall: Boolean = false
) : AbstractWidget(
	x, y,
	if (isSmall) WIDTH_SMALL else WIDTH_BIG,
	if (isSmall) HEIGHT_SMALL else HEIGHT_BIG,
	Component.empty()
) {

	override fun renderWidget(
		guiGraphics: GuiGraphics,
		mouseX: Int,
		mouseY: Int,
		partialTick: Float
	) {
		val capacity = maxGetter.asInt
		val fraction = if (capacity > 0) currentGetter.asInt.coerceIn(0, capacity).toDouble() / capacity else 0.0
		val filledHeight = Mth.ceil(height * fraction)

		if (filledHeight > 0) {
			val top = height - filledHeight
			guiGraphics.blitSprite(TEXTURE, width, height, 0, top, x, y + top, width, filledHeight)
		}


		if (isHovered) renderTooltip(guiGraphics, mouseX, mouseY)
	}

	private fun renderTooltip(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		val currentAmountString = String.format("%,d", currentGetter.asInt)
		val maxAmountString = String.format("%,d", maxGetter.asInt)

		val component = ModMenuLang.FE_WITH_CAPACITY.toComponent(currentAmountString, maxAmountString)

		guiGraphics.renderComponentTooltip(
			font,
			listOf(component),
			mouseX,
			mouseY
		)
	}

	override fun updateWidgetNarration(narrationElementOutput: NarrationElementOutput) {
		return this.defaultButtonNarrationText(narrationElementOutput)
	}

	companion object {
		val TEXTURE = ExcessiveUtilities.modResource("energy")

		const val WIDTH_BIG = 18
		const val HEIGHT_BIG = 57
		const val WIDTH_SMALL = 18
		const val HEIGHT_SMALL = 33
	}

}