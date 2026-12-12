package dev.aaronhowser.mods.excessive_utilities.compatibility.jei.category

import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.placement.HorizontalAlignment
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.category.AbstractRecipeCategory
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.crafting.RecipeHolder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class CrusherJeiCategory(
	recipeType: RecipeType<RecipeHolder<CrusherRecipe>>,
	guiHelper: IGuiHelper
) : AbstractRecipeCategory<RecipeHolder<CrusherRecipe>>(
	recipeType,
	ModBlocks.CRUSHER.get().name,
	guiHelper.createDrawableItemLike(ModBlocks.CRUSHER),
	120,
	44
) {

	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: RecipeHolder<CrusherRecipe>, focuses: IFocusGroup) {
		val recipe = recipe.value()

		val inputSlot = builder.addInputSlot(9, 9)
		val primaryOutputSlot = builder.addOutputSlot(63, 9)

		inputSlot
			.addItemStacks(recipe.ingredient.items.toList())
			.setStandardSlotBackground()

		primaryOutputSlot
			.addItemStack(recipe.getPrimaryOutput())
			.setOutputSlotBackground()

		if (recipe.secondaryChance > 0) {
			val secondaryOutputSlot = builder.addOutputSlot(95, 9)

			secondaryOutputSlot
				.addItemStack(recipe.getSecondaryOutput())
				.setOutputSlotBackground()
		}

	}

	override fun createRecipeExtras(builder: IRecipeExtrasBuilder, recipe: RecipeHolder<CrusherRecipe>, focuses: IFocusGroup) {
		val recipe = recipe.value()

		builder.addRecipeArrow().setPosition(31, 9)

		if (recipe.secondaryChance > 0) {
			val formattedChance = PERCENT_FORMAT.format(recipe.secondaryChance * 100f)

			builder.addText(
				Component.literal("$formattedChance%"),
				32, 12
			)
				.setPosition(87, 34)
				.setTextAlignment(HorizontalAlignment.CENTER)
				.setColor(0xFF808080.toInt())
		}

	}

	override fun getRegistryName(recipe: RecipeHolder<CrusherRecipe>): ResourceLocation = recipe.id

	companion object {
		private val PERCENT_FORMAT = DecimalFormat("0.##", DecimalFormatSymbols(Locale.ROOT))
	}

}